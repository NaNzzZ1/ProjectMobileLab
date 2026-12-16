package com.example.concertx.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.concertx.data.Concert
import com.example.concertx.data.DatabaseHelper
import com.example.concertx.databinding.ActivityConcertDetailBinding
import com.example.concertx.util.Format
import com.example.concertx.util.SessionManager
import com.example.concertx.util.imageLoader
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

class ConcertDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "concert_id"
    }

    private lateinit var b: ActivityConcertDetailBinding
    private lateinit var db: DatabaseHelper
    private lateinit var concert: Concert

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityConcertDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.btnBack.setOnClickListener { finish() }
        db = DatabaseHelper.get(this)

        val found = db.getConcert(intent.getIntExtra(EXTRA_ID, -1))
        if (found == null) {
            Toast.makeText(this, "Concert not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        concert = found
        bind()

        b.etQuantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b4: Int, c: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val qty = s?.toString()?.trim()?.toIntOrNull()
                b.btnBuy.isEnabled = qty != null && qty > 0
            }
        })
        b.btnBuy.setOnClickListener { buy() }

        val mapFragment = supportFragmentManager.findFragmentById(b.map.id) as SupportMapFragment
        mapFragment.getMapAsync { map ->
            val position = LatLng(concert.latitude, concert.longitude)
            map.addMarker(MarkerOptions().position(position).title(concert.venue))
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))
            map.uiSettings.isZoomControlsEnabled = true
        }
    }

    private fun bind() {
        b.tvTitle.text = concert.title
        b.tvVenue.text = concert.venue
        b.tvCity.text = concert.city
        b.tvDate.text = concert.date
        b.tvPrice.text = Format.rupiah(concert.price)
        b.tvStock.text = "Available tickets: ${concert.stock}"
        b.tvDescription.text = concert.description
        imageLoader.load(b.ivPoster, concert.image)
    }

    private fun buy() {
        val text = b.etQuantity.text.toString().trim()
        if (text.isEmpty()) return toast("Quantity must be filled")
        val qty = text.toIntOrNull() ?: return toast("Quantity must be a number")
        if (qty <= 0) return toast("Quantity must be more than 0")

        // Ambil stok terbaru dari database
        val latest = db.getConcert(concert.id) ?: return toast("Concert not found")
        if (qty > latest.stock) return toast("Quantity exceeds available stock (${latest.stock})")

        val userId = SessionManager(this).userId()
        if (db.buyTicket(userId, concert.id, qty)) {
            toast("Ticket purchased successfully")
            concert = db.getConcert(concert.id) ?: concert
            b.tvStock.text = "Available tickets: ${concert.stock}"
            b.etQuantity.setText("")
        } else {
            toast("Purchase failed, please try again")
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
