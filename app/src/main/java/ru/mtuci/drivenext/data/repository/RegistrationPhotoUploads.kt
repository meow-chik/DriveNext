package ru.mtuci.drivenext.data.repository

import android.content.Context
import android.net.Uri
import io.github.jan.supabase.gotrue.auth
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.json.JSONObject
import ru.mtuci.drivenext.BuildConfig
import ru.mtuci.drivenext.data.remote.SupabaseProvider

internal object RegistrationPhotoUploads {
    private data class Selection(val revision: UUID, val uri: Uri, val receipt: String?)
    private val selections = ConcurrentHashMap<Pair<String, String>, Selection>()

    private fun key(email: String, kind: String) = email.trim().lowercase(Locale.ROOT) to kind

    fun begin(email: String, kind: String, uri: Uri?): UUID {
        val revision = UUID.randomUUID()
        if (uri == null) selections.remove(key(email, kind))
        else selections[key(email, kind)] = Selection(revision, uri, null)
        return revision
    }

    suspend fun upload(
        context: Context, email: String, kind: String, uri: Uri, revision: UUID
    ) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: error("Не удалось определить формат фото")
        val extension = when (mime) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> error("Выберите JPG, PNG или WebP")
        }
        val limit = (if (kind == "avatar") 3 else 5) * 1024 * 1024
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(output.size() + count <= limit) { "Фото слишком большое" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: error("Не удалось прочитать фото")
        require(bytes.isNotEmpty()) { "Выбранное фото пустое" }

        val ticket = function(JSONObject().put("action", "reserve")
            .put("kind", kind).put("extension", extension))
        val signedUrl = URL(ticket.getString("signedUrl"))
        val origin = URL(BuildConfig.SUPABASE_URL)
        check(signedUrl.protocol == "https" && signedUrl.host == origin.host &&
                signedUrl.port == origin.port)
        send(signedUrl, "PUT", mime, bytes)
        selections.computeIfPresent(key(email, kind)) { _, current ->
            if (current.revision == revision) current.copy(receipt = ticket.getString("id"))
            else current
        }
        Unit
    }

    fun receipts(email: String, license: Uri?, passport: Uri?, avatar: Uri?): JsonObject {
        fun receipt(kind: String, uri: Uri): String =
            selections[key(email, kind)]?.takeIf { it.uri == uri }?.receipt
                ?: error("Дождитесь загрузки фото. При ошибке выберите фото ещё раз.")
        return buildJsonObject {
            put("driver-license", receipt("driver-license", requireNotNull(license)))
            put("passport", receipt("passport", requireNotNull(passport)))
            if (avatar != null) put("avatar", receipt("avatar", avatar))
        }
    }

    suspend fun claim() = withContext(Dispatchers.IO) {
        val session = SupabaseProvider.client.auth.currentSessionOrNull() ?: return@withContext
        if (session.user?.userMetadata?.get("registration_photos") == null) return@withContext
        function(JSONObject().put("action", "claim"), session.accessToken)
        Unit
    }

    private fun function(body: JSONObject, token: String? = null): JSONObject {
        val endpoint = URL(BuildConfig.SUPABASE_URL.trimEnd('/') + "/functions/v1/registration-photos")
        return JSONObject(send(endpoint, "POST", "application/json", body.toString().toByteArray(),
            apiKey = BuildConfig.SUPABASE_KEY, token = token))
    }

    private fun send(
        url: URL, method: String, mime: String, bytes: ByteArray,
        apiKey: String? = null, token: String? = null
    ): String {
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.doOutput = true
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.setRequestProperty("Content-Type", mime)
            apiKey?.let { connection.setRequestProperty("apikey", it) }
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            connection.outputStream.use { it.write(bytes) }
            val status = connection.responseCode
            check(status in 200..299) {
                when {
                    method == "POST" && status == 404 ->
                        "Функция registration-photos не найдена в Supabase"
                    method == "POST" && status == 401 ->
                        "Supabase отклонил запрос к функции registration-photos (HTTP 401)"
                    else -> "Сервер загрузки вернул HTTP $status"
                }
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}