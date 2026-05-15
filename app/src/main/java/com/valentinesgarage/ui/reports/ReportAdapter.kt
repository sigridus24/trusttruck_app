package com.valentinesgarage.ui.reports

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.databinding.ItemCheckInBinding
import java.text.SimpleDateFormat
import java.util.Locale

class ReportAdapter : ListAdapter<TruckCheckIn, ReportAdapter.ViewHolder>(DiffCallback) {

    inner class ViewHolder(private val b: ItemCheckInBinding) :
        RecyclerView.ViewHolder(b.root) {
        fun bind(item: TruckCheckIn) {
            val sdf = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
            b.tvPlate.text = item.truckPlate
            b.tvDriver.text = "Driver: ${item.driverName}"
            b.tvKm.text = "Check-In KM: ${item.kmDriven}"
            b.tvCondition.text = "Condition: ${item.condition}"
            b.tvDate.text = "Check-In: ${sdf.format(item.checkInTime.toDate())}"
            b.tvStatus.text = "Status: ${item.status}"
            
            // Re-using ItemCheckInBinding might require some adjustments if it doesn't have enough fields
            // For reports, we might want to show check-out info if available
            item.checkOutTime?.let {
                val checkOutStr = "\nChecked Out: ${sdf.format(it.toDate())}\nKM Out: ${item.checkOutKm}"
                b.tvCondition.text = "${b.tvCondition.text}$checkOutStr"
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemCheckInBinding.inflate(
            LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) =
        holder.bind(getItem(position))

    companion object DiffCallback : DiffUtil.ItemCallback<TruckCheckIn>() {
        override fun areItemsTheSame(a: TruckCheckIn, b: TruckCheckIn) = a.id == b.id
        override fun areContentsTheSame(a: TruckCheckIn, b: TruckCheckIn) = a == b
    }
}
