
package ru.mtuci.drivenext.presentation.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

import androidx.fragment.app.Fragment

import io.github.jan.supabase.gotrue.auth

import ru.mtuci.drivenext.R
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

        loadProfile(view)
    }

    private fun loadProfile(view: View) {

        val emailText = view.findViewById<TextView>(
            R.id.profileEmail
        )

        val session = SupabaseProvider.client.auth
            .currentSessionOrNull()

        emailText.text = session?.user?.email
            ?: "Email не указан"
    }
}
