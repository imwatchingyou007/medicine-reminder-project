package com.example.medicinereminder

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.medicinereminder.databinding.ItemMedicineBinding

class MedicineAdapter(
    private val onTaken: (Medicine, Boolean) -> Boolean,
    private val onMenu: (Medicine, View) -> Unit
) : RecyclerView.Adapter<MedicineAdapter.Holder>() {
    private var medicines: List<Medicine> = emptyList()

    fun submit(items: List<Medicine>) {
        medicines = items
        notifyDataSetChanged()
    }

    class Holder(val binding: ItemMedicineBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemMedicineBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = medicines.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val medicine = medicines[position]
        val binding = holder.binding
        val context = binding.root.context
        fun style(taken: Boolean) {
            val color = when {
                !medicine.active -> R.color.paused_background
                taken -> R.color.green_light
                else -> R.color.white
            }
            binding.medicineCard.setCardBackgroundColor(ContextCompat.getColor(context, color))
            binding.takenCheck.setText(when {
                !medicine.active -> R.string.paused_dose
                taken -> R.string.taken
                else -> R.string.mark_taken
            })
        }
        binding.root.clearAnimation()
        binding.medicineName.text = medicine.name
        binding.medicineDosage.text = medicine.dosage
        binding.medicineTime.text = ScheduleRules.timeLabel(medicine)
        binding.foodLabel.setText(if (medicine.beforeFood) R.string.before_food else R.string.after_food)
        binding.daysLabel.text = ScheduleRules.dayLabels(medicine, context.resources.getStringArray(R.array.day_names))
        // RecyclerView reuses views: remove the old listener BEFORE setting checked state.
        binding.takenCheck.setOnCheckedChangeListener(null)
        binding.takenCheck.isChecked = medicine.takenToday
        binding.takenCheck.isEnabled = medicine.active
        style(medicine.takenToday)
        binding.takenCheck.setOnCheckedChangeListener { _, checked ->
            if (onTaken(medicine, checked)) {
                medicines = medicines.map { if (it.id == medicine.id) it.copy(takenToday = checked) else it }
                style(checked)
                if (checked) binding.medicineCard.startAnimation(
                    AnimationUtils.loadAnimation(context, R.anim.dose_complete))
            }
        }
        binding.moreButton.setOnClickListener { onMenu(medicine, it) }
    }
}
