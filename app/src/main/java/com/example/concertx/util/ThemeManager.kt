package com.example.concertx.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

/** Menyimpan dan menerapkan pilihan night mode. */
object ThemeManager {
    private const val PREF = "settings"
    private const val KEY = "night_mode"

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun isNight(c: Context): Boolean = prefs(c).getBoolean(KEY, false)

    fun apply(c: Context) {
        AppCompatDelegate.setDefaultNightMode(
            if (isNight(c)) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    fun set(c: Context, night: Boolean) {
        prefs(c).edit().putBoolean(KEY, night).apply()
        apply(c)
    }
}
