package com.example.medicinereminder

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.medicinereminder.databinding.ItemReminderBinding
import java.util.Calendar

class ReminderAdapter(private val onMenu: (Medicine, View) -> Unit) : RecyclerView.Adapter<ReminderAdapter.Holder>() {
    private var medicines: List<Medicine> = emptyList()
    private var now = Calendar.getInstance()

    fun submit(items: List<Medicine>, currentTime: Calendar) {
        now = currentTime
        medicines = items.sortedWith(compareBy<Medicine> { !it.active }
            .thenBy { ScheduleRules.nextOccurrence(it, now) })
        notifyDataSetChanged()
    }

    class Holder(val binding: ItemReminderBinding) : RecyclerView.ViewHolder(binding.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemReminderBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun getItemCount(): Int = medicines.size
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val medicine = medicines[position]
        val binding = holder.binding
        val context = binding.root.context
        binding.medicineName.text = medicine.name
        binding.medicineDosage.text = medicine.dosage
        binding.moreButton.setOnClickListener { onMenu(medicine, it) }
        binding.statusLabel.setText(if (medicine.active) R.string.active_badge else R.string.paused_badge)
        binding.nextDose.text = ScheduleRules.nextLabel(medicine, now)
        val food = context.getString(if (medicine.beforeFood) R.string.before_food else R.string.after_food)
        val days = ScheduleRules.dayLabels(medicine, context.resources.getStringArray(R.array.day_names))
        binding.scheduleDetail.text = "${ScheduleRules.timeLabel(medicine)} · $food\n$days"
        binding.reminderCard.setCardBackgroundColor(ContextCompat.getColor(context,
            if (medicine.active) R.color.white else R.color.paused_background))
    }
}
