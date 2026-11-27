package ru.mtuci.drivenext.presentation.main

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import com.bumptech.glide.Glide
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.lifecycle.lifecycleScope

import androidx.fragment.app.Fragment

import io.github.jan.supabase.gotrue.auth

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.MyCarsActivity
import ru.mtuci.drivenext.MyBookingsActivity
import ru.mtuci.drivenext.data.remote.SupabaseProvider
import ru.mtuci.drivenext.ProfileActivity
import ru.mtuci.drivenext.data.repository.ProfileRepository

import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.coroutines.CancellationException

class SettingsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_settings,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val emailText = view.findViewById<TextView>(
            R.id.profileEmail
        )

        val session = SupabaseProvider.client.auth
            .currentSessionOrNull()

        emailText.text = session?.user?.email
            ?: "Email не указан"

        // Мои бронирования
        view.findViewById<View>(
            R.id.bookingsRow
        ).setOnClickListener {
            startActivity(
                Intent(
                    requireContext(),
                    MyBookingsActivity::class.java
                )
            )
        }

        // Подключить автомобиль
        view.findViewById<View>(
            R.id.connectCarRow
        ).setOnClickListener {
            startActivity(
                Intent(
                    requireContext(),
                    MyCarsActivity::class.java
                )
            )
        }

        view.findViewById<View>(
            R.id.profileCard
        ).setOnClickListener {
            startActivity(
                Intent(
                    requireContext(),
                    ProfileActivity::class.java
                )
            )
        }
    }

    override fun onResume() {
        super.onResume()

        val nameView = view
            ?.findViewById<TextView>(R.id.profileName)
            ?: return

        val avatarView = view?.findViewById<ImageView>(R.id.settingsAvatar) ?: return

        val metadata = SupabaseProvider.client.auth.currentSessionOrNull()?.user?.userMetadata
        val fullName = listOf("first_name", "last_name")
            .mapNotNull { key ->
                (metadata?.get(key) as? JsonPrimitive)?.contentOrNull
                    ?.trim()?.takeIf { it.isNotBlank() }
            }
            .joinToString(" ")
        nameView.text = fullName.ifBlank { "Мой профиль" }

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val profile = ProfileRepository().getProfile()

                Glide.with(avatarView)
                    .load(profile.avatarUrl?.takeIf { it.isNotBlank() })
                    .circleCrop()
                    .placeholder(R.drawable.ic_profile_placeholder)
                    .error(R.drawable.ic_profile_placeholder)
                    .into(avatarView)

                if (fullName.isBlank()) {
                    nameView.text = profile.displayName
                        ?.takeIf { it.isNotBlank() && it != "Пользователь DriveNext" }
                        ?: "Мой профиль"
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.e(
                    "DriveNextProfile",
                    "Не удалось обновить имя",
                    e
                )
            }
        }
    }

}
