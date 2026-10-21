package ru.mtuci.drivenext.presentation.registration

import android.util.Patterns
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

class RegistrationViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(
        RegistrationUiState()
    )

    val uiState = _uiState.asStateFlow()

    // Шаг 1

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

    // Шаг 2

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

    // Проверка первого шага

    fun validateStepOne(): Boolean {
        val state = _uiState.value

        val error = when {
            !Patterns.EMAIL_ADDRESS.matcher(
                state.email.trim()
            ).matches() ->
                "Введите корректный адрес электронной почты."

            state.password.isBlank() ->
                "Введите пароль."

            state.password != state.repeatPassword ->
                "Пароли не совпадают."

            !state.acceptedTerms ->
                "Необходимо согласиться с условиями обслуживания " +
                        "и политикой конфиденциальности."

            else -> null
        }

        _uiState.value = state.copy(error = error)

        return error == null
    }

    // Проверка второго шага

    fun validateStepTwo(): Boolean {
        val state = _uiState.value

        val formatter = DateTimeFormatter
            .ofPattern("MM/dd/uuuu")
            .withResolverStyle(ResolverStyle.STRICT)

        val parsedDate = try {
            LocalDate.parse(state.birthDate, formatter)
        } catch (e: Exception) {
            null
        }

        val error = when {
            state.lastName.isBlank() ->
                "Введите фамилию."

            state.firstName.isBlank() ->
                "Введите имя."

            parsedDate == null ||
                    parsedDate.isAfter(LocalDate.now()) ->
                "Введите корректную дату рождения."

            state.gender !in listOf("male", "female") ->
                "Выберите пол."

            else -> null
        }

        _uiState.value = state.copy(error = error)

        return error == null
    }

    fun nextStep() {
        _uiState.value = _uiState.value.copy(
            currentStep = (_uiState.value.currentStep + 1)
                .coerceAtMost(3),
            error = null
        )
    }

    fun previousStep() {
        _uiState.value = _uiState.value.copy(
            currentStep = (_uiState.value.currentStep - 1)
                .coerceAtLeast(1),
            error = null
        )
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(
            error = null
        )
    }
}