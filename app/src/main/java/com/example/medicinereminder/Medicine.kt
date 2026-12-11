package com.example.medicinereminder

// One medicine has one dose time. Add another entry for an additional daily time.
data class Medicine(
    val id: Long = 0,
    val name: String,
    val dosage: String,
    val hour: Int,
    val minute: Int,
    val beforeFood: Boolean,
    val daysMask: Int,
    val active: Boolean = true,
    val takenToday: Boolean = false
)
