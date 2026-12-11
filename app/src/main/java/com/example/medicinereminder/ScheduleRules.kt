package com.example.medicinereminder

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ScheduleRules {
    // Bits 0..6 represent Monday..Sunday. Calendar uses Sunday=1.
    fun dayIndex(calendar: Calendar): Int = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7

    fun scheduledOn(medicine: Medicine, calendar: Calendar): Boolean =
        medicine.daysMask and (1 shl dayIndex(calendar)) != 0

    fun dateKey(calendar: Calendar = Calendar.getInstance()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = calendar.timeZone }
            .format(calendar.time)

    fun progress(medicines: List<Medicine>, now: Calendar): Pair<Int, Int> {
        val scheduled = medicines.filter { it.active && scheduledOn(it, now) }
        return scheduled.count { it.takenToday } to scheduled.size
    }

    // A pending dose earlier today stays visible as due today, even if overdue.
    fun nextOccurrence(medicine: Medicine, now: Calendar): Long {
        for (offset in 0..7) {
            val candidate = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, medicine.hour)
                set(Calendar.MINUTE, medicine.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (scheduledOn(medicine, candidate) && !(offset == 0 && medicine.takenToday)) {
                return candidate.timeInMillis
            }
        }
        return Long.MAX_VALUE
    }

    fun timeLabel(medicine: Medicine): String {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, medicine.hour)
            set(Calendar.MINUTE, medicine.minute)
        }
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(calendar.time)
    }

    fun dayLabels(medicine: Medicine, names: Array<String>): String =
        if (medicine.daysMask == 127) "Every day"
        else names.filterIndexed { index, _ -> medicine.daysMask and (1 shl index) != 0 }
            .joinToString(" · ")

    fun nextLabel(medicine: Medicine, now: Calendar): String {
        if (!medicine.active) return "Paused · resume to include in daily progress"
        val timestamp = nextOccurrence(medicine, now)
        val next = (now.clone() as Calendar).apply { timeInMillis = timestamp }
        if (dateKey(next) == dateKey(now)) return "Today · ${timeLabel(medicine)}"
        return SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).apply {
            timeZone = now.timeZone
        }.format(Date(timestamp))
    }
}
