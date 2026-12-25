package com.example.data

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun formatCurrency(amount: Double): String {
    val format = NumberFormat.getCurrencyInstance(Locale.US)
    return format.format(amount)
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Just now"
    return SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.US).format(date)
}

fun formatShortDate(epochMs: Long): String {
    if (epochMs <= 0L) return "Pending"
    return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(epochMs))
}

fun formatExpiryCountdown(expiresAtEpochMs: Long): String {
    val remaining = expiresAtEpochMs - System.currentTimeMillis()
    if (remaining <= 0L) return "Expired"
    val days = TimeUnit.MILLISECONDS.toDays(remaining)
    val hours = TimeUnit.MILLISECONDS.toHours(remaining) % 24
    return when {
        days >= 1 -> "Expires in ${days}d ${hours}h"
        hours >= 1 -> "Expires in ${hours}h"
        else -> "Expires soon"
    }
}

fun evaluatePromoDiscount(code: String): Pair<String?, Double> {
    return when (code.trim().uppercase(Locale.US)) {
        "JITU20" -> "JITU20" to 0.20
        "GROW10" -> "GROW10" to 0.10
        "LAUNCH15" -> "LAUNCH15" to 0.15
        else -> null to 0.0
    }
}

fun formatCardNumberInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(16)
    return digits.chunked(4).joinToString(" ")
}

fun formatExpiryInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(4)
    return if (digits.length > 2) "${digits.take(2)}/${digits.drop(2)}" else digits
}
