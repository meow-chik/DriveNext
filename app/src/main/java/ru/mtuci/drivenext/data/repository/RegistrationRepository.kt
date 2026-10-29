package ru.mtuci.drivenext.data.repository

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

import ru.mtuci.drivenext.data.remote.SupabaseProvider
import ru.mtuci.drivenext.presentation.registration.RegistrationUiState

class RegistrationRepository {

    private val supabase = SupabaseProvider.client

    suspend fun createAccount(
        state: RegistrationUiState
    ): Boolean {

        val formatter = DateTimeFormatter
            .ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT)

        val birthDate = LocalDate.parse(
            state.birthDate.trim(),
            formatter
        )

        // Supabase ожидает YYYY-MM-DD
        val birthDateIso = birthDate.toString()

        supabase.auth.signUpWith(Email) {
            email = state.email.trim()
            password = state.password

            data = buildJsonObject {
                put("first_name", state.firstName.trim())
                put("last_name", state.lastName.trim())
                put("middle_name", state.middleName.trim())
                put("birth_date", birthDateIso)
                put("gender", state.gender)
            }
        }

        // true — пользователь не получил сессию,
        // например, требуется подтверждение email.
        return supabase.auth.currentSessionOrNull() == null
    }
}
