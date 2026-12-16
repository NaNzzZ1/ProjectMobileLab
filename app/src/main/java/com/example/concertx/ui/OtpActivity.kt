package com.example.concertx.ui

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.databinding.ActivityOtpBinding
import com.example.concertx.util.OtpManager
import com.example.concertx.util.SessionManager

class OtpActivity : AppCompatActivity() {

    private lateinit var b: ActivityOtpBinding
    private var timer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityOtpBinding.inflate(layoutInflater)
        setContentView(b.root)

        if (OtpManager.pendingUserId(this) == -1) {
            finish()
            return
        }

        val phone = OtpManager.pendingPhone(this)
        b.tvInfo.text = "Enter the code sent to ${maskPhone(phone)}"

        b.btnSubmit.setOnClickListener { submit() }
        b.tvResend.setOnClickListener { resend() }
        startCooldown()
    }

    private fun submit() {
        val input = b.etOtp.text.toString().trim()
        if (input.isEmpty()) return toast("OTP code must be filled")

        when (OtpManager.verify(this, input)) {
            OtpManager.Result.WRONG -> toast("OTP code is incorrect")
            OtpManager.Result.EXPIRED -> toast("OTP code has expired, please resend the code")
            OtpManager.Result.OK -> {
                SessionManager(this).start(OtpManager.pendingUserId(this))
                OtpManager.clear(this)
                startActivity(
                    Intent(this, HomeActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
                finish()
            }
        }
    }

    private fun resend() {
        if (OtpManager.cooldownRemaining(this) > 0) return
        if (OtpManager.resendCount(this) >= OtpManager.MAX_RESEND)
            return toast("Maximum resend attempts (${OtpManager.MAX_RESEND}) reached")

        val userId = OtpManager.pendingUserId(this)
        val phone = OtpManager.pendingPhone(this)
        val code = OtpManager.create(this, userId, phone, resend = true)
        if (OtpManager.sendSms(this, phone, code)) {
            toast("New OTP sent (${OtpManager.resendCount(this)}/${OtpManager.MAX_RESEND})")
        } else {
            toast("Failed to send OTP via SMS")
        }
        startCooldown()
    }

    private fun startCooldown() {
        timer?.cancel()
        val remaining = OtpManager.cooldownRemaining(this)
        if (remaining <= 0) {
            setResendEnabled(true)
            return
        }
        setResendEnabled(false)
        timer = object : CountDownTimer(remaining, 1000) {
            override fun onTick(ms: Long) {
                b.tvResend.text = "Resend Code (${(ms + 999) / 1000}s)"
            }

            override fun onFinish() = setResendEnabled(true)
        }.start()
    }

    private fun setResendEnabled(enabled: Boolean) {
        b.tvResend.isEnabled = enabled
        b.tvResend.alpha = if (enabled) 1f else 0.5f
        if (enabled) b.tvResend.text = "Resend Code"
    }

    private fun maskPhone(p: String) =
        if (p.length > 4) "*".repeat(p.length - 4) + p.takeLast(4) else p

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
