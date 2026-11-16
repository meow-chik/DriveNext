
package ru.mtuci.drivenext

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class RegistrationSuccessActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_registration_success)

        val confirmationRequired = intent.getBooleanExtra(
            EXTRA_CONFIRMATION_REQUIRED,
            false
        )

        val description = findViewById<android.widget.TextView>(
            R.id.successDescription
        )

        description.text = if (confirmationRequired) {
            "Учётная запись создана!\n\n" +
                    "Мы отправили письмо на вашу электронную почту. " +
                    "Подтвердите адрес, а затем войдите в DriveNext.\n\n" +
                    "Загрузка документов будет доступна после " +
                    "подтверждения аккаунта."
        } else {
            "Учётная запись успешно создана!\n\n" +
                    "Теперь вы можете войти в DriveNext.\n\n" +
                    "Для полного завершения регистрации " +
                    "потребуется загрузить документы."
        }

        findViewById<MaterialButton>(R.id.goToLoginButton)
            .setOnClickListener {
                val intent = Intent(
                    this,
                    LoginActivity::class.java
                )

                intent.flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                startActivity(intent)
                finish()
            }
    }

    companion object {
        const val EXTRA_CONFIRMATION_REQUIRED =
            "confirmation_required"
    }
}
