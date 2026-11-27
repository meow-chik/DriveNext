package ru.mtuci.drivenext

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast

import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope

import com.bumptech.glide.Glide
import com.google.android.material.button.MaterialButton

import io.github.jan.supabase.gotrue.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

import ru.mtuci.drivenext.data.model.Profile
import ru.mtuci.drivenext.data.remote.SupabaseProvider
import ru.mtuci.drivenext.data.repository.AvatarRepository
import ru.mtuci.drivenext.data.repository.ProfileRepository

class ProfileActivity : AppCompatActivity() {

    private val repository = ProfileRepository()
    private val avatarRepository = AvatarRepository()

    private lateinit var avatarView: ImageView
    private lateinit var nameText: TextView
    private lateinit var emailText: TextView
    private lateinit var emailInput: TextView
    private lateinit var avatarButton: MaterialButton
    private lateinit var logoutButton: MaterialButton
    private lateinit var progress: ProgressBar

    private var isBusy = false

    private val avatarPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            uploadAvatar(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        avatarView = findViewById(R.id.profileAvatar)
        nameText = findViewById(R.id.profileNameText)
        emailText = findViewById(R.id.profileEmailText)
        emailInput = findViewById(R.id.profileEmailInput)
        avatarButton = findViewById(R.id.profileAvatarButton)
        logoutButton = findViewById(R.id.profileLogoutButton)
        progress = findViewById(R.id.profileProgress)

        findViewById<View>(R.id.profileBack)
            .setOnClickListener { finish() }

        avatarButton.setOnClickListener {
            if (!isBusy) {
                avatarPicker.launch("image/*")
            }
        }

        logoutButton.setOnClickListener {
            confirmLogout()
        }

        loadProfile()
    }

    private fun setLoading(loading: Boolean) {
        isBusy = loading

        progress.visibility =
            if (loading) View.VISIBLE else View.GONE

        avatarButton.isEnabled = !loading
        logoutButton.isEnabled = !loading
    }

    private fun loadProfile() {
        setLoading(true)

        lifecycleScope.launch {
            try {
                val profile = repository.getProfile()
                showProfile(profile)

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e("DriveNextProfile", "Ошибка профиля", e)
                showError(
                    "Не удалось загрузить профиль. " +
                            "Попробуйте открыть экран повторно."
                )

            } finally {
                setLoading(false)
            }
        }
    }

    private fun showProfile(profile: Profile) {
        showPersonalData(profile)

        val email = SupabaseProvider.client.auth
            .currentSessionOrNull()
            ?.user?.email
            ?: "Email не указан"

        emailText.text = email
        emailInput.text = "Электронная почта: $email"

        Glide.with(this)
            .load(profile.avatarUrl)
            .circleCrop()
            .placeholder(R.drawable.ic_profile_placeholder)
            .error(R.drawable.ic_profile_placeholder)
            .into(avatarView)
    }

    private fun showPersonalData(profile: Profile) {
        val metadata = SupabaseProvider.client.auth.currentSessionOrNull()?.user?.userMetadata
        fun value(key: String): String? =
            (metadata?.get(key) as? JsonPrimitive)?.contentOrNull
                ?.trim()?.takeIf { it.isNotBlank() }

        val today = LocalDate.now()
        fun date(key: String): LocalDate? =
            value(key)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?.takeUnless { it.isAfter(today) }

        val format = DateTimeFormatter.ofPattern("dd.MM.uuuu")
        val firstName = value("first_name")
        val lastName = value("last_name")
        val middleName = value("middle_name")
        val fullName = listOfNotNull(lastName, firstName, middleName).joinToString(" ")
        val birth = date("birth_date")
        val issue = date("driver_license_issue_date")
        val expiry = issue?.plusYears(10)?.let {
            if (it.year in 2022..2025) it.plusYears(3) else it
        }

        nameText.text = fullName.ifBlank {
            profile.displayName?.takeIf { it.isNotBlank() } ?: "Профиль"
        }
        findViewById<TextView>(R.id.profilePersonalData).text = listOf(
            "Имя: ${firstName ?: "Не указано"}",
            "Фамилия: ${lastName ?: "Не указана"}",
            "Отчество: ${middleName ?: "Не указано"}",
            "Дата рождения: ${birth?.format(format) ?: "Не указана"}",
            "Дата выдачи прав: ${issue?.format(format) ?: "Не сохранена"}",
            "Права · расчётный срок: ${expiry?.format(format) ?: "Нет даты выдачи"}",
            passportSchedule(birth, today, format)
        ).joinToString("\n")
    }

    private fun passportSchedule(
        birth: LocalDate?,
        today: LocalDate,
        format: DateTimeFormatter
    ): String {
        if (birth == null) return "Паспорт · нет даты рождения"
        val firstIssue = birth.plusYears(14)
        val at20 = birth.plusYears(20)
        val at45 = birth.plusYears(45)
        return when {
            today.isBefore(firstIssue) ->
                "Паспорт · первичная выдача с ${firstIssue.format(format)}"
            today.isBefore(at20) ->
                "Паспорт · замена в 20 лет: ${at20.format(format)}. " +
                        "Предельная дата для прежнего паспорта: ${at20.plusDays(90).format(format)}."
            today.isBefore(at45) ->
                "Паспорт · замена в 45 лет: ${at45.format(format)}. " +
                        "Предельные даты для прежних паспортов: " +
                        "${at20.plusDays(90).format(format)} (после 20 лет), " +
                        "${at45.plusDays(90).format(format)} (после 45 лет)."
            else ->
                "Паспорт · выданный с 45 лет действует бессрочно. " +
                        "Для прежнего паспорта предельная дата: ${at45.plusDays(90).format(format)}."
        }
    }

    private fun uploadAvatar(uri: Uri) {
        if (isBusy) return

        setLoading(true)

        lifecycleScope.launch {
            try {
                val url = avatarRepository.uploadAvatar(
                    applicationContext,
                    uri
                )

                val profile = repository.updateAvatar(url)

                showProfile(profile)

                Toast.makeText(
                    this@ProfileActivity,
                    "Фотография обновлена",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e(
                    "DriveNextProfile",
                    "Ошибка аватара",
                    e
                )
                showError(
                    e.message ?: "Не удалось загрузить фотографию"
                )

            } finally {
                setLoading(false)
            }
        }
    }

    private fun confirmLogout() {
        if (isBusy) return

        AlertDialog.Builder(this)
            .setTitle("Выйти из аккаунта?")
            .setMessage(
                "Для продолжения работы потребуется " +
                        "повторная авторизация."
            )
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Выйти") { _, _ ->
                signOut()
            }
            .show()
    }

    private fun signOut() {
        setLoading(true)

        lifecycleScope.launch {
            try {
                repository.signOut()

                val intent = Intent(
                    this@ProfileActivity,
                    AuthChoiceActivity::class.java
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                }

                startActivity(intent)
                finish()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e("DriveNextProfile", "Ошибка выхода", e)
                showError(
                    "Не удалось завершить сеанс: " +
                            (e.message ?: "Неизвестная ошибка")
                )

            } finally {
                setLoading(false)
            }
        }
    }

    private fun showError(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Ошибка")
            .setMessage(message)
            .setPositiveButton("ОК", null)
            .show()
    }
}
