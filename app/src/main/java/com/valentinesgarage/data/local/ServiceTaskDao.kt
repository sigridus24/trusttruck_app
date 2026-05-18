package com.valentinesgarage.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ServiceTaskDao {

    /** Observable list of all tasks for a given check-in. */
    @Query("SELECT * FROM service_tasks WHERE checkInId = :checkInId ORDER BY taskName ASC")
    fun getTasksForCheckIn(checkInId: String): Flow<List<ServiceTaskEntity>>

    /** Insert or replace a batch of tasks. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<ServiceTaskEntity>)

    /** Insert or replace a single task. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ServiceTaskEntity)

    /** Delete all tasks for a check-in (for resync). */
    @Query("DELETE FROM service_tasks WHERE checkInId = :checkInId")
    suspend fun deleteForCheckIn(checkInId: String)

    /** Get all tasks once (for reports). */
    @Query("SELECT * FROM service_tasks")
    suspend fun getAllTasksOnce(): List<ServiceTaskEntity>
}
