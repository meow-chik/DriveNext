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

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_splash)

        lifecycleScope.launch {
            delay(2000)

            val destination = when {
                !isNetworkAvailable() ->
                    NoConnectionActivity::class.java

                !isOnboardingCompleted() ->
                    OnboardingActivity::class.java

                else ->
                    AuthChoiceActivity::class.java
            }

            startActivity(
                Intent(this@SplashActivity, destination)
            )

            finish()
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
        val connectivityManager = getSystemService(
            Context.CONNECTIVITY_SERVICE
        ) as ConnectivityManager

        val network =
            connectivityManager.activeNetwork ?: return false

        val capabilities =
            connectivityManager.getNetworkCapabilities(network)
                ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        ) && capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }
}