package com.valentinesgarage.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckInDao {

    /** Observable list of all check-ins, newest first. Backs the dashboard. */
    @Query("SELECT * FROM check_ins ORDER BY checkInTimeSecs DESC")
    fun getAllCheckIns(): Flow<List<CheckInEntity>>

    /** Filtered by plate substring, newest first. */
    @Query("SELECT * FROM check_ins WHERE truckPlate LIKE '%' || :plate || '%' ORDER BY checkInTimeSecs DESC")
    fun searchByPlate(plate: String): Flow<List<CheckInEntity>>

    /** Single check-in by ID (observable — auto-updates on remote sync). */
    @Query("SELECT * FROM check_ins WHERE id = :id")
    fun getCheckInById(id: String): Flow<CheckInEntity?>

    @Query("SELECT * FROM check_ins WHERE id = :id")
    suspend fun getCheckInByIdOnce(id: String): CheckInEntity?

    /** All check-ins for a specific plate, ascending (for KM history chart). */
    @Query("SELECT * FROM check_ins WHERE truckPlate = :plate ORDER BY checkInTimeSecs ASC")
    fun getCheckInsByPlate(plate: String): Flow<List<CheckInEntity>>

    /** Insert or replace a batch of check-ins (used when syncing from Firestore). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(checkIns: List<CheckInEntity>)

    /** Insert or replace a single check-in. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(checkIn: CheckInEntity)

    /** Delete all check-ins (used for full resync). */
    @Query("DELETE FROM check_ins")
    suspend fun deleteAll()
}
