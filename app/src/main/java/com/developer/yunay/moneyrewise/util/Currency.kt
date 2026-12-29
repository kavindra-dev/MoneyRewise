package com.developer.yunay.moneyrewise.util

/** Formats an amount with the Indian digit grouping used in the design, e.g. 185000 -> "₹1,85,000". */
fun Long.toRupees(withSpace: Boolean = false): String {
    val negative = this < 0
    val digits = kotlin.math.abs(this).toString()
    val grouped = if (digits.length <= 3) digits else {
        val last3 = digits.takeLast(3)
        val rest = digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
        "$rest,$last3"
    }
    return (if (negative) "-" else "") + "₹" + (if (withSpace) " " else "") + grouped
}

/** Keeps only digits from user input and parses it, returning 0 for empty input. */
fun String.parseAmount(): Long = filter { it.isDigit() }.take(12).toLongOrNull() ?: 0L
