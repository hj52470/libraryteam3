package com.team3.libraryapp.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.team3.libraryapp.R
import com.team3.libraryapp.SessionManager
import com.team3.libraryapp.network.ApiClient
import kotlinx.coroutines.launch
import org.json.JSONObject

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etId = findViewById<EditText>(R.id.etLoginId)
        val etPw = findViewById<EditText>(R.id.etPassword)

        findViewById<Button>(R.id.btnLogin).setOnClickListener {
            val loginId = etId.text.toString().trim()
            val pw = etPw.text.toString().trim()
            if (loginId.isEmpty() || pw.isEmpty()) {
                Toast.makeText(this, "아이디와 비밀번호를 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                try {
                    val res = ApiClient.postObject("/api/auth/login", JSONObject().apply {
                        put("login_id", loginId)
                        put("password", pw)
                    })
                    val role = res.optString("role", "USER")
                    SessionManager.saveUser(
                        this@LoginActivity,
                        res.getInt("member_id"),
                        res.getString("login_id"),
                        res.getString("name"),
                        role
                    )
                    val next = if (role == "ADMIN") AdminMainActivity::class.java else MainActivity::class.java
                    startActivity(Intent(this@LoginActivity, next))
                    finish()
                } catch (e: Exception) {
                    Toast.makeText(this@LoginActivity, e.message ?: "로그인 실패", Toast.LENGTH_LONG).show()
                }
            }
        }

        findViewById<Button>(R.id.btnGoRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}
