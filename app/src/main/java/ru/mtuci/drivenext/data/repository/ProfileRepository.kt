package ru.mtuci.drivenext.data.repository

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.postgrest

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import ru.mtuci.drivenext.data.model.Profile
import ru.mtuci.drivenext.data.remote.SupabaseProvider

class ProfileRepository {

    private val supabase = SupabaseProvider.client

    private fun userId(): String {
        return supabase.auth.currentSessionOrNull()
            ?.user?.id
            ?: error("Пользователь не авторизован")
    }

    suspend fun getProfile(): Profile {
        return supabase.postgrest["profiles"]
            .select(
                columns = io.github.jan.supabase.postgrest.query.Columns
                    .list("id", "display_name", "avatar_url")
            ) {
                filter {
                    eq("id", userId())
                }
            }
            .decodeSingle<Profile>()
    }

    suspend fun updateName(name: String): Profile {
        return supabase.postgrest["profiles"]
            .update(
                buildJsonObject {
                    put("display_name", name.trim())
                }
            ) {
                filter {
                    eq("id", userId())
                }
                select(
                    columns = io.github.jan.supabase.postgrest.query.Columns
                        .list("id", "display_name", "avatar_url")
                )
            }
            .decodeSingle<Profile>()
    }

    suspend fun updateAvatar(url: String): Profile {
        return supabase.postgrest["profiles"]
            .update(
                buildJsonObject {
                    put("avatar_url", url)
                }
            ) {
                filter {
                    eq("id", userId())
                }
                select(
                    columns = io.github.jan.supabase.postgrest.query.Columns
                        .list("id", "display_name", "avatar_url")
                )
            }
            .decodeSingle<Profile>()
    }

    suspend fun signOut() {
        supabase.auth.signOut()
    }
}
