package com.example.concertx.network

import android.content.Context
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import com.example.concertx.data.Concert
import org.json.JSONArray
import org.json.JSONObject

/** ngambil data concert dari JSON API pake Volley. */
object ConcertApi {

    const val URL =
        "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"

    private val VENUE_COORDS = mapOf(
        "indonesia arena" to Pair(-6.2153, 106.8036),
        "jogja expo center" to Pair(-7.7956, 110.3865),
        "grand city convex" to Pair(-7.2575, 112.7521)
    )
    private val LOCAL_POSTERS = mapOf(
        1 to "poster1",
        2 to "poster2",
        3 to "poster3"
    )

    private var queue: RequestQueue? = null
    private fun queue(ctx: Context): RequestQueue =
        queue ?: Volley.newRequestQueue(ctx.applicationContext).also { queue = it }

    fun fetch(
        ctx: Context,
        tag: String,
        onSuccess: (List<Concert>) -> Unit,
        onError: (String) -> Unit
    ) {
        val request = StringRequest(
            Request.Method.GET, URL,
            { body ->
                val result = try {
                    parse(body)
                } catch (e: Exception) {
                    null
                }
                if (result != null) onSuccess(result) else onError("Concert data format is invalid")
            },
            { error -> onError("Failed to load concerts: ${error.message ?: "network error"}") }
        )
        request.tag = tag
        queue(ctx).add(request)
    }

    fun cancel(ctx: Context, tag: String) = queue(ctx).cancelAll(tag)

    // ---------------------------------------------------------------- parsing

    /** Parser toleran:nerima array langsung atau ga object yang membungkus array. */
    fun parse(body: String): List<Concert> {
        val text = body.trim().removePrefix("﻿")
        val array: JSONArray = if (text.startsWith("[")) {
            JSONArray(text)
        } else {
            val obj = JSONObject(text)
            var found: JSONArray? = null
            for (key in obj.keys()) {
                val v = obj.opt(key)
                if (v is JSONArray) { found = v; break }
            }
            found ?: JSONArray()
        }

        val list = mutableListOf<Concert>()
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val m = HashMap<String, Any?>()
            for (k in o.keys()) {
                m[k.lowercase().replace("_", "").replace("-", "")] = o.opt(k)
            }

            val venue = m.s("venue", "location")
            var lat = m.s("latitude", "lat").toDoubleOrNull() ?: 0.0
            var lng = m.s("longitude", "lng", "lon", "long").toDoubleOrNull() ?: 0.0
            if (lat == 0.0 && lng == 0.0) {
                VENUE_COORDS.entries.firstOrNull { venue.lowercase().contains(it.key) }?.let {
                    lat = it.value.first
                    lng = it.value.second
                }
            }

            list.add(
                Concert(
                    id = m.s("concertid", "id").toDoubleOrNull()?.toInt() ?: (i + 1),
                    title = m.s("title", "name", "concerttitle"),
                    artist = m.s("artist", "performer"),
                    venue = venue,
                    city = m.s("city"),
                    latitude = lat,
                    longitude = lng,
                    date = m.s("date", "concertdate"),
                    price = m.s("price").toIntLoose(),
                    image = m.s("image", "poster", "imageurl", "img"),
                    description = m.s("description", "desc"),
                    stock = m.s("stock", "availablestock", "tickets").toIntLoose()
                )
            )
        }
        return list
    }

    private fun Map<String, Any?>.s(vararg keys: String): String {
        for (k in keys) {
            val v = this[k]
            if (v != null && v != JSONObject.NULL) return v.toString()
        }
        return ""
    }

    private fun String.toIntLoose(): Int =
        toDoubleOrNull()?.toInt() ?: filter { it.isDigit() }.toIntOrNull() ?: 0
}
