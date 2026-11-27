package ru.mtuci.drivenext.data.model

import android.annotation.SuppressLint
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class Booking(
    val id: String,

    @SerialName("car_id")
    val carId: String,

    @SerialName("renter_id")
    val renterId: String,

    @SerialName("start_date")
    val startDate: String,

    @SerialName("end_date")
    val endDate: String,

    @SerialName("price_per_day")
    val pricePerDay: Double,

    @SerialName("total_price")
    val totalPrice: Double,

    val status: String,

    @SerialName("created_at")
    val createdAt: String
)
