package ru.mtuci.drivenext.presentation.registration

import android.net.Uri
import android.util.Patterns

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import ru.mtuci.drivenext.data.repository.RegistrationPhotoUploads
import android.widget.Toast
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

class RegistrationViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(
        RegistrationUiState()
    )

    val uiState = _uiState.asStateFlow()


    fun updateEmail(value: String) {
        _uiState.value = _uiState.value.copy(
            email = value,
            error = null
        )
    }

    fun updatePassword(value: String) {
        _uiState.value = _uiState.value.copy(
            password = value,
            error = null
        )
    }

    fun updateRepeatPassword(value: String) {
        _uiState.value = _uiState.value.copy(
            repeatPassword = value,
            error = null
        )
    }

    fun updateAcceptedTerms(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            acceptedTerms = value,
            error = null
        )
    }

    fun validateStepOne(): Boolean {
        val state = _uiState.value

        val error = when {
            !Patterns.EMAIL_ADDRESS.matcher(
                state.email.trim()
            ).matches() ->
                "Введите корректный адрес электронной почты."

            state.password.length < 6 ->
                "Пароль должен содержать минимум 6 символов."

            state.password != state.repeatPassword ->
                "Пароли не совпадают."

            !state.acceptedTerms ->
                "Необходимо согласиться с условиями обслуживания."

            else -> null
        }

        _uiState.value = state.copy(error = error)
        return error == null
    }

    fun updateLastName(value: String) {
        _uiState.value = _uiState.value.copy(
            lastName = value,
            error = null
        )
    }

    fun updateFirstName(value: String) {
        _uiState.value = _uiState.value.copy(
            firstName = value,
            error = null
        )
    }

    fun updateMiddleName(value: String) {
        _uiState.value = _uiState.value.copy(
            middleName = value,
            error = null
        )
    }

    fun updateBirthDate(value: String) {
        _uiState.value = _uiState.value.copy(
            birthDate = value,
            error = null
        )
    }

    fun updateGender(value: String) {
        _uiState.value = _uiState.value.copy(
            gender = value,
            error = null
        )
    }

    fun validateStepTwo(): Boolean {
        val state = _uiState.value

        val formatter = DateTimeFormatter
            .ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT)

        val parsedDate = try {
            LocalDate.parse(
                state.birthDate.trim(),
                formatter
            )
        } catch (_: Exception) {
            null
        }

        val error = when {
            state.lastName.isBlank() ->
                "Введите фамилию."

            state.firstName.isBlank() ->
                "Введите имя."

            parsedDate == null ->
                "Введите корректную дату рождения."

            parsedDate.isAfter(LocalDate.now()) ->
                "Дата рождения не может быть в будущем."

            state.gender !in listOf("male", "female") ->
                "Выберите пол."

            else -> null
        }

        _uiState.value = state.copy(error = error)
        return error == null
    }

    fun updateAvatar(uri: Uri?) {
        _uiState.value = _uiState.value.copy(
            avatarUri = uri,
            error = null
        )
        uploadPhoto("avatar", uri)
    }

    fun updateDriverLicenseNumber(value: String) {
        _uiState.value = _uiState.value.copy(
            driverLicenseNumber = value,
            error = null
        )
    }

    fun updateDriverLicenseIssueDate(value: String) {
        _uiState.value = _uiState.value.copy(
            driverLicenseIssueDate = value,
            error = null
        )
    }

    fun updateDriverLicensePhoto(uri: Uri?) {
        _uiState.value = _uiState.value.copy(
            driverLicensePhotoUri = uri,
            error = null
        )
        uploadPhoto("driver-license", uri)
    }

    fun updatePassportPhoto(uri: Uri?) {
        _uiState.value = _uiState.value.copy(
            passportPhotoUri = uri,
            error = null
        )
        uploadPhoto("passport", uri)
    }

    private fun uploadPhoto(kind: String, uri: Uri?) {
        val email = _uiState.value.email
        val revision = RegistrationPhotoUploads.begin(email, kind, uri)
        if (uri == null) return
        viewModelScope.launch {
            try {
                RegistrationPhotoUploads.upload(getApplication<Application>(), email, kind, uri, revision)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(
                    getApplication<Application>(),
                    e.message?.takeIf { it.startsWith("Функция registration-photos") ||
                            it.startsWith("Supabase отклонил") || it.startsWith("Сервер загрузки") }
                        ?: "Не удалось загрузить фото. Выберите его повторно.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun validateStepThree(): Boolean {
        val state = _uiState.value

        val formatter = DateTimeFormatter
            .ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT)

        val issueDate = try {
            LocalDate.parse(
                state.driverLicenseIssueDate.trim(),
                formatter
            )
        } catch (_: Exception) {
            null
        }

        val error = when {
            !state.driverLicenseNumber.matches(
                Regex("\\d{10}")
            ) ->
                "Номер водительского удостоверения должен содержать 10 цифр."

            issueDate == null ->
                "Введите корректную дату выдачи."

            issueDate.isAfter(LocalDate.now()) ->
                "Дата выдачи не может быть в будущем."

            state.driverLicensePhotoUri == null ->
                "Загрузите фото водительского удостоверения."

            state.passportPhotoUri == null ->
                "Загрузите фото паспорта."

            else -> null
        }

        _uiState.value = state.copy(error = error)
        return error == null
    }

    fun nextStep() {
        val current = _uiState.value

        _uiState.value = current.copy(
            currentStep = (current.currentStep + 1)
                .coerceAtMost(3),
            error = null
        )
    }

    fun previousStep() {
        val current = _uiState.value

        _uiState.value = current.copy(
            currentStep = (current.currentStep - 1)
                .coerceAtLeast(1),
            error = null
        )
    }

    fun setLoading(loading: Boolean) {
        _uiState.value = _uiState.value.copy(
            isLoading = loading
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(
            error = null
        )
    }
}
