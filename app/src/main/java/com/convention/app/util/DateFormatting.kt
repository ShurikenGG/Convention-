package com.convention.app.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Date/time labels for the ledger, receipt and settlements archive. */
object DateFormatting {

    private val locale: Locale get() = Locale.US

    /** Ledger day header, e.g. "Tuesday, Dec 29". */
    fun formatGroupDate(dateEpochDay: Long): String =
        LocalDate.ofEpochDay(dateEpochDay)
            .format(DateTimeFormatter.ofPattern("EEEE, MMM d", locale))

    /** Full date for pickers/receipts, e.g. "Tue, Dec 29, 2026". */
    fun formatLongDate(date: LocalDate): String =
        date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", locale))

    fun formatLongDate(dateEpochDay: Long): String = formatLongDate(LocalDate.ofEpochDay(dateEpochDay))

    /** Short range for settlement cards, e.g. "Dec 27 – Dec 29, 2026". */
    fun formatRange(fromEpochDay: Long?, toEpochDay: Long?): String {
        if (fromEpochDay == null || toEpochDay == null) return "No entries"
        val from = LocalDate.ofEpochDay(fromEpochDay)
        val to = LocalDate.ofEpochDay(toEpochDay)
        val fromText = from.format(DateTimeFormatter.ofPattern("MMM d", locale))
        val toText = to.format(DateTimeFormatter.ofPattern("MMM d, yyyy", locale))
        return if (fromEpochDay == toEpochDay) toText else "$fromText – $toText"
    }

    /** Time of day for a timestamp, e.g. "14:32". */
    fun formatTime(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(ZoneOffset.UTC)
            .format(DateTimeFormatter.ofPattern("HH:mm", locale))

    /** Date + time for settlement cards / receipt footers, e.g. "Dec 29, 2026 · 14:32". */
    fun formatDateTime(timestamp: Long): String {
        val dateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneOffset.UTC)
        val date = dateTime.format(DateTimeFormatter.ofPattern("MMM d, yyyy", locale))
        val time = dateTime.format(DateTimeFormatter.ofPattern("HH:mm", locale))
        return "$date · $time"
    }

    fun epochDayToMillisUtc(dateEpochDay: Long): Long =
        LocalDate.ofEpochDay(dateEpochDay).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun millisUtcToLocalDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
}
