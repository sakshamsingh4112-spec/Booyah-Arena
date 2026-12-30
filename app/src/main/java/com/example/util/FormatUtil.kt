package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object FormatUtil {
    private val inrLocale = Locale.forLanguageTag("en-IN")
    private val numberFormat = NumberFormat.getIntegerInstance(inrLocale)
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    private val shortDateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    // 1 January 2027 00:00:00 local time
    val TOURNAMENT_LAUNCH_MILLIS: Long = Calendar.getInstance().apply {
        set(2027, Calendar.JANUARY, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun isBeforeTournamentLaunch(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return nowMillis < TOURNAMENT_LAUNCH_MILLIS
    }

    fun launchCountdownText(nowMillis: Long = System.currentTimeMillis()): String {
        val diff = (TOURNAMENT_LAUNCH_MILLIS - nowMillis).coerceAtLeast(0L)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff) % 24
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
        return when {
            days > 1 -> "$days days $hours hrs left"
            days == 1L -> "1 day $hours hrs left"
            hours > 0 -> "$hours hrs $minutes min left"
            else -> "$minutes min left"
        }
    }

    fun formatCoins(value: Int): String = numberFormat.format(value)

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun formatShortDate(millis: Long): String = shortDateFormat.format(Date(millis))
}
