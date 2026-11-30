package com.example.domain.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return calendarToEpochDay(cal)
    }

    fun currentTimeMinutes(): Int {
        val cal = Calendar.getInstance()
        return (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).coerceIn(0, 1439)
    }

    fun monthStartEpochDay(todayEpochDay: Long = todayEpochDay()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochDayToMillis(todayEpochDay)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return calendarToEpochDay(cal)
    }

    fun millisToEpochDay(millis: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return calendarToEpochDay(cal)
    }

    fun epochDayToMillis(epochDay: Long): Long {
        val cal = Calendar.getInstance().apply {
            set(1970, Calendar.JANUARY, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, epochDay.toInt())
        }
        return cal.timeInMillis
    }

    fun utcMillisToLocalEpochDay(utcMillis: Long): Long {
        return utcMillis / MILLIS_PER_DAY
    }

    fun localEpochDayToUtcMillis(epochDay: Long): Long {
        return epochDay * MILLIS_PER_DAY
    }

    fun isWeekend(epochDay: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = epochDayToMillis(epochDay) }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        return dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
    }

    fun formatShortDayLabel(epochDay: Long): String {
        val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
        return sdf.format(epochDayToMillis(epochDay))
    }

    fun formatAxisDay(epochDay: Long): String {
        val sdf = SimpleDateFormat("d MMM", Locale.getDefault())
        return sdf.format(epochDayToMillis(epochDay))
    }

    fun formatRelativeDate(epochDay: Long, today: Long = todayEpochDay()): String {
        return when (epochDay) {
            today -> "Today"
            today - 1 -> "Yesterday"
            else -> {
                val sdf = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
                sdf.format(epochDayToMillis(epochDay))
            }
        }
    }

    fun formatTime(timeMinutes: Int): String {
        val safe = timeMinutes.coerceIn(0, 1439)
        val hour24 = safe / 60
        val minute = safe % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
    }

    fun formatDateTime(epochDay: Long, timeMinutes: Int, today: Long = todayEpochDay()): String {
        return "${formatRelativeDate(epochDay, today)} · ${formatTime(timeMinutes)}"
    }

    fun formatCsvDate(epochDay: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(epochDayToMillis(epochDay))
    }

    fun formatDisplayDate(epochDay: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.US)
        return sdf.format(epochDayToMillis(epochDay))
    }

    private fun calendarToEpochDay(cal: Calendar): Long {
        val year = cal.get(Calendar.YEAR)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val ref = Calendar.getInstance().apply {
            set(1970, Calendar.JANUARY, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val target = Calendar.getInstance().apply {
            set(year, Calendar.JANUARY, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, dayOfYear - 1)
        }
        val diff = target.timeInMillis - ref.timeInMillis
        return kotlin.math.round(diff.toDouble() / MILLIS_PER_DAY.toDouble()).toLong()
    }
}
