
package ru.mtuci.drivenext

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.util.Log

import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope

import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.handleDeeplinks

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.remote.SupabaseProvider
import ru.mtuci.drivenext.data.repository.AuthRepository

class SplashActivity : AppCompatActivity() {

    private val authRepository = AuthRepository()

    private var routingJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_splash)

        startRouting(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)
        startRouting(intent)
    }

    private fun startRouting(startIntent: Intent) {
        routingJob?.cancel()

        routingJob = lifecycleScope.launch {
            val oauthCallback = isOAuthCallback(startIntent)

            if (oauthCallback) {
                try {
                    // Передаём Deep Link в Supabase Auth.
                    SupabaseProvider.client.handleDeeplinks(
                        startIntent
                    )

                } catch (e: CancellationException) {
                    throw e

                } catch (e: Exception) {
                    Log.e(
                        "DriveNextGoogle",
                        "Ошибка обработки Google OAuth",
                        e
                    )
                }
            }

            if (!oauthCallback) {
                delay(2000)
            }

            val destination = when {

                !isNetworkAvailable() -> {
                    NoConnectionActivity::class.java
                }

                !isOnboardingCompleted() && !oauthCallback -> {
                    OnboardingActivity::class.java
                }

                else -> {
                    try {
                        val authenticated =
                            restoreAuthenticatedSession(
                                oauthCallback
                            )

                        if (authenticated) {
                            MainActivity::class.java
                        } else if (!isOnboardingCompleted()) {
                            OnboardingActivity::class.java
                        } else {
                            AuthChoiceActivity::class.java
                        }

                    } catch (e: CancellationException) {
                        throw e

                    } catch (e: Exception) {
                        Log.e(
                            "DriveNextAuth",
                            "Не удалось восстановить сессию",
                            e
                        )

                        AuthChoiceActivity::class.java
                    }
                }
            }

            openDestination(destination)
        }
    }

    private fun isOAuthCallback(intent: Intent): Boolean {
        val uri = intent.data ?: return false

        return intent.action == Intent.ACTION_VIEW &&
                uri.scheme == "drivenext" &&
                uri.host == "auth"
    }

    private suspend fun restoreAuthenticatedSession(
        oauthCallback: Boolean
    ): Boolean {

        // При OAuth даём Supabase возможность
        // обработать полученный callback и сессию.
        if (oauthCallback) {
            repeat(12) {
                if (
                    SupabaseProvider.client.auth
                        .currentSessionOrNull() != null
                ) {
                    return true
                }

                delay(250)
            }
        }

        // Для обычного запуска и возврата
        // используем существующий репозиторий.
        return authRepository.restoreSession()
    }

    private fun openDestination(
        destination: Class<out AppCompatActivity>
    ) {
        if (isFinishing || isDestroyed) return

        val nextIntent = Intent(
            this,
            destination
        ).apply {
            flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(nextIntent)
        finish()
    }

    private fun isOnboardingCompleted(): Boolean {
        val prefs = getSharedPreferences(
            "app_prefs",
            Context.MODE_PRIVATE
        )

        return prefs.getBoolean(
            "onboarding_done",
            false
        )
    }

    private fun isNetworkAvailable(): Boolean {
        val manager = getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

        val network = manager.activeNetwork
            ?: return false

        val capabilities =
            manager.getNetworkCapabilities(network)
                ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) && capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }
}
