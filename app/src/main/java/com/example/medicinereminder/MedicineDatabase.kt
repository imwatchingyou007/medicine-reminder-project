package com.example.medicinereminder

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class MedicineDatabase(context: Context) : SQLiteOpenHelper(context, "medicines.db", null, 1) {
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE medicines (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                dosage TEXT NOT NULL,
                hour INTEGER NOT NULL CHECK(hour BETWEEN 0 AND 23),
                minute INTEGER NOT NULL CHECK(minute BETWEEN 0 AND 59),
                before_food INTEGER NOT NULL,
                days_mask INTEGER NOT NULL CHECK(days_mask BETWEEN 1 AND 127),
                active INTEGER NOT NULL DEFAULT 1
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE dose_completions (
                medicine_id INTEGER NOT NULL,
                dose_date TEXT NOT NULL,
                PRIMARY KEY(medicine_id, dose_date),
                FOREIGN KEY(medicine_id) REFERENCES medicines(id) ON DELETE CASCADE
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Database version 1. Add non-destructive migrations here if the schema changes.
    }

    fun all(date: String = ScheduleRules.dateKey()): List<Medicine> {
        val medicines = mutableListOf<Medicine>()
        readableDatabase.rawQuery("""
            SELECT m.*, CASE WHEN c.medicine_id IS NULL THEN 0 ELSE 1 END AS taken
            FROM medicines m LEFT JOIN dose_completions c
            ON m.id = c.medicine_id AND c.dose_date = ?
            ORDER BY m.hour, m.minute, m.id
        """.trimIndent(), arrayOf(date)).use { cursor ->
            while (cursor.moveToNext()) {
                fun int(column: String) = cursor.getInt(cursor.getColumnIndexOrThrow(column))
                fun string(column: String) = cursor.getString(cursor.getColumnIndexOrThrow(column))
                medicines += Medicine(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    name = string("name"), dosage = string("dosage"),
                    hour = int("hour"), minute = int("minute"),
                    beforeFood = int("before_food") == 1, daysMask = int("days_mask"),
                    active = int("active") == 1, takenToday = int("taken") == 1
                )
            }
        }
        return medicines
    }

    fun find(id: Long): Medicine? = all().firstOrNull { it.id == id }

    fun save(medicine: Medicine): Long {
        val values = ContentValues().apply {
            put("name", medicine.name); put("dosage", medicine.dosage)
            put("hour", medicine.hour); put("minute", medicine.minute)
            put("before_food", if (medicine.beforeFood) 1 else 0)
            put("days_mask", medicine.daysMask); put("active", if (medicine.active) 1 else 0)
        }
        if (medicine.id == 0L) return writableDatabase.insertOrThrow("medicines", null, values)
        check(writableDatabase.update("medicines", values, "id = ?", arrayOf(medicine.id.toString())) == 1)
        return medicine.id
    }

    fun setTaken(id: Long, date: String, taken: Boolean) {
        if (taken) {
            writableDatabase.insertWithOnConflict("dose_completions", null,
                ContentValues().apply { put("medicine_id", id); put("dose_date", date) },
                SQLiteDatabase.CONFLICT_IGNORE)
        } else {
            writableDatabase.delete("dose_completions", "medicine_id = ? AND dose_date = ?",
                arrayOf(id.toString(), date))
        }
    }

    fun setActive(id: Long, active: Boolean) {
        writableDatabase.update("medicines", ContentValues().apply { put("active", if (active) 1 else 0) },
            "id = ?", arrayOf(id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("medicines", "id = ?", arrayOf(id.toString()))
    }
}
