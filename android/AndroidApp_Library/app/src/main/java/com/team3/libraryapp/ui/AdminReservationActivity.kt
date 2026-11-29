package com.team3.libraryapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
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

class AdminReservationActivity : AppCompatActivity() {
    private val rows = mutableListOf<JSONObject>()
    private lateinit var adapter: ResRowAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_reservation)

        val rv = findViewById<RecyclerView>(R.id.rvAdminReservations)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = ResRowAdapter(rows)
        rv.adapter = adapter

        findViewById<Button>(R.id.btnAssignSubmit).setOnClickListener {
            val resId = findViewById<EditText>(R.id.etAssignResId).text.toString().toIntOrNull()
            val copyId = findViewById<EditText>(R.id.etAssignCopyId).text.toString().toIntOrNull()
            if (resId == null || copyId == null) {
                Toast.makeText(this, "예약 ID와 배정할 소장본 ID를 모두 입력하세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                try {
                    ApiClient.postObject("/api/admin/reservations/assign", JSONObject().apply {
                        put("actor_member_id", SessionManager.memberId(this@AdminReservationActivity))
                        put("reservation_id", resId)
                        put("copy_id", copyId)
                    })
                    Toast.makeText(this@AdminReservationActivity, "예약 #$resId 에 소장본 #$copyId 배정 완료", Toast.LENGTH_SHORT).show()
                    loadWaiting()
                } catch (e: Exception) {
                    Toast.makeText(this@AdminReservationActivity, e.message, Toast.LENGTH_LONG).show()
                }
            }
        }
        loadWaiting()
    }

    private fun loadWaiting() {
        val adminId = SessionManager.memberId(this).toString()
        lifecycleScope.launch {
            try {
                val arr = ApiClient.getArray("/api/admin/reservations", mapOf("actor_member_id" to adminId, "state" to "WAITING"))
                rows.clear()
                for (i in 0 until arr.length()) rows.add(arr.getJSONObject(i))
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                Toast.makeText(this@AdminReservationActivity, e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    class ResRowAdapter(private val items: List<JSONObject>) : RecyclerView.Adapter<ResRowAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val cat: TextView = v.findViewById(R.id.tvBookCategory)
            val title: TextView = v.findViewById(R.id.tvBookTitle)
            val author: TextView = v.findViewById(R.id.tvBookAuthor)
            val stock: TextView = v.findViewById(R.id.tvBookStock)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_book, parent, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val o = items[pos]
            h.cat.text = "RESERVATION #${o.optInt("reservation_id")} · BOOK #${o.optInt("book_id")}"
            h.title.text = o.optString("title")
            h.author.text = "예약자: ${o.optString("member_name")} (${o.optString("login_id")})"
            h.stock.text = "상태: ${o.optString("status")} · 만료일: ${o.optString("expires_at", "-")}"
        }
    }
}
