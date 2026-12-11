package com.example.medicinereminder

import android.content.ActivityNotFoundException
import android.content.Intent
import android.database.sqlite.SQLiteException
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.medicinereminder.databinding.ActivityMainBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : BaseActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var database: MedicineDatabase
    private lateinit var medicineAdapter: MedicineAdapter
    private val reminderAdapter = ReminderAdapter(::showMedicineMenu)
    private val handler = Handler(Looper.getMainLooper())
    private val doctorPreferences by lazy { getSharedPreferences("doctor_details", MODE_PRIVATE) }
    private var displayedDate = ""
    private var selectedTab = R.id.nav_home

    // Recheck date while visible, and on every resume after backgrounding the app.
    private val refreshClock = object : Runnable {
        override fun run() {
            if (displayedDate != ScheduleRules.dateKey()) {
                refreshMedicines()
                Snackbar.make(binding.root, R.string.date_changed, Snackbar.LENGTH_SHORT).show()
            }
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding.root)
        database = MedicineDatabase(this)
        medicineAdapter = MedicineAdapter(::markTaken, ::showMedicineMenu)
        binding.homePage.medicineList.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = medicineAdapter
        }
        binding.remindersPage.reminderList.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = reminderAdapter
        }
        binding.homePage.addMedicine.setOnClickListener { openEditor() }
        binding.homePage.emptyAdd.setOnClickListener { openEditor() }
        binding.doctorPage.doctorName.setText(doctorPreferences.getString("name", ""))
        binding.doctorPage.doctorPhone.setText(doctorPreferences.getString("phone", ""))
        binding.doctorPage.saveDoctor.setOnClickListener { saveDoctor() }
        binding.doctorPage.callDoctor.setOnClickListener { callDoctor() }
        binding.bottomNav.setOnItemSelectedListener {
            showTab(it.itemId)
            true
        }
        selectedTab = savedInstanceState?.getInt("selected_tab", R.id.nav_home) ?: R.id.nav_home
        binding.bottomNav.selectedItemId = selectedTab
        showTab(selectedTab)
    }

    private fun showTab(tab: Int) {
        selectedTab = tab
        binding.homePage.root.isVisible = tab == R.id.nav_home
        binding.doctorPage.root.isVisible = tab == R.id.nav_doctor
        binding.remindersPage.root.isVisible = tab == R.id.nav_reminders
        binding.toolbar.setTitle(when (tab) {
            R.id.nav_doctor -> R.string.doctor_title
            R.id.nav_reminders -> R.string.reminders
            else -> R.string.short_title
        })
        if (tab == R.id.nav_reminders) refreshMedicines()
    }

    override fun onResume() {
        super.onResume()
        refreshMedicines()
        handler.removeCallbacks(refreshClock)
        handler.postDelayed(refreshClock, 1000)
    }

    override fun onPause() {
        handler.removeCallbacks(refreshClock)
        super.onPause()
    }

    private fun refreshMedicines() {
        val now = Calendar.getInstance()
        displayedDate = ScheduleRules.dateKey(now)
        val medicines = database.all(displayedDate)
        val today = medicines.filter { ScheduleRules.scheduledOn(it, now) }
        medicineAdapter.submit(today)
        binding.homePage.emptyState.isVisible = today.isEmpty()
        binding.homePage.medicineList.isVisible = today.isNotEmpty()
        binding.homePage.dateLabel.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now.time)
        updateProgress(medicines, now)
        reminderAdapter.submit(medicines, now)
        binding.remindersPage.emptyState.isVisible = medicines.isEmpty()
    }

    private fun updateProgress(medicines: List<Medicine>, now: Calendar) {
        val (taken, total) = ScheduleRules.progress(medicines, now)
        val percentage = if (total == 0) 0 else (taken * 100.0 / total).toInt()
        binding.homePage.progressPercent.text = getString(R.string.percentage, percentage)
        binding.homePage.progressCount.text = getString(R.string.progress_count, taken, total)
        binding.homePage.doseProgress.setProgress(percentage, true)
        binding.homePage.doseProgress.contentDescription =
            getString(R.string.progress_accessibility, taken, total, percentage)
    }

    private fun markTaken(medicine: Medicine, checked: Boolean): Boolean {
        val now = Calendar.getInstance()
        val date = ScheduleRules.dateKey(now)
        // Avoid assigning a stale card's tap to another date if midnight just passed.
        if (date != displayedDate || !medicine.active || !ScheduleRules.scheduledOn(medicine, now)) {
            handler.post { refreshMedicines() }
            return false
        }
        return try {
            database.setTaken(medicine.id, date, checked)
            val medicines = database.all(date)
            updateProgress(medicines, now)
            reminderAdapter.submit(medicines, now)
            true
        } catch (_: SQLiteException) {
            Snackbar.make(binding.root, R.string.save_error, Snackbar.LENGTH_LONG).show()
            handler.post { refreshMedicines() }
            false
        }
    }

    private fun openEditor(id: Long = 0) {
        startActivity(Intent(this, MedicineEditorActivity::class.java)
            .putExtra(MedicineEditorActivity.EXTRA_MEDICINE_ID, id))
    }

    private fun showMedicineMenu(medicine: Medicine, anchor: View) {
        PopupMenu(this, anchor).apply {
            menuInflater.inflate(R.menu.medicine_actions, menu)
            menu.findItem(R.id.action_pause).isVisible = medicine.active
            menu.findItem(R.id.action_resume).isVisible = !medicine.active
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_edit -> openEditor(medicine.id)
                    R.id.action_delete -> confirmDelete(medicine)
                    R.id.action_pause, R.id.action_resume -> {
                        database.setActive(medicine.id, !medicine.active)
                        refreshMedicines()
                    }
                    else -> return@setOnMenuItemClickListener false
                }
                true
            }
        }.show()
    }

    private fun confirmDelete(medicine: Medicine) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_title)
            .setMessage(getString(R.string.delete_message, medicine.name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ ->
                database.delete(medicine.id)
                refreshMedicines()
                Snackbar.make(binding.root, R.string.medicine_deleted, Snackbar.LENGTH_SHORT).show()
            }.show()
    }

    private fun saveDoctor() {
        val name = binding.doctorPage.doctorName.text.toString().trim()
        val phone = binding.doctorPage.doctorPhone.text.toString().trim()
        val digitCount = phone.count { it.isDigit() }
        val validPhone = digitCount in 7..15 && phone.matches(Regex("[+0-9() .-]+")) &&
            phone.count { it == '+' } <= 1 && (!phone.contains('+') || phone.startsWith('+'))
        binding.doctorPage.doctorNameLayout.error = if (name.isEmpty()) getString(R.string.doctor_name_required) else null
        binding.doctorPage.doctorPhoneLayout.error = if (!validPhone) getString(R.string.phone_required) else null
        if (name.isEmpty() || !validPhone) return
        doctorPreferences.edit().putString("name", name).putString("phone", phone).apply()
        Snackbar.make(binding.root, R.string.doctor_saved, Snackbar.LENGTH_SHORT).show()
    }

    private fun callDoctor() {
        val phone = doctorPreferences.getString("phone", "").orEmpty()
        if (phone.isEmpty()) {
            Snackbar.make(binding.root, R.string.save_doctor_first, Snackbar.LENGTH_SHORT).show()
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_dialer, Toast.LENGTH_LONG).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selected_tab", selectedTab)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        database.close()
        super.onDestroy()
    }
}
