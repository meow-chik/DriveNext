package ru.mtuci.drivenext.presentation.auth

import android.util.Patterns

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

import ru.mtuci.drivenext.data.repository.AuthRepository

data class LoginUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val error: String? = null
)

class LoginViewModel : ViewModel() {

    private val repository = AuthRepository()

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    fun login(email: String, password: String) {

        if (_uiState.value.isLoading) return

        val normalizedEmail = email.trim()

        if (!Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            _uiState.value = LoginUiState(
                error = "Введите корректный адрес электронной почты"
            )
            return
        }

        if (password.isBlank()) {
            _uiState.value = LoginUiState(
                error = "Введите пароль"
            )
            return
        }

        viewModelScope.launch {

            _uiState.value = LoginUiState(
                isLoading = true
            )

            try {
                repository.signIn(normalizedEmail, password)

                _uiState.value = LoginUiState(
                    isSuccess = true
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _uiState.value = LoginUiState(
                    error = "Не удалось войти в аккаунт: " +
                            (e.message ?: "Неизвестная ошибка")
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(
            error = null
        )
    }
}