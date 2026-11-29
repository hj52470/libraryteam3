package com.team3.libraryapp.ui

import android.content.Intent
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

class MainActivity : AppCompatActivity() {
    private val books = mutableListOf<JSONObject>()
    private lateinit var adapter: BookAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<TextView>(R.id.tvMemberGreeting).text = "${SessionManager.name(this)} 님 · 아카이브"
        val rv = findViewById<RecyclerView>(R.id.rvBooks)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = BookAdapter(books) { book ->
            startActivity(Intent(this, BookDetailActivity::class.java).apply {
                putExtra("book_json", book.toString())
            })
        }
        rv.adapter = adapter

        val etKeyword = findViewById<EditText>(R.id.etSearchKeyword)
        findViewById<Button>(R.id.btnSearchBooks).setOnClickListener {
            loadBooks(etKeyword.text.toString().trim())
        }
        findViewById<Button>(R.id.btnMyHistory).setOnClickListener {
            startActivity(Intent(this, MyHistoryActivity::class.java))
        }
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            SessionManager.clear(this)
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
        loadBooks(findViewById<EditText>(R.id.etSearchKeyword).text.toString().trim())
    }

    private fun loadProfile() {
        val mid = SessionManager.memberId(this)
        lifecycleScope.launch {
            try {
                val p = ApiClient.getObject("/api/members/$mid/profile")
                val active = p.optInt("active_loan_count", 0)
                val avail = p.optInt("available_loan_slots", 5)
                findViewById<TextView>(R.id.tvLoanSlotStatus).text = "대출 중 ${active}권 · 잔여 대출 가능 ${avail}권"
            } catch (_: Exception) {}
        }
    }

    private fun loadBooks(keyword: String) {
        lifecycleScope.launch {
            try {
                val arr = ApiClient.getArray("/api/books", mapOf("keyword" to keyword.ifEmpty { null }))
                books.clear()
                for (i in 0 until arr.length()) books.add(arr.getJSONObject(i))
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    class BookAdapter(
        private val items: List<JSONObject>,
        private val onClick: (JSONObject) -> Unit
    ) : RecyclerView.Adapter<BookAdapter.VH>() {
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
            val b = items[pos]
            h.cat.text = b.optString("category", "ARCHIVE").uppercase()
            h.title.text = b.optString("title")
            h.author.text = "${b.optString("author")} · ${b.optString("publisher", "-")}"
            val avail = b.optInt("available_copies", 0)
            val total = b.optInt("total_copies", 0)
            h.stock.text = "대출 가능 소장본: ${avail} / ${total}권"
            h.itemView.setOnClickListener { onClick(b) }
        }
    }
}
