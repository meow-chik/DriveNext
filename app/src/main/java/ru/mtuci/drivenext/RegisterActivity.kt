package ru.mtuci.drivenext

import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class RegisterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val textView = TextView(this).apply {
            text = "Регистрация — шаг 1"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(0xFF2A1246.toInt())
        }

        setContentView(textView)
    }
}