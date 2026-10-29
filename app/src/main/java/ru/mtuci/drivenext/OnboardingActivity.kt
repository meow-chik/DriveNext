
package ru.mtuci.drivenext

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2

class OnboardingActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var nextButton: Button
    private lateinit var indicatorLayout: LinearLayout

    private val pages by lazy {
        listOf(
            OnboardingFragment.newInstance(
                R.drawable.onboarding_1,
                "Свобода\nв каждом маршруте",
                "Арендуйте автомобиль для любых целей — " +
                        "от городских поездок до путешествий по всей стране."
            ),
            OnboardingFragment.newInstance(
                R.drawable.onboarding_2,
                "Удобно.\nБезопасно. Прозрачно.",
                "Простое бронирование, проверенные автомобили " +
                        "и прозрачные условия без скрытых платежей."
            ),
            OnboardingFragment.newInstance(
                R.drawable.onboarding_3,
                "Ваш автомобиль\nуже ждёт",
                "Выбирайте подходящий автомобиль, " +
                        "бронируйте и отправляйтесь навстречу новым впечатлениям."
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        viewPager = findViewById(R.id.viewPager)
        nextButton = findViewById(R.id.nextButton)
        indicatorLayout = findViewById(R.id.indicatorLayout)

        viewPager.adapter = OnboardingAdapter(this, pages)

        findViewById<TextView>(R.id.skipButton)
            .setOnClickListener {
                finishOnboarding()
            }

        nextButton.setOnClickListener {
            val current = viewPager.currentItem

            if (current < pages.lastIndex) {
                viewPager.currentItem = current + 1
            } else {
                finishOnboarding()
            }
        }

        viewPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    updateIndicators(position)
                    nextButton.text =
                        if (position == pages.lastIndex) {
                            "Начать"
                        } else {
                            "Далее"
                        }
                }
            }
        )

        updateIndicators(viewPager.currentItem)
        nextButton.text =
            if (viewPager.currentItem == pages.lastIndex) {
                "Начать"
            } else {
                "Далее"
            }
    }

    private fun updateIndicators(selected: Int) {
        indicatorLayout.removeAllViews()

        for (index in pages.indices) {
            val active = index == selected

            val indicator = ImageView(this).apply {
                setImageResource(
                    if (active) {
                        R.drawable.dot_drivenext_active
                    } else {
                        R.drawable.dot_drivenext_inactive
                    }
                )

                val width = if (active) 24 else 8
                val height = 8

                layoutParams = LinearLayout.LayoutParams(
                    dp(width),
                    dp(height)
                ).apply {
                    marginStart = dp(4)
                    marginEnd = dp(4)
                }
            }

            indicatorLayout.addView(indicator)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density)
            .toInt()
    }

    private fun finishOnboarding() {
        getSharedPreferences(
            "app_prefs",
            Context.MODE_PRIVATE
        ).edit()
            .putBoolean("onboarding_done", true)
            .apply()

        val intent = Intent(
            this,
            SplashActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
