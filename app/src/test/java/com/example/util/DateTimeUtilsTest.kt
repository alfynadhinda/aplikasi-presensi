package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DateTimeUtilsTest {

    @Test
    fun combineLocalDateAndTime_preservesArbitraryHourAndMinute() {
        val jakarta = ZoneId.of("Asia/Jakarta")
        val date = LocalDateSelection(year = 2026, month0Based = 11, dayOfMonth = 15) // 15 Des 2026

        val millis = ScheduleDateTimeHelper.combineLocalDateAndTime(
            date = date,
            hour = 14,
            minute = 37,
            zoneId = jakarta
        )

        val expected = LocalDate.of(2026, 12, 15)
            .atTime(14, 37)
            .atZone(jakarta)
            .toInstant()
            .toEpochMilli()

        assertEquals(expected, millis)
        assertEquals("14:37", ScheduleDateTimeHelper.formatClockTime(14, 37))
    }

    @Test
    fun utcPickerRoundTrip_doesNotShiftDayAcrossTimezones() {
        val original = LocalDateSelection(year = 2026, month0Based = 11, dayOfMonth = 10)
        val utcMillis = ScheduleDateTimeHelper.localDateToUtcPickerMillis(original)
        val roundTripped = ScheduleDateTimeHelper.utcPickerMillisToLocalDate(utcMillis)

        assertEquals(original, roundTripped)
    }

    @Test
    fun financeTransactionDate_allowsPastAndToday_rejectsFuture() {
        val jakarta = ZoneId.of("Asia/Jakarta")
        val nowMillis = LocalDate.of(2026, 12, 9)
            .atTime(18, 25, 10)
            .atZone(jakarta)
            .toInstant()
            .toEpochMilli()

        val threeDaysBefore = ScheduleDateTimeHelper.addDaysToToday(
            daysOffset = -3,
            nowMillis = nowMillis,
            zoneId = jakarta
        )
        val mergedPast = ScheduleDateTimeHelper.mergeTransactionDateKeepingTime(
            selectedDate = threeDaysBefore,
            baseTimeMillis = nowMillis,
            nowMillis = nowMillis,
            zoneId = jakarta
        )

        assertTrue(ScheduleDateTimeHelper.isOnOrBeforeToday(mergedPast, nowMillis, jakarta))
        assertEquals(
            LocalDateSelection(2026, 11, 6),
            ScheduleDateTimeHelper.localDateFromMillis(mergedPast, jakarta)
        )

        val tomorrowMillis = LocalDate.of(2026, 12, 10)
            .atTime(0, 5)
            .atZone(jakarta)
            .toInstant()
            .toEpochMilli()

        assertFalse(ScheduleDateTimeHelper.isOnOrBeforeToday(tomorrowMillis, nowMillis, jakarta))
    }

    @Test
    fun monthChoicesWithTransactions_includesOlderBackdatedMonthKeys() {
        val jakarta = ZoneId.of("Asia/Jakarta")
        val nowMillis = LocalDate.of(2026, 12, 9)
            .atTime(10, 0)
            .atZone(jakarta)
            .toInstant()
            .toEpochMilli()

        val choices = ScheduleDateTimeHelper.monthChoicesWithTransactions(
            existingMonthKeys = listOf("2025-05", "2026-12", "invalid-key"),
            recentMonthsCount = 6,
            nowMillis = nowMillis
        )

        val keys = choices.map { it.first }
        assertTrue(keys.contains("2025-05"))
        assertTrue(keys.contains("2026-12"))
        assertFalse(keys.contains("invalid-key"))
        assertEquals(7, keys.size)
        assertEquals("2026-12", keys.first())
        assertEquals("2025-05", keys.last())
    }
}
