package ru.mtuci.drivenext.data.repository

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.builtin.Email
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import ru.mtuci.drivenext.data.remote.SupabaseProvider
import ru.mtuci.drivenext.presentation.registration.RegistrationUiState

class RegistrationRepository {
    private val supabase = SupabaseProvider.client

    suspend fun createAccount(state: RegistrationUiState): Boolean {
        val formatter = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT)
        val birthDate = LocalDate.parse(state.birthDate.trim(), formatter)
        val issueDate = LocalDate.parse(state.driverLicenseIssueDate.trim(), formatter)

        val photos = RegistrationPhotoUploads.receipts(
            state.email, state.driverLicensePhotoUri, state.passportPhotoUri, state.avatarUri
        )

        supabase.auth.signUpWith(Email) {
            email = state.email.trim()
            password = state.password
            data = buildJsonObject {
                put("registration_photos", photos)
                put("first_name", state.firstName.trim())
                put("last_name", state.lastName.trim())
                put("middle_name", state.middleName.trim())
                put("birth_date", birthDate.toString())
                put("gender", state.gender)
                put("driver_license_number", state.driverLicenseNumber.trim())
                put("driver_license_issue_date", issueDate.toString())
            }
        }

        val confirmationRequired = supabase.auth.currentSessionOrNull() == null
        if (!confirmationRequired) {
            try {
                RegistrationPhotoUploads.claim()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("DriveNextDocuments", "Registration photo claim failed")
            }
        }
        return confirmationRequired
    }
}
