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

class AvatarRepository {

    private val supabase = SupabaseProvider.client

    suspend fun uploadAvatar(
        context: Context,
        uri: Uri
    ): String = withContext(Dispatchers.IO) {

        val userId = supabase.auth.currentSessionOrNull()
            ?.user?.id
            ?: error("Пользователь не авторизован")

        val mime = context.contentResolver.getType(uri)

        val extension = when (mime) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> error(
                "Выберите JPG, PNG или WebP"
            )
        }

        val maxSize = 3 * 1024 * 1024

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
                        error("Аватар должен быть меньше 3 МБ")
                    }

                    output.write(buffer, 0, count)
                }

                output.toByteArray()

            } ?: error("Не удалось открыть изображение")

        if (bytes.isEmpty()) {
            error("Выбранный файл пуст")
        }

        val path = "$userId/${UUID.randomUUID()}.$extension"

        val bucket = supabase.storage
            .from("profile-avatars")

        bucket.upload(
            path,
            bytes,
            upsert = false
        )

        bucket.publicUrl(path)
    }
}
