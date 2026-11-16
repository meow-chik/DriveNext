package ru.mtuci.drivenext

import android.os.Bundle

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment

import com.google.android.material.bottomnavigation.BottomNavigationView

import ru.mtuci.drivenext.presentation.main.HomeFragment
import ru.mtuci.drivenext.presentation.main.SettingsFragment

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        bottomNavigation = findViewById(
            R.id.bottomNavigation
        )

        bottomNavigation.setOnItemSelectedListener { item ->

            when (item.itemId) {

                R.id.nav_home -> {
                    openFragment(HomeFragment())
                    true
                }

                R.id.nav_settings -> {
                    openFragment(SettingsFragment())
                    true
                }

                else -> false
            }
        }

        if (savedInstanceState == null) {
            bottomNavigation.selectedItemId = R.id.nav_home
        } else {
            bottomNavigation.selectedItemId =
                savedInstanceState.getInt(
                    "selected_tab",
                    R.id.nav_home
                )
        }
    }

    private fun openFragment(fragment: Fragment) {

        supportFragmentManager
            .beginTransaction()
            .replace(
                R.id.fragmentContainer,
                fragment
            )
            .commit()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(
            "selected_tab",
            bottomNavigation.selectedItemId
        )

        super.onSaveInstanceState(outState)
    }
}
