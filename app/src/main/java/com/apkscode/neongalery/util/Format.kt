package com.apkscode.neongalery.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun Long.asClock(): String {
    val total = (this / 1000L).coerceAtLeast(0L)
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%02d:%02d", m, s)
}

fun Long.asBytes(): String {
    if (this <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = this.toDouble()
    var index = 0
    while (value >= 1024.0 && index < units.lastIndex) {
        value /= 1024.0
        index++
    }
    return if (index == 0) "$this B" else String.format(Locale.US, "%.1f %s", value, units[index])
}

fun Long.asDate(): String = DateTimeFormatter
    .ofPattern("dd MMM yyyy", Locale.getDefault())
    .format(instant().atZone(ZoneId.systemDefault()).toLocalDateTime())

fun Long.asDateTime(): String = DateTimeFormatter
    .ofPattern("dd MMM yyyy • HH:mm", Locale.getDefault())
    .format(instant().atZone(ZoneId.systemDefault()).toLocalDateTime())

fun Long.asDayTitle(): String {
    val date = instant().atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    return when (date) {
        today -> "HOY"
        yesterday -> "AYER"
        else -> DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
            .format(date)
            .uppercase(Locale.getDefault())
    }
}

fun Long.asDayHeader(): String {
    val date = instant().atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> "HOY"
        today.minusDays(1) -> "AYER"
        else -> DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
            .format(date)
            .uppercase(Locale.getDefault())
    }
}

fun Long.asMonthHeader(): String = DateTimeFormatter
    .ofPattern("MMMM yyyy", Locale.getDefault())
    .format(instant().atZone(ZoneId.systemDefault()).toLocalDate())
    .uppercase(Locale.getDefault())

private fun Long.instant(): Instant = Instant.ofEpochMilli(this)
