package ru.mtuci.drivenext

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle

import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

import ru.mtuci.drivenext.data.repository.AuthRepository

class SplashActivity : AppCompatActivity() {

    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_splash)

        lifecycleScope.launch {
            delay(2000)

            val destination = when {

                !isNetworkAvailable() -> {
                    NoConnectionActivity::class.java
                }

                !isOnboardingCompleted() -> {
                    OnboardingActivity::class.java
                }

                else -> {
                    try {
                        if (authRepository.restoreSession()) {
                            MainActivity::class.java
                        } else {
                            AuthChoiceActivity::class.java
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        android.util.Log.e(
                            "DriveNextAuth",
                            "Не удалось восстановить сессию",
                            e
                        )
                        AuthChoiceActivity::class.java
                    }
                }
            }

            val intent = Intent(
                this@SplashActivity,
                destination
            )

            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
        }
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