package com.example.concertx.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest

/**
 * Password disimpan dalam bentuk hash SHA-256 (kolom Password varchar(255)).
 */
class DatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "concertx.db"
        private const val DB_VERSION = 1

        // "Transaction" adalah kata kunci SQLite, jadi selalu ditulis dengan tanda kutip.
        private const val T_TRANS = "\"Transaction\""

        @Volatile
        private var instance: DatabaseHelper? = null

        fun get(context: Context): DatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: DatabaseHelper(context.applicationContext).also { instance = it }
            }

        fun hash(password: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(password.toByteArray())
                .joinToString("") { "%02x".format(it) }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE Users (
                UserID INTEGER PRIMARY KEY AUTOINCREMENT,
                Email VARCHAR(255) NOT NULL,
                Username VARCHAR(255) NOT NULL UNIQUE COLLATE NOCASE,
                PhoneNumber VARCHAR(255) NOT NULL,
                Password VARCHAR(255) NOT NULL
            )"""
        )
        db.execSQL(
            """CREATE TABLE Concerts (
                ConcertID INTEGER PRIMARY KEY,
                Title VARCHAR(255) NOT NULL,
                Artist VARCHAR(255),
                Venue VARCHAR(255),
                City VARCHAR(255),
                Latitude REAL,
                Longitude REAL,
                Date VARCHAR(255),
                Price INTEGER,
                Image VARCHAR(255),
                Description VARCHAR(255),
                Stock INTEGER
            )"""
        )
        db.execSQL(
            """CREATE TABLE $T_TRANS (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserID INTEGER NOT NULL,
                ConcertID INTEGER NOT NULL,
                Quantity INTEGER NOT NULL,
                FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
                FOREIGN KEY (ConcertID) REFERENCES Concerts(ConcertID) ON DELETE CASCADE
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $T_TRANS")
        db.execSQL("DROP TABLE IF EXISTS Concerts")
        db.execSQL("DROP TABLE IF EXISTS Users")
        onCreate(db)
    }

    // ------------------------------------------------------------------ Users

    fun isUsernameTaken(username: String): Boolean =
        readableDatabase.rawQuery(
            "SELECT 1 FROM Users WHERE Username = ? COLLATE NOCASE", arrayOf(username)
        ).use { it.moveToFirst() }

    /** UserID auto-increment. Mengembalikan -1 bila gagal. */
    fun registerUser(username: String, password: String, email: String, phone: String): Long {
        val cv = ContentValues().apply {
            put("Username", username)
            put("Password", hash(password))
            put("Email", email)
            put("PhoneNumber", phone)
        }
        return writableDatabase.insert("Users", null, cv)
    }

    fun authenticate(username: String, password: String): User? =
        readableDatabase.rawQuery(
            "SELECT UserID, Username, Email, PhoneNumber FROM Users " +
                    "WHERE Username = ? COLLATE NOCASE AND Password = ?",
            arrayOf(username, hash(password))
        ).use { if (it.moveToFirst()) it.toUser() else null }

    fun getUserById(id: Int): User? =
        readableDatabase.rawQuery(
            "SELECT UserID, Username, Email, PhoneNumber FROM Users WHERE UserID = ?",
            arrayOf(id.toString())
        ).use { if (it.moveToFirst()) it.toUser() else null }

    // --------------------------------------------------------------- Concerts

    /**
     * Simpan data dari API. Concert yang sudah ada hanya diperbarui datanya,
     * kolom Stock tidak ditimpa agar stok hasil pembelian lokal tidak hilang.
     */
    fun upsertConcerts(list: List<Concert>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (c in list) {
                val cv = ContentValues().apply {
                    put("Title", c.title)
                    put("Artist", c.artist)
                    put("Venue", c.venue)
                    put("City", c.city)
                    put("Latitude", c.latitude)
                    put("Longitude", c.longitude)
                    put("Date", c.date)
                    put("Price", c.price)
                    put("Image", c.image)
                    put("Description", c.description)
                }
                val updated = db.update("Concerts", cv, "ConcertID = ?", arrayOf(c.id.toString()))
                if (updated == 0) {
                    cv.put("ConcertID", c.id)
                    cv.put("Stock", c.stock)
                    db.insert("Concerts", null, cv)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getAllConcerts(): List<Concert> =
        readableDatabase.rawQuery("SELECT * FROM Concerts ORDER BY ConcertID", null)
            .use { c -> buildList { while (c.moveToNext()) add(c.toConcert()) } }

    fun getConcert(id: Int): Concert? =
        readableDatabase.rawQuery("SELECT * FROM Concerts WHERE ConcertID = ?", arrayOf(id.toString()))
            .use { if (it.moveToFirst()) it.toConcert() else null }

    /** Pencarian lokal: title / artist / city, case-insensitive, partial match. */
    fun searchConcerts(keyword: String): List<Concert> {
        val kw = "%" + keyword.trim().lowercase()
            .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        return readableDatabase.rawQuery(
            """SELECT * FROM Concerts
               WHERE LOWER(Title) LIKE ? ESCAPE '\'
                  OR LOWER(Artist) LIKE ? ESCAPE '\'
                  OR LOWER(City) LIKE ? ESCAPE '\'
               ORDER BY ConcertID""",
            arrayOf(kw, kw, kw)
        ).use { c -> buildList { while (c.moveToNext()) add(c.toConcert()) } }
    }

    // ----------------------------------------------------------- Transactions

    /** Insert transaksi dan kurangi stok secara atomik. False bila stok tidak cukup. */
    fun buyTicket(userId: Int, concertId: Int, quantity: Int): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val stock = db.rawQuery(
                "SELECT Stock FROM Concerts WHERE ConcertID = ?", arrayOf(concertId.toString())
            ).use { if (it.moveToFirst()) it.getInt(0) else -1 }
            if (stock < quantity) return false

            db.execSQL(
                "UPDATE Concerts SET Stock = Stock - ? WHERE ConcertID = ?",
                arrayOf<Any>(quantity, concertId)
            )
            val cv = ContentValues().apply {
                put("UserID", userId)
                put("ConcertID", concertId)
                put("Quantity", quantity)
            }
            if (db.insert(T_TRANS, null, cv) == -1L) return false
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun getTransactions(userId: Int): List<TransactionItem> =
        readableDatabase.rawQuery(
            """SELECT t.TransactionID, t.ConcertID, c.Title, c.Venue, c.Date, c.Image, t.Quantity
               FROM $T_TRANS t JOIN Concerts c ON c.ConcertID = t.ConcertID
               WHERE t.UserID = ?
               ORDER BY t.TransactionID DESC""",
            arrayOf(userId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        TransactionItem(
                            id = c.getInt(0), concertId = c.getInt(1),
                            title = c.getString(2) ?: "", venue = c.getString(3) ?: "",
                            date = c.getString(4) ?: "", image = c.getString(5) ?: "",
                            quantity = c.getInt(6)
                        )
                    )
                }
            }
        }

    fun updateTransactionQuantity(transactionId: Int, quantity: Int): Boolean {
        val cv = ContentValues().apply { put("Quantity", quantity) }
        return writableDatabase.update(T_TRANS, cv, "TransactionID = ?", arrayOf(transactionId.toString())) > 0
    }

    fun deleteTransaction(transactionId: Int): Boolean =
        writableDatabase.delete(T_TRANS, "TransactionID = ?", arrayOf(transactionId.toString())) > 0

    // ---------------------------------------------------------------- mapping

    private fun Cursor.str(col: String) = getString(getColumnIndexOrThrow(col)) ?: ""
    private fun Cursor.int(col: String) = getInt(getColumnIndexOrThrow(col))
    private fun Cursor.dbl(col: String) = getDouble(getColumnIndexOrThrow(col))

    private fun Cursor.toUser() = User(getInt(0), getString(1) ?: "", getString(2) ?: "", getString(3) ?: "")

    private fun Cursor.toConcert() = Concert(
        id = int("ConcertID"), title = str("Title"), artist = str("Artist"),
        venue = str("Venue"), city = str("City"),
        latitude = dbl("Latitude"), longitude = dbl("Longitude"),
        date = str("Date"), price = int("Price"), image = str("Image"),
        description = str("Description"), stock = int("Stock")
    )
}
