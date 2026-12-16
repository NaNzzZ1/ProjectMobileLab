package com.example.concertx.util

import android.content.Context
import android.os.Build
import android.telephony.SmsManager
import java.security.SecureRandom
import java.util.Locale

/**
 * Membuat, mengirim (SMS), dan memverifikasi kode OTP.
 * - 6 digit acak, kedaluwarsa 3 menit
 * - kirim ulang: cooldown 30 detik, maksimal 3 kali per login
 */
object OtpManager {
    private const val PREF = "otp_prefs"
    const val EXPIRY_MS = 3 * 60 * 1000L
    const val COOLDOWN_MS = 30 * 1000L
    const val MAX_RESEND = 3

    enum class Result { OK, WRONG, EXPIRED }

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    /** Buat OTP baru. resend=false untuk login baru (reset hitungan kirim ulang). */
    fun create(c: Context, userId: Int, phone: String, resend: Boolean): String {
        val p = prefs(c)
        val count = if (resend) p.getInt("count", 0) + 1 else 0
        val code = String.format(Locale.US, "%06d", SecureRandom().nextInt(1_000_000))
        p.edit()
            .putString("code", code)
            .putLong("sent_at", System.currentTimeMillis())
            .putInt("count", count)
            .putInt("user_id", userId)
            .putString("phone", phone)
            .apply()
        return code
    }

    fun pendingUserId(c: Context): Int = prefs(c).getInt("user_id", -1)
    fun pendingPhone(c: Context): String = prefs(c).getString("phone", "") ?: ""
    fun resendCount(c: Context): Int = prefs(c).getInt("count", 0)

    fun cooldownRemaining(c: Context): Long {
        val sentAt = prefs(c).getLong("sent_at", 0L)
        return maxOf(0L, COOLDOWN_MS - (System.currentTimeMillis() - sentAt))
    }

    fun verify(c: Context, input: String): Result {
        val p = prefs(c)
        val code = p.getString("code", null)
        val sentAt = p.getLong("sent_at", 0L)
        if (code == null || System.currentTimeMillis() - sentAt > EXPIRY_MS) return Result.EXPIRED
        return if (input == code) Result.OK else Result.WRONG
    }

    fun clear(c: Context) = prefs(c).edit().clear().apply()

    /** Kirim OTP lewat SMS Manager API. Butuh izin SEND_SMS. */
    fun sendSms(c: Context, phone: String, code: String): Boolean = try {
        val sms: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            c.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION") SmsManager.getDefault()
        }
        sms.sendTextMessage(phone, null, "Your ConcertX OTP code is $code. It expires in 3 minutes.", null, null)
        true
    } catch (e: Exception) {
        false
    }
}
