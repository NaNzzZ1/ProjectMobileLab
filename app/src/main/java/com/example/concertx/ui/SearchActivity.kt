package com.example.concertx.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.data.DatabaseHelper
import com.example.concertx.databinding.ActivitySearchBinding

class SearchActivity : AppCompatActivity() {

    private lateinit var b: ActivitySearchBinding
    private lateinit var db: DatabaseHelper
    private lateinit var adapter: ConcertAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(b.root)
        db = DatabaseHelper.get(this)

        adapter = ConcertAdapter { concert ->
            startActivity(
                Intent(this, ConcertDetailActivity::class.java)
                    .putExtra(ConcertDetailActivity.EXTRA_ID, concert.id)
            )
        }
        b.rvResults.layoutManager = LinearLayoutManager(this)
        b.rvResults.adapter = adapter

        b.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b4: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) = search(s?.toString().orEmpty())
        })

        search("")
    }

    private fun search(keyword: String) {
        val result = db.searchConcerts(keyword)
        adapter.submit(result)
        b.tvEmpty.visibility = if (result.isEmpty()) View.VISIBLE else View.GONE
    }
}
