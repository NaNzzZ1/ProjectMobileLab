package com.example.concertx.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.concertx.data.Concert
import com.example.concertx.databinding.ItemConcertBinding
import com.example.concertx.util.imageLoader

/** Dipakai bersama oleh Home Section dan Search Page. */
class ConcertAdapter(private val onClick: (Concert) -> Unit) :
    RecyclerView.Adapter<ConcertAdapter.VH>() {

    private val items = mutableListOf<Concert>()

    fun submit(list: List<Concert>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    inner class VH(val b: ItemConcertBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemConcertBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val c = items[position]
        holder.b.tvTitle.text = c.title
        holder.b.tvVenue.text = c.venue
        holder.b.tvCity.text = c.city
        holder.b.tvDate.text = c.date
        imageLoader.load(holder.b.ivPoster, c.image)
        holder.b.root.setOnClickListener { onClick(c) }
    }
}
