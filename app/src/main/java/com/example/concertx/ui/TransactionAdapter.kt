package com.example.concertx.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.concertx.data.TransactionItem
import com.example.concertx.databinding.ItemTransactionBinding
import com.example.concertx.util.imageLoader

class TransactionAdapter(
    private val onUpdate: (TransactionItem, Int) -> Unit,
    private val onDelete: (TransactionItem) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.VH>() {

    private val items = mutableListOf<TransactionItem>()

    fun submit(list: List<TransactionItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemTransactionBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTransactionBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val t = items[position]
        val b = holder.b
        b.tvTitle.text = t.title
        b.tvVenue.text = t.venue
        b.tvDate.text = t.date
        b.tvQuantity.text = "Quantity: ${t.quantity}"
        b.etQty.setText("")
        b.etQty.error = null
        imageLoader.load(holder.b.ivPoster, t.image)

        b.btnUpdate.setOnClickListener {
            val text = b.etQty.text.toString().trim()
            if (text.isEmpty()) {
                b.etQty.error = "Quantity must be filled"
                return@setOnClickListener
            }
            val qty = text.toIntOrNull()
            if (qty == null) {
                b.etQty.error = "Quantity must be a number"
                return@setOnClickListener
            }
            if (qty <= 0) {
                b.etQty.error = "Quantity must be more than 0"
                return@setOnClickListener
            }
            onUpdate(t, qty)
        }
        b.btnDelete.setOnClickListener { onDelete(t) }
    }
}
