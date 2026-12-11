package com.example.medicinereminder

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ScheduleRulesTest {
    private fun monday() = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata")).apply {
        clear(); set(2026, Calendar.DECEMBER, 7, 12, 0)
    }
    private fun medicine(mask: Int = 127, active: Boolean = true, taken: Boolean = false) =
        Medicine(name = "Test", dosage = "Test dose", hour = 8, minute = 0,
            beforeFood = false, daysMask = mask, active = active, takenToday = taken)

    @Test fun mondayAndSundayMapToCorrectBits() {
        val now = monday()
        assertEquals(0, ScheduleRules.dayIndex(now))
        assertTrue(ScheduleRules.scheduledOn(medicine(mask = 1), now))
        now.add(Calendar.DAY_OF_YEAR, 6)
        assertEquals(6, ScheduleRules.dayIndex(now))
        assertTrue(ScheduleRules.scheduledOn(medicine(mask = 64), now))
        assertFalse(ScheduleRules.scheduledOn(medicine(mask = 1), now))
    }

    @Test fun progressExcludesPausedAndOtherDays() {
        val items = listOf(medicine(taken = true), medicine(),
            medicine(active = false, taken = true), medicine(mask = 2, taken = true))
        assertEquals(1 to 2, ScheduleRules.progress(items, monday()))
        assertEquals(0 to 0, ScheduleRules.progress(emptyList(), monday()))
    }

    @Test fun completionMovesNextDoseToTomorrow() {
        val next = monday().apply { timeInMillis = ScheduleRules.nextOccurrence(medicine(taken = true), this) }
        assertEquals(Calendar.TUESDAY, next.get(Calendar.DAY_OF_WEEK))
        assertEquals(8, next.get(Calendar.HOUR_OF_DAY))
    }

    @Test fun overdueDoseStaysOnToday() {
        val now = monday()
        val next = now.clone() as Calendar
        next.timeInMillis = ScheduleRules.nextOccurrence(medicine(), now)
        assertEquals(ScheduleRules.dateKey(now), ScheduleRules.dateKey(next))
        assertTrue(next.timeInMillis < now.timeInMillis)
    }

    @Test fun weeklyCompletedDoseMovesSevenDays() {
        val now = monday()
        val next = now.clone() as Calendar
        next.timeInMillis = ScheduleRules.nextOccurrence(medicine(mask = 1, taken = true), now)
        assertEquals("2026-12-14", ScheduleRules.dateKey(next))
    }

    @Test fun dateKeyChangesAtLocalMidnight() {
        val now = monday().apply { set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59) }
        assertEquals("2026-12-07", ScheduleRules.dateKey(now))
        now.add(Calendar.MINUTE, 1)
        assertEquals("2026-12-08", ScheduleRules.dateKey(now))
    }
}
