package ru.mtuci.drivenext.presentation.main

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

import androidx.fragment.app.Fragment

import io.github.jan.supabase.gotrue.auth

import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.AddCarActivity
import ru.mtuci.drivenext.MyCarsActivity
import ru.mtuci.drivenext.MyBookingsActivity
import ru.mtuci.drivenext.data.remote.SupabaseProvider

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

    }
}
