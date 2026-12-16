package com.example.concertx.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.data.DatabaseHelper
import com.example.concertx.databinding.FragmentHomeBinding
import com.example.concertx.network.ConcertApi

class HomeFragment : Fragment() {

    private var _b: FragmentHomeBinding? = null
    private val b get() = _b!!
    private lateinit var db: DatabaseHelper
    private lateinit var adapter: ConcertAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentHomeBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        db = DatabaseHelper.get(requireContext())

        adapter = ConcertAdapter { concert ->
            startActivity(
                Intent(requireContext(), ConcertDetailActivity::class.java)
                    .putExtra(ConcertDetailActivity.EXTRA_ID, concert.id)
            )
        }
        b.rvConcerts.layoutManager = LinearLayoutManager(requireContext())
        b.rvConcerts.adapter = adapter

        b.ivSearch.setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }

        showLocal()      // tampilkan cache dulu
        fetchFromApi()   // lalu sinkronkan dari API
    }

    private fun showLocal() {
        val list = db.getAllConcerts()
        adapter.submit(list)
        b.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun fetchFromApi() {
        b.progress.visibility = View.VISIBLE
        ConcertApi.fetch(
            requireContext(), TAG,
            onSuccess = { list ->
                if (_b != null) {
                    db.upsertConcerts(list)
                    b.progress.visibility = View.GONE
                    showLocal()
                }
            },
            onError = { msg ->
                if (_b != null) {
                    b.progress.visibility = View.GONE
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    override fun onDestroyView() {
        ConcertApi.cancel(requireContext(), TAG)
        _b = null
        super.onDestroyView()
    }

    companion object {
        private const val TAG = "home_fetch"
    }
}
