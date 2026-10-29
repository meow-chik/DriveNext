package ru.mtuci.drivenext.presentation.registration


import android.net.Uri
data class RegistrationUiState(
    // Шаг 1
    val email: String = "",
    val password: String = "",
    val repeatPassword: String = "",
    val acceptedTerms: Boolean = false,

    // Шаг 2
    val lastName: String = "",
    val firstName: String = "",
    val middleName: String = "",
    val birthDate: String = "",
    val gender: String = "",

    // Шаг 3
    val avatarUri: Uri? = null,
    val driverLicenseNumber: String = "",
    val driverLicenseIssueDate: String = "",
    val driverLicensePhotoUri: Uri? = null,
    val passportPhotoUri: Uri? = null,

    // Общее состояние
    val currentStep: Int = 1,
    val error: String? = null,
    val isLoading: Boolean = false
)