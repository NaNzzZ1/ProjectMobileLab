package com.example.concertx.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.concertx.data.DatabaseHelper
import com.example.concertx.databinding.FragmentTransactionBinding
import com.example.concertx.util.SessionManager

class TransactionFragment : Fragment() {

    private var _b: FragmentTransactionBinding? = null
    private val b get() = _b!!
    private lateinit var db: DatabaseHelper
    private lateinit var adapter: TransactionAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, s: Bundle?): View {
        _b = FragmentTransactionBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        db = DatabaseHelper.get(requireContext())
        adapter = TransactionAdapter(
            onUpdate = { item, qty ->
                if (db.updateTransactionQuantity(item.id, qty)) {
                    Toast.makeText(requireContext(), "Transaction updated", Toast.LENGTH_SHORT).show()
                    load()
                }
            },
            onDelete = { item -> confirmDelete(item.id, item.title) }
        )
        b.rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        b.rvTransactions.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        val list = db.getTransactions(SessionManager(requireContext()).userId())
        adapter.submit(list)
        b.tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun confirmDelete(id: Int, title: String) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Transaction")
            .setMessage("Are you sure you want to delete your ticket transaction for \"$title\"?")
            .setPositiveButton("Delete") { _, _ ->
                if (db.deleteTransaction(id)) {
                    Toast.makeText(requireContext(), "Transaction deleted", Toast.LENGTH_SHORT).show()
                    load()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}
