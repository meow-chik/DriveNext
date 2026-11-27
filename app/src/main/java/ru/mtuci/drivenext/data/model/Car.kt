
package ru.mtuci.drivenext.data.model

import android.annotation.SuppressLint
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class Car(

    val id: String,

    @SerialName("owner_id")
    val ownerId: String,

    val brand: String,

    val model: String,

    val year: Int,

    @SerialName("price_per_day")
    val pricePerDay: Double,

    val transmission: String,

    @SerialName("fuel_type")
    val fuelType: String,

    val seats: Int,

    @SerialName("image_url")
    val imageUrl: String? = null,

    val description: String? = null,

    @SerialName("is_available")
    val isAvailable: Boolean = true,

    @SerialName("created_at")
    val createdAt: String? = null
)
