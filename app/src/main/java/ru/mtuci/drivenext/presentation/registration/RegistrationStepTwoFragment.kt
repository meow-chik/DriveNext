
package ru.mtuci.drivenext.presentation.registration

import android.os.Bundle
import android.view.View
import android.widget.RadioGroup
import android.widget.Toast

import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels

import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.RegisterActivity

import java.time.LocalDate
import java.time.format.DateTimeFormatter

class RegistrationStepTwoFragment :
    Fragment(R.layout.fragment_registration_step_two) {

    private val viewModel: RegistrationViewModel by activityViewModels()

    private val dateFormatter =
        DateTimeFormatter.ofPattern("MM/dd/uuuu")

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val lastNameInput =
            view.findViewById<TextInputEditText>(R.id.lastNameInput)

        val firstNameInput =
            view.findViewById<TextInputEditText>(R.id.firstNameInput)

        val middleNameInput =
            view.findViewById<TextInputEditText>(R.id.middleNameInput)

        val birthDateInput =
            view.findViewById<TextInputEditText>(R.id.birthDateInput)

        val birthDateLayout =
            view.findViewById<TextInputLayout>(R.id.birthDateLayout)

        val lastNameLayout =
            view.findViewById<TextInputLayout>(R.id.lastNameLayout)

        val firstNameLayout =
            view.findViewById<TextInputLayout>(R.id.firstNameLayout)

        val genderGroup =
            view.findViewById<RadioGroup>(R.id.genderGroup)

        // Восстанавливаем сохранённые данные
        val state = viewModel.uiState.value

        lastNameInput.setText(state.lastName)
        firstNameInput.setText(state.firstName)
        middleNameInput.setText(state.middleName)
        birthDateInput.setText(state.birthDate)

        when (state.gender) {
            "male" -> genderGroup.check(R.id.maleRadio)
            "female" -> genderGroup.check(R.id.femaleRadio)
        }

        // Сохраняем изменения ФИО
        lastNameInput.doAfterTextChanged {
            viewModel.updateLastName(it.toString())
            lastNameLayout.error = null
        }

        firstNameInput.doAfterTextChanged {
            viewModel.updateFirstName(it.toString())
            firstNameLayout.error = null
        }

        middleNameInput.doAfterTextChanged {
            viewModel.updateMiddleName(it.toString())
        }

        // Выбор пола
        genderGroup.setOnCheckedChangeListener { _, checkedId ->
            val gender = when (checkedId) {
                R.id.maleRadio -> "male"
                R.id.femaleRadio -> "female"
                else -> ""
            }

            viewModel.updateGender(gender)
        }

        // Выбор даты рождения
        birthDateInput.setOnClickListener {
            openDatePicker(birthDateInput, birthDateLayout)
        }

        birthDateLayout.setEndIconOnClickListener {
            openDatePicker(birthDateInput, birthDateLayout)
        }

        // Кнопка назад
        view.findViewById<View>(R.id.backButton)
            .setOnClickListener {
                (requireActivity() as RegisterActivity).navigateBack()
            }

        // Кнопка далее
        view.findViewById<View>(R.id.nextButton)
            .setOnClickListener {

                lastNameLayout.error = null
                firstNameLayout.error = null
                birthDateLayout.error = null

                if (viewModel.validateStepTwo()) {

                    // Третий шаг добавим следующим этапом.
                    Toast.makeText(
                        requireContext(),
                        "Шаг 2 успешно пройден",
                        Toast.LENGTH_SHORT
                    ).show()

                } else {

                    val error = viewModel.uiState.value.error

                    when {
                        error?.contains("фамилию") == true ->
                            lastNameLayout.error = error

                        error?.contains("имя") == true ->
                            firstNameLayout.error = error

                        error?.contains("дату") == true ->
                            birthDateLayout.error = error

                        else ->
                            Toast.makeText(
                                requireContext(),
                                error ?: "Заполните обязательные поля",
                                Toast.LENGTH_LONG
                            ).show()
                    }

                    viewModel.clearError()
                }
            }
    }

    private fun openDatePicker(
        birthDateInput: TextInputEditText,
        birthDateLayout: TextInputLayout
    ) {

        val constraints = CalendarConstraints.Builder()
            .setValidator(
                DateValidatorPointBackward.now()
            )
            .build()

        val builder = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Дата рождения")
            .setCalendarConstraints(constraints)

        val savedDate = viewModel.uiState.value.birthDate

        if (savedDate.isNotBlank()) {
            try {
                val date = LocalDate.parse(
                    savedDate,
                    dateFormatter
                )

                builder.setSelection(
                    date.toEpochDay() * 86_400_000L
                )
            } catch (_: Exception) {
            }
        }

        val datePicker = builder.build()

        datePicker.addOnPositiveButtonClickListener { millis ->

            // MaterialDatePicker возвращает дату в UTC
            val date = LocalDate.ofEpochDay(
                Math.floorDiv(millis, 86_400_000L)
            )

            val formattedDate = date.format(dateFormatter)

            birthDateInput.setText(formattedDate)
            viewModel.updateBirthDate(formattedDate)

            birthDateLayout.error = null
        }

        datePicker.show(
            parentFragmentManager,
            "birth_date_picker"
        )
    }
}
