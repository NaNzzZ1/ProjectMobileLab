package com.example.concertx.util

import android.content.Context

/** Menyimpan sesi user yang sedang login. */
class SessionManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun start(userId: Int) = prefs.edit().putInt("user_id", userId).apply()
    fun userId(): Int = prefs.getInt("user_id", -1)
    fun isLoggedIn(): Boolean = userId() != -1
    fun clear() = prefs.edit().clear().apply()
}
