package ru.mtuci.drivenext.data.repository

import android.content.Context
import android.net.Uri

class AvatarRepository {
    private val storage = ImageStorage()

    suspend fun uploadAvatar(
        context: Context,
        uri: Uri
    ): String = storage.upload(
        context = context,
        uri = uri,
        bucketName = "profile-avatars",
        maxSize = 3 * 1024 * 1024,
        invalidTypeMessage = "Выберите JPG, PNG или WebP",
        tooLargeMessage = "Аватар должен быть меньше 3 МБ",
        openErrorMessage = "Не удалось открыть изображение"
    ) { userId -> userId }
}
