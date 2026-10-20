package ru.mtuci.drivenext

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
    }
}