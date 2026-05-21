package com.valentinesgarage.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.firebase.Timestamp
import com.valentinesgarage.data.model.ServiceTask

@Entity(tableName = "service_tasks")
data class ServiceTaskEntity(
    @PrimaryKey val id: String,
    val checkInId: String,
    val taskName: String,
    val isCompleted: Boolean,
    val notes: String,
    val completedBy: String,
    val completedByName: String,
    val completedAtSecs: Long?
) {
    fun toModel() = ServiceTask(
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
        fun fromModel(model: ServiceTask) = ServiceTaskEntity(
            id = model.id,
            checkInId = model.checkInId,
            taskName = model.taskName,
            isCompleted = model.isCompleted,
            notes = model.notes,
            completedBy = model.completedBy,
            completedByName = model.completedByName,
            completedAtSecs = model.completedAt?.seconds
        )
    }
}
