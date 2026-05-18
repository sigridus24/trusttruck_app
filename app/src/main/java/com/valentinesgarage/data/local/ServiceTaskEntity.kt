package com.valentinesgarage.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.valentinesgarage.data.model.ServiceTask
import com.google.firebase.Timestamp

@Entity(tableName = "service_tasks")
data class ServiceTaskEntity(
    @PrimaryKey val id: String,
    val checkInId: String = "",
    val taskName: String = "",
    val isCompleted: Boolean = false,
    val notes: String = "",
    val completedBy: String = "",
    val completedByName: String = "",
    // Timestamp as epoch seconds, null if not yet completed
    val completedAtSecs: Long? = null
) {
    fun toModel(): ServiceTask = ServiceTask(
        id = id,
        checkInId = checkInId,
        taskName = taskName,
        isCompleted = isCompleted,
        notes = notes,
        completedBy = completedBy,
        completedByName = completedByName,
        completedAt = completedAtSecs?.let { Timestamp(it, 0) }
    )

    companion object {
        fun fromModel(m: ServiceTask): ServiceTaskEntity = ServiceTaskEntity(
            id = m.id,
            checkInId = m.checkInId,
            taskName = m.taskName,
            isCompleted = m.isCompleted,
            notes = m.notes,
            completedBy = m.completedBy,
            completedByName = m.completedByName,
            completedAtSecs = m.completedAt?.seconds
        )
    }
}
