package com.example.concertx.data

data class User(
    val id: Int,
    val username: String,
    val email: String,
    val phone: String
)

data class Concert(
    val id: Int,
    val title: String,
    val artist: String,
    val venue: String,
    val city: String,
    val latitude: Double,
    val longitude: Double,
    val date: String,
    val price: Int,
    val image: String,
    val description: String,
    val stock: Int
)

/** Hasil join antara tabel Transaction dan Concerts untuk ditampilkan di Transaction Section. */
data class TransactionItem(
    val id: Int,
    val concertId: Int,
    val title: String,
    val venue: String,
    val date: String,
    val image: String,
    val quantity: Int
)
