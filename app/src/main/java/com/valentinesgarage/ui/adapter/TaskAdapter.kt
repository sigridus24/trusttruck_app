package com.valentinesgarage.ui.adapter
 
import android.view.*
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.model.User
import com.valentinesgarage.databinding.ItemTaskBinding
 
class TaskAdapter(
    var currentUser: User?,
    private val onTaskToggled: (ServiceTask) -> Unit,
    private val onNoteSaved: (ServiceTask) -> Unit
) : ListAdapter<ServiceTask, TaskAdapter.ViewHolder>(DiffCallback) {
 
    inner class ViewHolder(private val b: ItemTaskBinding) :
        RecyclerView.ViewHolder(b.root) {
        fun bind(task: ServiceTask) {
            b.tvTaskName.text = task.taskName
            
            // Clear listener before setting checked state to avoid unwanted callbacks during rebinding
            b.cbCompleted.setOnCheckedChangeListener(null)
            b.cbCompleted.isChecked = task.isCompleted
            
            b.etNote.setText(task.notes)
            b.tvCompletedBy.text = if (task.isCompleted)
                "Done by: ${task.completedByName}" else ""
 
            b.cbCompleted.setOnCheckedChangeListener { _, checked ->
                val updated = task.copy(
                    isCompleted = checked,
                    completedBy = currentUser?.uid ?: "",
                    completedByName = currentUser?.name ?: "Unknown",
                    notes = b.etNote.text.toString()
                )
                onTaskToggled(updated)
            }
 
            b.btnSaveNote.setOnClickListener {
                val updated = task.copy(notes = b.etNote.text.toString())
                onNoteSaved(updated)
            }
        }
    }
 
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemTaskBinding.inflate(
            LayoutInflater.from(parent.context), parent, false))
 
    override fun onBindViewHolder(h: ViewHolder, pos: Int) = h.bind(getItem(pos))
 
    companion object DiffCallback : DiffUtil.ItemCallback<ServiceTask>() {
        override fun areItemsTheSame(a: ServiceTask, b: ServiceTask) = a.id == b.id
        override fun areContentsTheSame(a: ServiceTask, b: ServiceTask) = a == b
    }
}
