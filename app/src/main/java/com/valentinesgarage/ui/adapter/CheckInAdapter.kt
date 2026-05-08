package com.valentinesgarage.ui.adapter
 
import android.view.*
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.valentinesgarage.data.model.TruckCheckIn
import com.valentinesgarage.databinding.ItemCheckInBinding
import java.text.SimpleDateFormat
import java.util.Locale
 
class CheckInAdapter(
    private val onClick: (TruckCheckIn) -> Unit
) : ListAdapter<TruckCheckIn, CheckInAdapter.ViewHolder>(DiffCallback) {
 
    inner class ViewHolder(private val b: ItemCheckInBinding) :
        RecyclerView.ViewHolder(b.root) {
        fun bind(item: TruckCheckIn) {
            val sdf = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault())
            b.tvPlate.text = item.truckPlate
            b.tvDriver.text = "Driver: ${item.driverName}"
            b.tvKm.text = "KM: ${item.kmDriven}"
            b.tvCondition.text = "Condition: ${item.condition}"
            b.tvDate.text = sdf.format(item.checkInTime.toDate())
            b.tvStatus.text = item.status
            b.root.setOnClickListener { onClick(item) }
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
