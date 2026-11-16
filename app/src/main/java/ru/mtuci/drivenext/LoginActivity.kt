
package ru.mtuci.drivenext

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.util.Log

import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle

import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.Google

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.remote.SupabaseProvider
import ru.mtuci.drivenext.presentation.auth.LoginViewModel

class LoginActivity : AppCompatActivity() {

    private val viewModel: LoginViewModel by viewModels()

    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var loginButton: MaterialButton
    private lateinit var googleButton: MaterialButton
    private lateinit var progressBar: View

    private var isLoading = false
    private var isGoogleLoading = false
    private var isNavigating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_login)

        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        loginButton = findViewById(R.id.loginButton)
        googleButton = findViewById(R.id.googleLoginButton)
        progressBar = findViewById(R.id.loginProgress)

        val backButton = findViewById<View>(
            R.id.backButton
        )

        val registerLink = findViewById<View>(
            R.id.registerLink
        )

        backButton.setOnClickListener {
            finish()
        }

        registerLink.setOnClickListener {
            startActivity(
                Intent(
                    this,
                    RegisterActivity::class.java
                )
            )
        }

        findViewById<View>(R.id.forgotPasswordLink)
            .setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Восстановление пароля")
                    .setMessage(
                        "Восстановление пароля через электронную " +
                                "почту подключим на отдельном этапе."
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
            if (isLoading || isGoogleLoading) {
                return@setOnClickListener
            }

            viewModel.login(
                email = emailInput.text.toString(),
                password = passwordInput.text.toString()
            )
        }

        // Реальный вход через Google OAuth.
        googleButton.setOnClickListener {
            signInWithGoogle()
        }

        observeLoginState()
        updateLoginButton()
    }

    private fun signInWithGoogle() {
        if (isLoading || isGoogleLoading || isNavigating) {
            return
        }

        isGoogleLoading = true
        updateLoginButton()

        lifecycleScope.launch {
            try {
                // Открывает браузер для входа через Google.
                SupabaseProvider.client.auth.signInWith(Google)

                // Этот вызов не ожидает завершения OAuth.
                // После Google пользователь вернётся
                // через Deep Link в SplashActivity.

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "DriveNextGoogle",
                    "Ошибка запуска Google OAuth",
                    e
                )

                AlertDialog.Builder(this@LoginActivity)
                    .setTitle("Ошибка входа через Google")
                    .setMessage(
                        e.localizedMessage
                            ?: "Не удалось открыть Google-авторизацию."
                    )
                    .setPositiveButton("Понятно", null)
                    .show()

            } finally {
                isGoogleLoading = false
                updateLoginButton()
            }
        }
    }

    private fun updateLoginButton() {
        val emailFilled =
            emailInput.text?.isNotBlank() == true

        val passwordFilled =
            passwordInput.text?.isNotBlank() == true

        val busy = isLoading || isGoogleLoading || isNavigating

        loginButton.isEnabled =
            emailFilled && passwordFilled && !busy

        googleButton.isEnabled = !busy

        emailInput.isEnabled = !busy
        passwordInput.isEnabled = !busy

        progressBar.visibility =
            if (isLoading || isGoogleLoading) {
                View.VISIBLE
            } else {
                View.GONE
            }
    }

    private fun observeLoginState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->

                    isLoading = state.isLoading
                    updateLoginButton()

                    if (state.error != null) {
                        AlertDialog.Builder(this@LoginActivity)
                            .setTitle("Ошибка авторизации")
                            .setMessage(state.error)
                            .setPositiveButton("ОК", null)
                            .show()

                        viewModel.clearError()
                    }

                    if (state.isSuccess && !isNavigating) {
                        openMainScreen()
                    }
                }
            }
        }
    }

    private fun openMainScreen() {
        if (isNavigating) return

        isNavigating = true

        val intent = Intent(
            this,
            MainActivity::class.java
        ).apply {
            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}
