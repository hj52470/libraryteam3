package com.team3.libraryapp.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.team3.libraryapp.R
import com.team3.libraryapp.network.ApiClient
import kotlinx.coroutines.launch
import org.json.JSONObject

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val etId = findViewById<EditText>(R.id.etRegLoginId)
        val etPw = findViewById<EditText>(R.id.etRegPassword)
        val etName = findViewById<EditText>(R.id.etRegName)

        findViewById<Button>(R.id.btnCheckId).setOnClickListener {
            val id = etId.text.toString().trim()
            if (id.isEmpty()) return@setOnClickListener
            lifecycleScope.launch {
                try {
                    val res = ApiClient.getObject("/api/auth/check-id", mapOf("login_id" to id))
                    val dup = res.optInt("is_duplicate", 0) == 1
                    Toast.makeText(this@RegisterActivity, if (dup) "이미 사용 중인 아이디입니다." else "사용 가능한 아이디입니다.", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this@RegisterActivity, e.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        findViewById<Button>(R.id.btnRegisterSubmit).setOnClickListener {
            val id = etId.text.toString().trim()
            val pw = etPw.text.toString().trim()
            val name = etName.text.toString().trim()
            if (id.isEmpty() || pw.isEmpty() || name.isEmpty()) {
                Toast.makeText(this, "모든 항목을 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                try {
                    ApiClient.postObject("/api/auth/register", JSONObject().apply {
                        put("login_id", id)
                        put("password", pw)
                        put("name", name)
                    })
                    Toast.makeText(this@RegisterActivity, "회원 등록이 완료되었습니다.", Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    Toast.makeText(this@RegisterActivity, e.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        findViewById<Button>(R.id.btnBackLogin).setOnClickListener { finish() }
    }
}
