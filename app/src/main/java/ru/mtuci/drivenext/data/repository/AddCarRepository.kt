package ru.mtuci.drivenext.data.repository

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import ru.mtuci.drivenext.data.remote.SupabaseProvider

class AddCarRepository {

    private val supabase = SupabaseProvider.client

    suspend fun addCar(
        brand: String,
        model: String,
        year: Int,
        pricePerDay: Double,
        transmission: String,
        fuelType: String,
        seats: Int,
        description: String
    ) {
        val userId = supabase.auth
            .currentSessionOrNull()
            ?.user?.id
            ?: error("Пользователь не авторизован")

        val carData = buildJsonObject {
            put("owner_id", userId)
            put("brand", brand.trim())
            put("model", model.trim())
            put("year", year)
            put("price_per_day", pricePerDay)
            put("transmission", transmission)
            put("fuel_type", fuelType)
            put("seats", seats)
            put("description", description.trim())
            put("is_available", true)
        }

        supabase.postgrest["cars"].insert(carData)
    }
}
