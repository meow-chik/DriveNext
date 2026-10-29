package ru.mtuci.drivenext

import android.content.Intent
import android.os.Bundle
import android.view.View

import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle

import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

import kotlinx.coroutines.launch

import ru.mtuci.drivenext.presentation.auth.LoginViewModel

class LoginActivity : AppCompatActivity() {

    private val viewModel: LoginViewModel by viewModels()

    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var loginButton: MaterialButton
    private lateinit var progressBar: View

    private var isLoading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_login)

        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        loginButton = findViewById(R.id.loginButton)
        progressBar = findViewById(R.id.loginProgress)

        val backButton =
            findViewById<View>(R.id.backButton)

        val registerLink =
            findViewById<View>(R.id.registerLink)

        val googleButton =
            findViewById<MaterialButton>(R.id.googleLoginButton)

        backButton.setOnClickListener {
            finish()
        }

        registerLink.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        findViewById<View>(R.id.forgotPasswordLink)
            .setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Восстановление пароля")
                    .setMessage(
                        "Восстановление пароля через электронную почту " +
                                "подключим на отдельном этапе."
                    )
                    .setPositiveButton("Понятно", null)
                    .show()
            }

        emailInput.doAfterTextChanged {
            updateLoginButton()
        }

        passwordInput.doAfterTextChanged {
            updateLoginButton()
        }

        loginButton.setOnClickListener {
            viewModel.login(
                email = emailInput.text.toString(),
                password = passwordInput.text.toString()
            )
        }

        // Подключим Google OAuth отдельным этапом
        googleButton.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Вход через Google")
                .setMessage(
                    "Авторизация через Google будет " +
                            "подключена на следующем этапе."
                )
                .setPositiveButton("ОК", null)
                .show()
        }

        observeLoginState()
    }

    private fun updateLoginButton() {
        val emailFilled =
            emailInput.text?.isNotBlank() == true

        val passwordFilled =
            passwordInput.text?.isNotBlank() == true

        loginButton.isEnabled =
            emailFilled && passwordFilled && !isLoading
    }

    private fun observeLoginState() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                viewModel.uiState.collect { state ->

                    isLoading = state.isLoading

                    progressBar.visibility =
                        if (state.isLoading) View.VISIBLE
                        else View.GONE

                    emailInput.isEnabled = !state.isLoading
                    passwordInput.isEnabled = !state.isLoading

                    updateLoginButton()

                    if (state.error != null) {

                        AlertDialog.Builder(this@LoginActivity)
                            .setTitle("Ошибка авторизации")
                            .setMessage(state.error)
                            .setPositiveButton("ОК") { _, _ ->
                                viewModel.clearError()
                            }
                            .show()

                        viewModel.clearError()
                    }

                    if (state.isSuccess) {
                        openMainScreen()
                    }
                }
            }
        }
    }

    private fun openMainScreen() {

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}