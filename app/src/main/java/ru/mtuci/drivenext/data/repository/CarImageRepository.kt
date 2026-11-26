package ru.mtuci.drivenext.data.repository

import android.content.Context
import android.net.Uri

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.storage.storage

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import ru.mtuci.drivenext.data.remote.SupabaseProvider

import java.io.ByteArrayOutputStream
import java.util.UUID

class CarImageRepository {

    private val supabase = SupabaseProvider.client

    suspend fun uploadPhoto(
        context: Context,
        carId: String,
        uri: Uri
    ): String = withContext(Dispatchers.IO) {

        val userId = supabase.auth
            .currentSessionOrNull()
            ?.user?.id
            ?: error("Пользователь не авторизован")

        val mime = context.contentResolver.getType(uri)

        val extension = when (mime) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> error(
                "Поддерживаются только JPG, PNG и WebP"
            )
        }

        val maxSize = 5 * 1024 * 1024

        val bytes = context.contentResolver
            .openInputStream(uri)
            ?.use { input ->

                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0

                while (true) {
                    val count = input.read(buffer)

                    if (count == -1) break

                    total += count

                    if (total > maxSize) {
                        error("Фотография больше 5 МБ")
                    }

                    output.write(buffer, 0, count)
                }

                output.toByteArray()

            } ?: error("Не удалось прочитать фотографию")

        if (bytes.isEmpty()) {
            error("Выбранный файл пуст")
        }

        val fileName = "${UUID.randomUUID()}.$extension"
        val path = "$userId/$carId/$fileName"

        val bucket = supabase.storage.from("car-images")

        bucket.upload(
            path,
            bytes,
            upsert = false
        )

        bucket.publicUrl(path)
    }
}
