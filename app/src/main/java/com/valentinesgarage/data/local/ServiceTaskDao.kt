package com.valentinesgarage.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceTaskDao {
    @Query("SELECT * FROM service_tasks WHERE checkInId = :checkInId")
    fun getTasksForCheckIn(checkInId: String): Flow<List<ServiceTaskEntity>>

    @Query("SELECT * FROM service_tasks")
    suspend fun getAllTasksOnce(): List<ServiceTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ServiceTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<ServiceTaskEntity>)

    @Query("DELETE FROM service_tasks")
    suspend fun deleteAll()

    @Query("DELETE FROM service_tasks WHERE id NOT IN (:ids)")
    suspend fun deleteExcept(ids: List<String>)

    @Transaction
    suspend fun syncTasks(tasks: List<ServiceTaskEntity>) {
        if (tasks.isEmpty()) {
            deleteAll()
        } else {
            insertAll(tasks)
            deleteExcept(tasks.map { it.id })
        }
    }
}

