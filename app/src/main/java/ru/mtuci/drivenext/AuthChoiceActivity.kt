package ru.mtuci.drivenext
import android.util.Log
import android.widget.Toast

import androidx.lifecycle.lifecycleScope

import io.github.jan.supabase.postgrest.postgrest

import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.remote.SupabaseProvider
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class AuthChoiceActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_auth_choice)

        val loginButton =
            findViewById<MaterialButton>(R.id.loginButton)

        val registerButton =
            findViewById<MaterialButton>(R.id.registerButton)

        loginButton.setOnClickListener {
            startActivity(
                Intent(this, LoginActivity::class.java)
            )
        }

        registerButton.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }
        checkSupabaseConnection()
    }

    private fun checkSupabaseConnection() {

        lifecycleScope.launch {

            try {

                SupabaseProvider.client
                    .postgrest["profiles"]
                    .select()

                Log.d(
                    "SUPABASE_TEST",
                    "Соединение с Supabase установлено"
                )

                Toast.makeText(
                    this@AuthChoiceActivity,
                    "Supabase подключён успешно",
                    Toast.LENGTH_LONG
                ).show()

            } catch (e: Exception) {

                Log.e(
                    "SUPABASE_TEST",
                    "Ошибка подключения к Supabase",
                    e
                )

                Toast.makeText(
                    this@AuthChoiceActivity,
                    "Ошибка Supabase: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}