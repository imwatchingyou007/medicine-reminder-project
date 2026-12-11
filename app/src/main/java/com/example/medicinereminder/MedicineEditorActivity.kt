package com.example.medicinereminder

import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.text.format.DateFormat
import android.view.View
import android.widget.Toast
import com.example.medicinereminder.databinding.ActivityMedicineEditorBinding

class MedicineEditorActivity : BaseActivity() {
    private lateinit var binding: ActivityMedicineEditorBinding
    private lateinit var database: MedicineDatabase
    private var medicineId = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMedicineEditorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding.root)
        database = MedicineDatabase(this)
        medicineId = intent.getLongExtra(EXTRA_MEDICINE_ID, 0)
        binding.toolbar.setTitle(if (medicineId == 0L) R.string.add_medicine else R.string.edit_medicine)
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.cancelButton.setOnClickListener { finish() }
        binding.timePicker.setIs24HourView(DateFormat.is24HourFormat(this))

        if (savedInstanceState == null) {
            if (medicineId != 0L) {
                val medicine = database.find(medicineId)
                if (medicine == null) {
                    Toast.makeText(this, R.string.missing_medicine, Toast.LENGTH_SHORT).show()
                    finish()
                    return
                }
                binding.medicineName.setText(medicine.name)
                binding.dosage.setText(medicine.dosage)
                binding.timePicker.hour = medicine.hour
                binding.timePicker.minute = medicine.minute
                binding.foodGroup.check(if (medicine.beforeFood) R.id.beforeFood else R.id.afterFood)
                dayBoxes().forEachIndexed { index, checkBox ->
                    checkBox.isChecked = medicine.daysMask and (1 shl index) != 0
                }
                binding.activeToggle.isChecked = medicine.active
            } else {
                dayBoxes().forEach { it.isChecked = true }
                binding.timePicker.hour = 8
                binding.timePicker.minute = 0
            }
        }
        binding.saveButton.setOnClickListener { saveMedicine() }
    }

    private fun dayBoxes() = listOf(binding.dayMon, binding.dayTue, binding.dayWed,
        binding.dayThu, binding.dayFri, binding.daySat, binding.daySun)

    private fun saveMedicine() {
        val name = binding.medicineName.text.toString().trim()
        val dosage = binding.dosage.text.toString().trim()
        var mask = 0
        dayBoxes().forEachIndexed { index, checkBox -> if (checkBox.isChecked) mask = mask or (1 shl index) }
        binding.medicineNameLayout.error = if (name.isEmpty()) getString(R.string.name_required) else null
        binding.dosageLayout.error = if (dosage.isEmpty()) getString(R.string.dosage_required) else null
        binding.daysError.visibility = if (mask == 0) View.VISIBLE else View.GONE
        when {
            name.isEmpty() -> { binding.medicineName.requestFocus(); return }
            dosage.isEmpty() -> { binding.dosage.requestFocus(); return }
            mask == 0 -> { binding.daysError.announceForAccessibility(getString(R.string.days_required)); return }
        }
        // Commit any time typed into the spinner's text field before reading it.
        binding.timePicker.clearFocus()
        try {
            database.save(Medicine(id = medicineId, name = name, dosage = dosage,
                hour = binding.timePicker.hour, minute = binding.timePicker.minute,
                beforeFood = binding.beforeFood.isChecked, daysMask = mask,
                active = binding.activeToggle.isChecked))
            Toast.makeText(this, R.string.dose_saved, Toast.LENGTH_SHORT).show()
            finish()
        } catch (_: SQLiteException) {
            Toast.makeText(this, R.string.save_error, Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        database.close()
        super.onDestroy()
    }

    companion object { const val EXTRA_MEDICINE_ID = "medicine_id" }
}
