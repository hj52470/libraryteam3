package com.team3.libraryapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.team3.libraryapp.R
import com.team3.libraryapp.SessionManager
import com.team3.libraryapp.network.ApiClient
import kotlinx.coroutines.launch
import org.json.JSONObject

class MyHistoryActivity : AppCompatActivity() {
    private val loans = mutableListOf<JSONObject>()
    private val reservations = mutableListOf<JSONObject>()
    private lateinit var loanAdapter: HistoryAdapter
    private lateinit var resAdapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_history)

        val rvLoans = findViewById<RecyclerView>(R.id.rvMyLoans)
        rvLoans.layoutManager = LinearLayoutManager(this)
        loanAdapter = HistoryAdapter(loans, isLoan = true,
            onAction1 = { item -> callLoanAction("/api/loans/return", item.optInt("loan_id"), "반납 완료") },
            onAction2 = { item -> callLoanAction("/api/loans/extend", item.optInt("loan_id"), "7일 연장 완료") }
        )
        rvLoans.adapter = loanAdapter

        val rvRes = findViewById<RecyclerView>(R.id.rvMyReservations)
        rvRes.layoutManager = LinearLayoutManager(this)
        resAdapter = HistoryAdapter(reservations, isLoan = false,
            onAction1 = { item -> cancelReservation(item.optInt("reservation_id")) },
            onAction2 = {}
        )
        rvRes.adapter = resAdapter

        loadAll()
    }

    private fun loadAll() {
        val mid = SessionManager.memberId(this)
        lifecycleScope.launch {
            try {
                val lArr = ApiClient.getArray("/api/members/$mid/loans")
                loans.clear()
                for (i in 0 until lArr.length()) loans.add(lArr.getJSONObject(i))
                loanAdapter.notifyDataSetChanged()

                val rArr = ApiClient.getArray("/api/members/$mid/reservations")
                reservations.clear()
                for (i in 0 until rArr.length()) reservations.add(rArr.getJSONObject(i))
                resAdapter.notifyDataSetChanged()
            } catch (e: Exception) {
                Toast.makeText(this@MyHistoryActivity, e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun callLoanAction(path: String, loanId: Int, okMsg: String) {
        lifecycleScope.launch {
            try {
                ApiClient.postObject(path, JSONObject().apply {
                    put("member_id", SessionManager.memberId(this@MyHistoryActivity))
                    put("loan_id", loanId)
                })
                Toast.makeText(this@MyHistoryActivity, okMsg, Toast.LENGTH_SHORT).show()
                loadAll()
            } catch (e: Exception) {
                Toast.makeText(this@MyHistoryActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun cancelReservation(resId: Int) {
        lifecycleScope.launch {
            try {
                ApiClient.postObject("/api/reservations/cancel", JSONObject().apply {
                    put("member_id", SessionManager.memberId(this@MyHistoryActivity))
                    put("reservation_id", resId)
                })
                Toast.makeText(this@MyHistoryActivity, "예약이 취소되었습니다.", Toast.LENGTH_SHORT).show()
                loadAll()
            } catch (e: Exception) {
                Toast.makeText(this@MyHistoryActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    class HistoryAdapter(
        private val items: List<JSONObject>,
        private val isLoan: Boolean,
        private val onAction1: (JSONObject) -> Unit,
        private val onAction2: (JSONObject) -> Unit
    ) : RecyclerView.Adapter<HistoryAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val title: TextView = v.findViewById(R.id.tvHistTitle)
            val sub: TextView = v.findViewById(R.id.tvHistSub)
            val b1: Button = v.findViewById(R.id.btnHistAction1)
            val b2: Button = v.findViewById(R.id.btnHistAction2)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val o = items[pos]
            h.title.text = o.optString("title", "도서")
            if (isLoan) {
                val active = o.isNull("return_date") || o.optString("return_date").isBlank()
                h.sub.text = "소장본 #${o.optInt("copy_id")} · 반납예정: ${o.optString("due_date")} · ${if (active) "대출 중" else "반납 완료"}"
                h.b1.visibility = if (active) View.VISIBLE else View.GONE
                h.b2.visibility = if (active) View.VISIBLE else View.GONE
                h.b1.text = "반납하기"
                h.b2.text = "연장하기"
                h.b1.setOnClickListener { onAction1(o) }
                h.b2.setOnClickListener { onAction2(o) }
            } else {
                val st = o.optString("status", "")
                h.sub.text = "예약 #${o.optInt("reservation_id")} · 상태: $st"
                val canCancel = st == "ACTIVE" || st == "ASSIGNED"
                h.b1.visibility = if (canCancel) View.VISIBLE else View.GONE
                h.b2.visibility = View.GONE
                h.b1.text = "예약 취소"
                h.b1.setOnClickListener { onAction1(o) }
            }
        }
    }
}
