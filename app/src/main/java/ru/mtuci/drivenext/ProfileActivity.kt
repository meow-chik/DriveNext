package ru.mtuci.drivenext

import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import com.google.android.material.textfield.TextInputEditText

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
    private lateinit var nameInput: TextInputEditText
    private lateinit var emailInput: TextInputEditText
    private lateinit var saveButton: MaterialButton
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
        nameInput = findViewById(R.id.profileNameInput)
        emailInput = findViewById(R.id.profileEmailInput)
        saveButton = findViewById(R.id.profileSaveButton)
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

        saveButton.setOnClickListener {
            saveName()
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

        saveButton.isEnabled = !loading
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
        val name = profile.displayName
            ?.takeIf { it.isNotBlank() }
            ?: "Пользователь DriveNext"

        val email = SupabaseProvider.client.auth
            .currentSessionOrNull()
            ?.user?.email
            ?: "Email не указан"

        nameText.text = name
        emailText.text = email
        emailInput.setText(email)
        nameInput.setText(profile.displayName.orEmpty())

        Glide.with(this)
            .load(profile.avatarUrl)
            .circleCrop()
            .placeholder(R.drawable.ic_settings_profile)
            .error(R.drawable.ic_settings_profile)
            .into(avatarView)
    }

    private fun saveName() {
        if (isBusy) return

        val name = nameInput.text
            .toString()
            .trim()

        if (name.length !in 2..80) {
            nameInput.error =
                "Имя должно содержать от 2 до 80 символов"
            nameInput.requestFocus()
            return
        }

        setLoading(true)

        lifecycleScope.launch {
            try {
                val profile = repository.updateName(name)

                showProfile(profile)

                Toast.makeText(
                    this@ProfileActivity,
                    "Профиль обновлён",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                Log.e("DriveNextProfile", "Ошибка сохранения", e)
                showError(
                    e.message ?: "Не удалось сохранить имя"
                )

            } finally {
                setLoading(false)
            }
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
