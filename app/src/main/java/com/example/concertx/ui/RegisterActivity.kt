package com.example.concertx.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.data.DatabaseHelper
import com.example.concertx.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var b: ActivityRegisterBinding
    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)
        db = DatabaseHelper.get(this)

        b.btnRegister.setOnClickListener { register() }
        b.tvLogin.setOnClickListener { goToLogin() }
    }

    private fun register() {
        val username = b.etUsername.text.toString().trim()
        val password = b.etPassword.text.toString()
        val email = b.etEmail.text.toString().trim()
        val phone = b.etPhone.text.toString().trim()

        if (username.isEmpty() || password.isEmpty() || email.isEmpty() || phone.isEmpty())
            return toast("All fields must be filled")
        if (db.isUsernameTaken(username))
            return toast("Username is already registered")
        if (password.length < 5)
            return toast("Password must be at least 5 characters")
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches())
            return toast("Email format is invalid")
        if (!phone.matches(Regex("^\\d{10,13}$")))
            return toast("Phone number must be 10-13 digits")

        if (db.registerUser(username, password, email, phone) == -1L)
            return toast("Registration failed, please try again")

        toast("Registration successful")
        goToLogin()
    }

    private fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
