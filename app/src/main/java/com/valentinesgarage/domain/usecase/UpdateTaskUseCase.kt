package com.valentinesgarage.domain.usecase

import com.valentinesgarage.data.model.ServiceTask
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.util.Resource

/**
 * Use case for updating a service task's completion state or notes.
 */
class UpdateTaskUseCase(private val repository: TruckRepository) {

    /**
     * Validates and persists a task update.
     */
    suspend operator fun invoke(task: ServiceTask): Resource<Unit> {
        if (task.isCompleted && task.completedBy.isBlank()) {
            return Resource.Error("Cannot mark a task complete without an assigned mechanic")
        }
        return repository.updateTask(task)
    }
}
