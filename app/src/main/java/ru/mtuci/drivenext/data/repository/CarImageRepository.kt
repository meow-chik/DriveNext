package ru.mtuci.drivenext.data.repository

import android.content.Context
import android.net.Uri

class CarImageRepository {
    private val storage = ImageStorage()

    suspend fun uploadPhoto(
        context: Context,
        carId: String,
        uri: Uri
    ): String = storage.upload(
        context = context,
        uri = uri,
        bucketName = "car-images",
        maxSize = 5 * 1024 * 1024,
        invalidTypeMessage = "Поддерживаются только JPG, PNG и WebP",
        tooLargeMessage = "Фотография больше 5 МБ",
        openErrorMessage = "Не удалось прочитать фотографию"
    ) { userId -> "$userId/$carId" }
}
