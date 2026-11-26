package ru.mtuci.drivenext.data.repository

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import ru.mtuci.drivenext.data.model.Booking
import ru.mtuci.drivenext.data.remote.SupabaseProvider

class BookingRepository {

    private val supabase = SupabaseProvider.client

    suspend fun createBooking(
        carId: String,
        startDate: String,
        endDate: String
    ) {
        val params = buildJsonObject {
            put("p_car_id", carId)
            put("p_start_date", startDate)
            put("p_end_date", endDate)
        }

        supabase.postgrest.rpc(
            "create_booking",
            params
        )
    }

    suspend fun getBookings(): List<Booking> {
        return supabase.postgrest["bookings"]
            .select()
            .decodeList<Booking>()
            .sortedByDescending { it.createdAt }
    }

    suspend fun changeStatus(
        bookingId: String,
        newStatus: String
    ) {
        val params = buildJsonObject {
            put("p_booking_id", bookingId)
            put("p_new_status", newStatus)
        }

        supabase.postgrest.rpc(
            "change_booking_status",
            params
        )
    }
}
