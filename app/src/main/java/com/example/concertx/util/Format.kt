package com.example.concertx.util

import java.text.NumberFormat
import java.util.Locale

object Format {
    fun rupiah(value: Int): String =
        NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply { maximumFractionDigits = 0 }.format(value)
}
