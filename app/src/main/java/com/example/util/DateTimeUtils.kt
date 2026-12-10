package com.example.util

import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class LocalDateSelection(
    val year: Int,
    val month0Based: Int,
    val dayOfMonth: Int
)

object ScheduleDateTimeHelper {
    private val indoLocale = Locale("id", "ID")

    fun localDateFromMillis(
        millis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LocalDateSelection {
        val localDate = Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()
        return LocalDateSelection(
            year = localDate.year,
            month0Based = localDate.monthValue - 1,
            dayOfMonth = localDate.dayOfMonth
        )
    }

    fun addDaysToToday(
        daysOffset: Int,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LocalDateSelection {
        val target = Instant.ofEpochMilli(nowMillis)
            .atZone(zoneId)
            .toLocalDate()
            .plusDays(daysOffset.toLong())
        return LocalDateSelection(
            year = target.year,
            month0Based = target.monthValue - 1,
            dayOfMonth = target.dayOfMonth
        )
    }

    fun dayOffsetFromToday(
        date: LocalDateSelection,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val chosen = LocalDate.of(date.year, date.month0Based + 1, date.dayOfMonth)
        return ChronoUnit.DAYS.between(today, chosen).toInt()
    }

    fun combineLocalDateAndTime(
        date: LocalDateSelection,
        hour: Int,
        minute: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val localDate = LocalDate.of(date.year, date.month0Based + 1, date.dayOfMonth)
        return localDate.atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun localDateToUtcPickerMillis(date: LocalDateSelection): Long {
        return LocalDate.of(date.year, date.month0Based + 1, date.dayOfMonth)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    }

    fun utcPickerMillisToLocalDate(utcMillis: Long): LocalDateSelection {
        val utcDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
        return LocalDateSelection(
            year = utcDate.year,
            month0Based = utcDate.monthValue - 1,
            dayOfMonth = utcDate.dayOfMonth
        )
    }

    fun endOfTodayLocalMillis(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return today.atTime(23, 59, 59, 999_000_000)
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    }

    fun endOfTodayUtcPickerMillis(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        return today.atTime(23, 59, 59, 999_000_000)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()
    }

    fun mergeTransactionDateKeepingTime(
        selectedDate: LocalDateSelection,
        baseTimeMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Long {
        val baseZoned = Instant.ofEpochMilli(baseTimeMillis).atZone(zoneId)
        val localDate = LocalDate.of(selectedDate.year, selectedDate.month0Based + 1, selectedDate.dayOfMonth)
        val combined = localDate.atTime(baseZoned.toLocalTime())
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
        val endOfToday = endOfTodayLocalMillis(nowMillis, zoneId)
        return combined.coerceAtMost(endOfToday)
    }

    fun isOnOrBeforeToday(
        millis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        return millis in 1L..endOfTodayLocalMillis(nowMillis, zoneId)
    }

    fun formatClockTime(hour: Int, minute: Int): String =
        "%02d:%02d".format(Locale.US, hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun formatDateWithDay(millis: Long): String {
        if (millis <= 0L) return "-"
        return SimpleDateFormat("EEE, dd MMM yyyy", indoLocale).format(Date(millis))
    }

    fun formatDateWithDay(
        date: LocalDateSelection,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val millis = combineLocalDateAndTime(date, 12, 0, zoneId)
        return formatDateWithDay(millis)
    }

    fun formatAgendaSchedulePreview(
        date: LocalDateSelection,
        hour: Int,
        minute: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val millis = combineLocalDateAndTime(date, hour, minute, zoneId)
        return SimpleDateFormat("EEE, dd MMM yyyy • HH:mm", indoLocale).format(Date(millis))
    }

    fun monthChoicesWithTransactions(
        existingMonthKeys: List<String>,
        recentMonthsCount: Int = 12,
        nowMillis: Long = System.currentTimeMillis()
    ): List<Pair<String, String>> {
        val fmtKey = SimpleDateFormat("yyyy-MM", Locale.US)
        val fmtLabel = SimpleDateFormat("MMM yyyy", indoLocale)
        val baseList = (0 until recentMonthsCount).map { offset ->
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -offset)
            }
            fmtKey.format(cal.time) to fmtLabel.format(cal.time)
        }
        val knownKeys = baseList.map { it.first }.toMutableSet()
        val extraPairs = existingMonthKeys
            .distinct()
            .filter { it.matches(Regex("^\\d{4}-\\d{2}$")) && knownKeys.add(it) }
            .sortedDescending()
            .mapNotNull { key ->
                runCatching {
                    val parsed = fmtKey.parse(key) ?: return@runCatching null
                    key to fmtLabel.format(parsed)
                }.getOrNull()
            }
        return (baseList + extraPairs).sortedByDescending { it.first }
    }
}
