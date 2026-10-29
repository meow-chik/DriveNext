package ru.mtuci.drivenext

import android.os.Bundle

import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity

import ru.mtuci.drivenext.presentation.registration.RegistrationViewModel
import ru.mtuci.drivenext.presentation.registration.RegistrationStepOneFragment
import ru.mtuci.drivenext.presentation.registration.RegistrationStepTwoFragment
import ru.mtuci.drivenext.presentation.registration.RegistrationStepThreeFragment

class RegisterActivity : AppCompatActivity() {

    private val viewModel: RegistrationViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_register)

        if (savedInstanceState == null) {
            showStep(viewModel.uiState.value.currentStep)
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {
                    navigateBack()
                }
            }
        )
    }

    fun showStep(step: Int) {

        val fragment = when (step) {
            1 -> RegistrationStepOneFragment()
            2 -> RegistrationStepTwoFragment()
            3 -> RegistrationStepThreeFragment()
            else -> RegistrationStepOneFragment()
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.registrationContainer, fragment)
            .commit()
    }

    fun navigateBack() {
        if (viewModel.uiState.value.currentStep > 1) {
            viewModel.previousStep()
            showStep(viewModel.uiState.value.currentStep)
        } else {
            finish()
        }
    }
}