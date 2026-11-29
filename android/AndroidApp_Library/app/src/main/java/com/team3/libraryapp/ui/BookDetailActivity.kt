package com.team3.libraryapp.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.team3.libraryapp.R
import com.team3.libraryapp.SessionManager
import com.team3.libraryapp.network.ApiClient
import kotlinx.coroutines.launch
import org.json.JSONObject

class BookDetailActivity : AppCompatActivity() {
    private var bookId = 0
    private val copies = mutableListOf<JSONObject>()
    private lateinit var adapter: CopyAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_book_detail)

        val book = JSONObject(intent.getStringExtra("book_json") ?: "{}")
        bookId = book.optInt("book_id")
        findViewById<TextView>(R.id.tvDetailTitle).text = book.optString("title")
        findViewById<TextView>(R.id.tvDetailMeta).text =
            "${book.optString("author")} · ${book.optString("publisher", "-")} · ${book.optString("category", "-")}"

        val rv = findViewById<RecyclerView>(R.id.rvCopies)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = CopyAdapter(copies) { copyId -> checkoutCopy(copyId) }
        rv.adapter = adapter

        findViewById<Button>(R.id.btnReserveBook).setOnClickListener {
            lifecycleScope.launch {
                try {
                    ApiClient.postObject("/api/reservations", JSONObject().apply {
                        put("member_id", SessionManager.memberId(this@BookDetailActivity))
                        put("book_id", bookId)
                    })
                    Toast.makeText(this@BookDetailActivity, "예약 신청이 완료되었습니다.", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this@BookDetailActivity, e.message, Toast.LENGTH_LONG).show()
                }
            }
        }
        loadCopies()
    }

    private fun loadCopies() {
        lifecycleScope.launch {
            try {
                val arr = ApiClient.getArray("/api/books/$bookId/copies")
                copies.clear()
                for (i in 0 until arr.length()) copies.add(arr.getJSONObject(i))
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                Toast.makeText(this@BookDetailActivity, e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkoutCopy(copyId: Int) {
        lifecycleScope.launch {
            try {
                ApiClient.postObject("/api/loans/checkout", JSONObject().apply {
                    put("member_id", SessionManager.memberId(this@BookDetailActivity))
                    put("copy_id", copyId)
                })
                Toast.makeText(this@BookDetailActivity, "소장본 #$copyId 대출 완료", Toast.LENGTH_SHORT).show()
                loadCopies()
            } catch (e: Exception) {
                Toast.makeText(this@BookDetailActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    class CopyAdapter(
        private val items: List<JSONObject>,
        private val onCheckout: (Int) -> Unit
    ) : RecyclerView.Adapter<CopyAdapter.VH>() {
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val code: TextView = v.findViewById(R.id.tvCopyCode)
            val status: TextView = v.findViewById(R.id.tvCopyStatus)
            val btn: Button = v.findViewById(R.id.btnCheckoutCopy)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_copy, parent, false))
        override fun getItemCount() = items.size
        override fun onBindViewHolder(h: VH, pos: Int) {
            val c = items[pos]
            val cid = c.optInt("copy_id")
            val st = c.optString("status", "AVAILABLE")
            h.code.text = "소장본 ID #$cid"
            h.status.text = st
            val avail = st == "AVAILABLE"
            h.status.setTextColor(ContextCompat.getColor(h.itemView.context, if (avail) R.color.status_available else R.color.status_loaned))
            h.btn.isEnabled = avail
            h.btn.alpha = if (avail) 1.0f else 0.35f
            h.btn.setOnClickListener { onCheckout(cid) }
        }
    }
}
