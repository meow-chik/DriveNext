package ru.mtuci.drivenext.data.repository

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import ru.mtuci.drivenext.data.model.Car
import ru.mtuci.drivenext.data.remote.SupabaseProvider

class CarRepository {

    private val supabase = SupabaseProvider.client

    suspend fun getAvailableCars(): List<Car> {
        return supabase.postgrest["cars"]
            .select {
                filter {
                    eq("is_available", true)
                }
            }
            .decodeList<Car>()
    }

    suspend fun getCarById(carId: String): Car {
        return supabase.postgrest["cars"]
            .select {
                filter {
                    eq("id", carId)
                }
            }
            .decodeSingle<Car>()
    }

    suspend fun getVisibleCars(): List<Car> {
        return supabase.postgrest["cars"]
            .select()
            .decodeList<Car>()
    }

    suspend fun getMyCars(): List<Car> {
        val userId = supabase.auth
            .currentSessionOrNull()
            ?.user?.id
            ?: error("Пользователь не авторизован")

        return supabase.postgrest["cars"]
            .select {
                filter {
                    eq("owner_id", userId)
                }
            }
            .decodeList<Car>()
    }

    suspend fun updateCarImage(
        carId: String,
        imageUrl: String
    ) {
        supabase.postgrest["cars"]
            .update(
                buildJsonObject {
                    put("image_url", imageUrl)
                }
            ) {
                filter {
                    eq("id", carId)
                }
                select()
            }.decodeSingle<Car>()
    }

    suspend fun updateCar(
        carId: String,
        brand: String,
        model: String,
        year: Int,
        pricePerDay: Double,
        transmission: String,
        fuelType: String,
        seats: Int,
        description: String
    ) {
        val data = carData(brand, model, year, pricePerDay, transmission, fuelType, seats, description)

        supabase.postgrest["cars"].update(data) {
            filter {
                eq("id", carId)
            }
            select()
        }.decodeSingle<Car>()
    }


    suspend fun setCarAvailability(
        carId: String,
        available: Boolean
    ) {
        supabase.postgrest["cars"]
            .update(
                buildJsonObject {
                    put("is_available", available)
                }
            ) {
                filter {
                    eq("id", carId)
                }
            }
    }

    suspend fun searchCars(query: String): List<Car> {

        val params = buildJsonObject {
            put("p_query", query.trim())
        }

        return supabase.postgrest.rpc(
            "search_cars",
            params
        ).decodeList<Car>()
    }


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
            carData(brand, model, year, pricePerDay, transmission, fuelType, seats, description).forEach { (key, value) -> put(key, value) }
            put("is_available", true)
        }

        supabase.postgrest["cars"].insert(carData)
    }

    private fun carData(
        brand: String,
        model: String,
        year: Int,
        pricePerDay: Double,
        transmission: String,
        fuelType: String,
        seats: Int,
        description: String
    ): kotlinx.serialization.json.JsonObject {
        return buildJsonObject {
            put("brand", brand.trim())
            put("model", model.trim())
            put("year", year)
            put("price_per_day", pricePerDay)
            put("transmission", transmission)
            put("fuel_type", fuelType)
            put("seats", seats)
            put("description", description.trim())
        }
    }
}
