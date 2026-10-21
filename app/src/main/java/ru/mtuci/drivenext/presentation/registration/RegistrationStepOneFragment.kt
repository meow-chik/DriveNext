package ru.mtuci.drivenext.presentation.registration

import android.os.Bundle
import android.view.View
import android.widget.Toast

import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.core.widget.doAfterTextChanged

import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.RegisterActivity

class RegistrationStepOneFragment :
    Fragment(R.layout.fragment_registration_step_one) {

    private val viewModel: RegistrationViewModel by activityViewModels()

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val emailInput =
            view.findViewById<TextInputEditText>(R.id.emailInput)

        val passwordInput =
            view.findViewById<TextInputEditText>(R.id.passwordInput)

        val repeatPasswordInput =
            view.findViewById<TextInputEditText>(
                R.id.repeatPasswordInput
            )

        val termsCheckbox =
            view.findViewById<MaterialCheckBox>(
                R.id.termsCheckbox
            )

        val emailLayout =
            view.findViewById<TextInputLayout>(R.id.emailLayout)

        val passwordLayout =
            view.findViewById<TextInputLayout>(R.id.passwordLayout)

        val repeatPasswordLayout =
            view.findViewById<TextInputLayout>(
                R.id.repeatPasswordLayout
            )

        val state = viewModel.uiState.value

        emailInput.setText(state.email)
        passwordInput.setText(state.password)
        repeatPasswordInput.setText(state.repeatPassword)
        termsCheckbox.isChecked = state.acceptedTerms

        emailInput.doAfterTextChanged {
            viewModel.updateEmail(it.toString())
            emailLayout.error = null
        }

        passwordInput.doAfterTextChanged {
            viewModel.updatePassword(it.toString())
            passwordLayout.error = null
        }

        repeatPasswordInput.doAfterTextChanged {
            viewModel.updateRepeatPassword(it.toString())
            repeatPasswordLayout.error = null
        }

        termsCheckbox.setOnCheckedChangeListener { _, checked ->
            viewModel.updateAcceptedTerms(checked)
        }

        view.findViewById<View>(R.id.backButton)
            .setOnClickListener {
                (requireActivity() as RegisterActivity).navigateBack()
            }

        view.findViewById<View>(R.id.nextButton)
            .setOnClickListener {

                emailLayout.error = null
                passwordLayout.error = null
                repeatPasswordLayout.error = null

                if (viewModel.validateStepOne()) {

                    viewModel.nextStep()

                    (requireActivity() as RegisterActivity)
                        .showStep(2)

                } else {

                    val error = viewModel.uiState.value.error

                    when {
                        error?.contains("почты") == true ->
                            emailLayout.error = error

                        error?.contains("Введите пароль") == true ->
                            passwordLayout.error = error

                        error?.contains("совпадают") == true ->
                            repeatPasswordLayout.error = error

                        else ->
                            Toast.makeText(
                                requireContext(),
                                error ?: "Ошибка данных",
                                Toast.LENGTH_LONG
                            ).show()
                    }

                    viewModel.clearError()
                }
            }
    }
}