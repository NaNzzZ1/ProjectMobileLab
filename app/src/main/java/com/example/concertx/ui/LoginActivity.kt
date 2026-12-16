package com.example.concertx.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.concertx.data.DatabaseHelper
import com.example.concertx.data.User
import com.example.concertx.databinding.ActivityLoginBinding
import com.example.concertx.util.OtpManager
import com.example.concertx.util.SessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var b: ActivityLoginBinding
    private lateinit var db: DatabaseHelper
    private var pendingUser: User? = null

    private val smsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val user = pendingUser
            if (granted && user != null) {
                sendOtpAndContinue(user)
            } else {
                toast("SMS permission is required to send the OTP code")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sesi masih aktif -> langsung ke Home
        if (SessionManager(this).isLoggedIn()) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)
        db = DatabaseHelper.get(this)

        b.btnLogin.setOnClickListener { attemptLogin() }
        b.tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun attemptLogin() {
        val username = b.etUsername.text.toString().trim()
        val password = b.etPassword.text.toString()

        if (username.isEmpty()) return toast("Username must be filled")
        if (password.isEmpty()) return toast("Password must be filled")

        val user = db.authenticate(username, password)
            ?: return toast("Username or password is incorrect")

        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) {
            sendOtpAndContinue(user)
        } else {
            pendingUser = user
            smsPermission.launch(Manifest.permission.SEND_SMS)
        }
    }

    private fun sendOtpAndContinue(user: User) {
        val code = OtpManager.create(this, user.id, user.phone, resend = false)
        android.util.Log.d("OTP", "Kode OTP: $code")
        if (!OtpManager.sendSms(this, user.phone, code)) {
            OtpManager.clear(this)
            return toast("Failed to send OTP via SMS")
        }
        startActivity(Intent(this, OtpActivity::class.java))
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
