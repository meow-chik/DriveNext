package ru.mtuci.drivenext.data.repository

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import ru.mtuci.drivenext.data.remote.SupabaseProvider

class AuthRepository {

    private val supabase = SupabaseProvider.client

    suspend fun signIn(
        email: String,
        password: String
    ) {
        supabase.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun restoreSession(): Boolean {
        supabase.auth.loadFromStorage()

        return supabase.auth.currentSessionOrNull() != null
    }

    suspend fun signOut() {
        supabase.auth.signOut()
    }
}