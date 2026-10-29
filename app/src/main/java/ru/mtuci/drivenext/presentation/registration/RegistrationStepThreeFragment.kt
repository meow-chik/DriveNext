package ru.mtuci.drivenext.presentation.registration

import android.os.Bundle
import android.view.View
import android.widget.TextView

import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope

import com.google.android.material.button.MaterialButton
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import java.time.LocalDate
import java.time.format.DateTimeFormatter

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.RegisterActivity
import ru.mtuci.drivenext.data.repository.RegistrationRepository

class RegistrationStepThreeFragment :
    Fragment(R.layout.fragment_registration_step_three) {

    private val viewModel: RegistrationViewModel by activityViewModels()

    private val repository = RegistrationRepository()

    private val formatter = DateTimeFormatter
        .ofPattern("dd.MM.uuuu")

    private val avatarPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri != null) {
            viewModel.updateAvatar(uri)
            refreshPhotos()
        }
    }

    private val licensePicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri != null) {
            viewModel.updateDriverLicensePhoto(uri)
            refreshPhotos()
        }
    }

    private val passportPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri != null) {
            viewModel.updatePassportPhoto(uri)
            refreshPhotos()
        }
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val numberInput =
            view.findViewById<TextInputEditText>(
                R.id.licenseNumberInput
            )

        val dateInput =
            view.findViewById<TextInputEditText>(
                R.id.licenseDateInput
            )

        val numberLayout =
            view.findViewById<TextInputLayout>(
                R.id.licenseNumberLayout
            )

        val dateLayout =
            view.findViewById<TextInputLayout>(
                R.id.licenseDateLayout
            )

        val nextButton =
            view.findViewById<MaterialButton>(
                R.id.nextButton
            )

        val state = viewModel.uiState.value

        numberInput.setText(state.driverLicenseNumber)
        dateInput.setText(state.driverLicenseIssueDate)

        refreshPhotos()

        // Номер удостоверения
        numberInput.doAfterTextChanged {
            viewModel.updateDriverLicenseNumber(
                it.toString()
            )

            numberLayout.error = null
        }

        // Выбор даты
        dateInput.setOnClickListener {
            openDatePicker(dateInput, dateLayout)
        }

        dateLayout.setEndIconOnClickListener {
            openDatePicker(dateInput, dateLayout)
        }

        // Аватар
        view.findViewById<View>(R.id.avatarButton)
            .setOnClickListener {
                avatarPicker.launch("image/*")
            }

        // Водительское удостоверение
        view.findViewById<View>(R.id.licensePhotoButton)
            .setOnClickListener {
                licensePicker.launch("image/*")
            }

        // Паспорт
        view.findViewById<View>(R.id.passportPhotoButton)
            .setOnClickListener {
                passportPicker.launch("image/*")
            }

        view.findViewById<View>(R.id.backButton)
            .setOnClickListener {
                (requireActivity() as RegisterActivity)
                    .navigateBack()
            }

        nextButton.setOnClickListener {
            submitRegistration(
                nextButton,
                numberLayout,
                dateLayout
            )
        }
    }

    private fun refreshPhotos() {
        val root = view ?: return
        val state = viewModel.uiState.value

        val avatar = root.findViewById<ShapeableImageView>(
            R.id.avatarPreview
        )

        if (state.avatarUri != null) {
            avatar.setImageURI(state.avatarUri)
        } else {
            avatar.setImageResource(
                R.drawable.ic_profile_placeholder
            )
        }

        root.findViewById<TextView>(
            R.id.licensePhotoStatus
        ).text = if (state.driverLicensePhotoUri != null) {
            "Фотография выбрана"
        } else {
            "Фото не выбрано"
        }

        root.findViewById<TextView>(
            R.id.passportPhotoStatus
        ).text = if (state.passportPhotoUri != null) {
            "Фотография выбрана"
        } else {
            "Фото не выбрано"
        }
    }

    private fun openDatePicker(
        dateInput: TextInputEditText,
        dateLayout: TextInputLayout
    ) {
        val constraints = CalendarConstraints.Builder()
            .setValidator(
                DateValidatorPointBackward.now()
            )
            .build()

        val builder = MaterialDatePicker.Builder
            .datePicker()
            .setTitleText("Дата выдачи удостоверения")
            .setCalendarConstraints(constraints)

        val savedDate = viewModel.uiState.value
            .driverLicenseIssueDate

        if (savedDate.isNotBlank()) {
            try {
                val parsed = LocalDate.parse(
                    savedDate,
                    formatter
                )

                builder.setSelection(
                    parsed.toEpochDay() * 86_400_000L
                )
            } catch (_: Exception) {
                // Дата пока не выбрана
            }
        }

        val picker = builder.build()

        picker.addOnPositiveButtonClickListener { millis ->

            val selectedDate = LocalDate.ofEpochDay(
                Math.floorDiv(
                    millis,
                    86_400_000L
                )
            )

            val formattedDate = selectedDate.format(
                formatter
            )

            dateInput.setText(formattedDate)

            viewModel.updateDriverLicenseIssueDate(
                formattedDate
            )

            dateLayout.error = null
        }

        picker.show(
            parentFragmentManager,
            "license_date_picker"
        )
    }

    private fun submitRegistration(
        nextButton: MaterialButton,
        numberLayout: TextInputLayout,
        dateLayout: TextInputLayout
    ) {
        if (viewModel.uiState.value.isLoading) {
            return
        }

        numberLayout.error = null
        dateLayout.error = null

        // Проверяем третий шаг
        if (!viewModel.validateStepThree()) {

            val error = viewModel.uiState.value.error
                ?: "Проверьте данные"

            when {
                error.contains("Номер водительского") ->
                    numberLayout.error = error

                error.contains("дату выдачи") ->
                    dateLayout.error = error

                else ->
                    MaterialAlertDialogBuilder(
                        requireContext()
                    )
                        .setTitle("Проверьте данные")
                        .setMessage(error)
                        .setPositiveButton("Понятно", null)
                        .show()
            }

            viewModel.clearError()
            return
        }

        // Повторно проверяем ранее заполненные шаги
        if (!viewModel.validateStepOne()) {
            showError(
                "Проверьте данные первого шага регистрации."
            )
            return
        }

        if (!viewModel.validateStepTwo()) {
            showError(
                "Проверьте личные данные и дату рождения."
            )
            return
        }

        viewModel.clearError()
        viewModel.setLoading(true)

        nextButton.isEnabled = false
        nextButton.text = "Создаём аккаунт..."

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val confirmationRequired =
                    repository.createAccount(
                        viewModel.uiState.value
                    )

                viewModel.setLoading(false)

                if (confirmationRequired) {
                    MaterialAlertDialogBuilder(
                        requireContext()
                    )
                        .setTitle("Проверьте почту")
                        .setMessage(
                            "Если регистрация выполнена успешно, " +
                                    "проверьте свою электронную почту " +
                                    "и подтвердите аккаунт.\n\n" +
                                    "После подтверждения войдите " +
                                    "в DriveNext.\n\n" +
                                    "Загрузка документов пока " +
                                    "не реализована."
                        )
                        .setPositiveButton("Понятно", null)
                        .show()

                } else {
                    MaterialAlertDialogBuilder(
                        requireContext()
                    )
                        .setTitle("Аккаунт создан")
                        .setMessage(
                            "Учётная запись создана.\n\n" +
                                    "Для завершения регистрации " +
                                    "потребуется загрузить документы. " +
                                    "Это подключим на следующем этапе."
                        )
                        .setPositiveButton("Понятно", null)
                        .show()
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                viewModel.setLoading(false)

                showError(
                    e.localizedMessage
                        ?: "Не удалось создать аккаунт."
                )

            } finally {
                viewModel.setLoading(false)

                nextButton.isEnabled = true
                nextButton.text = "Завершить регистрацию"
            }
        }
    }

    private fun showError(message: String) {
        if (!isAdded) return

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Ошибка регистрации")
            .setMessage(message)
            .setPositiveButton("Понятно", null)
            .show()
    }
}
