package com.amanvilla.materialsstoke.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

fun formatQuantity(value: Double): String {
    val safe = if (value < 0.0) 0.0 else value
    val rounded = (safe * 100.0).roundToLong() / 100.0
    val asLong = rounded.toLong()
    return if (abs(rounded - asLong) < 0.0001) {
        asLong.toString()
    } else {
        val text = String.format(Locale.US, "%.2f", rounded)
        text.trimEnd('0').trimEnd('.')
    }
}

fun formatTimestamp(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (epochMillis <= 0L) return "Unknown"
    val diff = nowMillis - epochMillis
    return when {
        diff < 60_000L && diff >= 0L -> "Just now"
        diff < 3_600_000L && diff >= 0L -> "${diff / 60_000L}m ago"
        diff < 86_400_000L && diff >= 0L -> "${diff / 3_600_000L}h ago"
        else -> {
            val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
            sdf.format(Date(epochMillis))
        }
    }
}

fun formatExportDateTime(epochMillis: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    return sdf.format(Date(epochMillis))
}
