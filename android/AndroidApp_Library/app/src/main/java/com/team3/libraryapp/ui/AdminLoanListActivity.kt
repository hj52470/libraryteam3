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

class AdminLoanListActivity : AppCompatActivity() {
    private val list = mutableListOf<JSONObject>()
    private lateinit var adapter: SimpleRowAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_loan_list)

        val rv = findViewById<RecyclerView>(R.id.rvAdminLoans)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = SimpleRowAdapter(list)
        rv.adapter = adapter

        val adminId = SessionManager.memberId(this)
        findViewById<Button>(R.id.btnAdminAddBook).setOnClickListener {
            val title = findViewById<EditText>(R.id.etNewBookTitle).text.toString().trim()
            val author = findViewById<EditText>(R.id.etNewBookAuthor).text.toString().trim()
            val cat = findViewById<EditText>(R.id.etNewBookCategory).text.toString().trim()
            if (title.isEmpty() || author.isEmpty()) return@setOnClickListener
            lifecycleScope.launch {
                try {
                    val res = ApiClient.postObject("/api/admin/books", JSONObject().apply {
                        put("actor_member_id", adminId)
                        put("title", title)
                        put("author", author)
                        put("category", cat.ifEmpty { "일반" })
                    })
                    Toast.makeText(this@AdminLoanListActivity, "신규 도서 등록 완료 (ID: ${res.optInt("book_id")})", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this@AdminLoanListActivity, e.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        findViewById<Button>(R.id.btnAdminAddCopy).setOnClickListener {
            val bid = findViewById<EditText>(R.id.etTargetBookIdCopy).text.toString().toIntOrNull() ?: return@setOnClickListener
            lifecycleScope.launch {
                try {
                    val res = ApiClient.postObject("/api/admin/copies", JSONObject().apply {
                        put("actor_member_id", adminId)
                        put("book_id", bid)
                    })
                    Toast.makeText(this@AdminLoanListActivity, "소장본 추가 완료 (Copy ID: ${res.optInt("copy_id")})", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this@AdminLoanListActivity, e.message, Toast.LENGTH_LONG).show()
                }
            }
        }
        loadLoans()
    }

    private fun loadLoans() {
        lifecycleScope.launch {
            try {
                val arr = ApiClient.getArray("/api/admin/loans", mapOf("actor_member_id" to SessionManager.memberId(this@AdminLoanListActivity).toString()))
                list.clear()
                for (i in 0 until arr.length()) list.add(arr.getJSONObject(i))
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                Toast.makeText(this@AdminLoanListActivity, e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    class SimpleRowAdapter(private val items: List<JSONObject>) : RecyclerView.Adapter<SimpleRowAdapter.VH>() {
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
            h.cat.text = "LOAN #${o.optInt("loan_id")} · COPY #${o.optInt("copy_id")}"
            h.title.text = o.optString("title")
            h.author.text = "대출자: ${o.optString("member_name")} (${o.optString("login_id")})"
            h.stock.text = "반납 예정일: ${o.optString("due_date")}"
        }
    }
}
