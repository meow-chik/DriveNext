
package ru.mtuci.drivenext.data.remote

import ru.mtuci.drivenext.BuildConfig

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

object SupabaseProvider {

    val client: SupabaseClient by lazy {

        require(BuildConfig.SUPABASE_URL.isNotBlank()) {
            "SUPABASE_URL не указан в local.properties"
        }

        require(BuildConfig.SUPABASE_KEY.isNotBlank()) {
            "SUPABASE_KEY не указан в local.properties"
        }

        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_KEY
        ) {

            // Авторизация и OAuth
            install(Auth) {
                scheme = "drivenext"
                host = "auth"
            }

            // Работа с PostgreSQL
            install(Postgrest)

            // Работа с Supabase Storage
            install(Storage)
        }
    }
}
