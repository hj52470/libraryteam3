package com.team3.libraryapp.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.team3.libraryapp.R
import com.team3.libraryapp.SessionManager
import com.team3.libraryapp.network.ApiClient
import kotlinx.coroutines.launch

class AdminMainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_main)

        findViewById<Button>(R.id.btnGoAdminBooks).setOnClickListener {
            startActivity(Intent(this, AdminLoanListActivity::class.java))
        }
        findViewById<Button>(R.id.btnGoAdminReservations).setOnClickListener {
            startActivity(Intent(this, AdminReservationActivity::class.java))
        }
        findViewById<Button>(R.id.btnAdminLogout).setOnClickListener {
            SessionManager.clear(this)
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        val adminId = SessionManager.memberId(this).toString()
        lifecycleScope.launch {
            try {
                val d = ApiClient.getObject("/api/admin/dashboard", mapOf("actor_member_id" to adminId))
                findViewById<TextView>(R.id.tvDashboardStats).text =
                    "전체 회원: ${d.optInt("total_members")}명   |   전체 도서: ${d.optInt("total_books")}종
" +
                    "전체 소장본: ${d.optInt("total_copies")}권   |   현재 대출 중: ${d.optInt("active_loans")}권
" +
                    "연체 건수: ${d.optInt("overdue_loans")}건   |   대기 예약: ${d.optInt("waiting_reservations")}건"

                val pop = ApiClient.getArray("/api/admin/popular-books", mapOf("actor_member_id" to adminId, "top_ranks" to "5"))
                val sb = StringBuilder("인기 도서 TOP 5

")
                for (i in 0 until pop.length()) {
                    val b = pop.getJSONObject(i)
                    sb.append("${b.optInt("popularity_rank", i + 1)}위. ${b.optString("title")} (누적 대출 ${b.optInt("loan_count")}회)
")
                }
                findViewById<TextView>(R.id.tvPopularBooks).text = sb.toString().trim()
            } catch (e: Exception) {
                Toast.makeText(this@AdminMainActivity, e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
