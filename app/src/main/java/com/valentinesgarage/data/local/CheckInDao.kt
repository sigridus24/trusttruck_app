package com.valentinesgarage.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CheckInDao {
    @Query("SELECT * FROM check_ins ORDER BY checkInTimeSecs DESC")
    fun getAllCheckIns(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins WHERE truckPlate LIKE '%' || :plate || '%' ORDER BY checkInTimeSecs DESC")
    fun searchByPlate(plate: String): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_ins WHERE id = :id")
    fun getCheckInById(id: String): Flow<CheckInEntity?>

    @Query("SELECT * FROM check_ins ORDER BY checkInTimeSecs DESC")
    suspend fun getAllCheckInsOnce(): List<CheckInEntity>

    @Query("SELECT * FROM check_ins WHERE truckPlate LIKE '%' || :plate || '%' ORDER BY checkInTimeSecs DESC")
    suspend fun searchByPlateOnce(plate: String): List<CheckInEntity>

    @Query("SELECT * FROM check_ins WHERE id = :id LIMIT 1")
    suspend fun getCheckInByIdOnce(id: String): CheckInEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(checkIn: CheckInEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(checkIns: List<CheckInEntity>)

    @Query("DELETE FROM check_ins")
    suspend fun deleteAll()

    @Query("DELETE FROM check_ins WHERE id NOT IN (:ids)")
    suspend fun deleteExcept(ids: List<String>)

    @Transaction
    suspend fun syncCheckIns(checkIns: List<CheckInEntity>) {
        if (checkIns.isEmpty()) {
            deleteAll()
        } else {
            insertAll(checkIns)
            deleteExcept(checkIns.map { it.id })
        }
    }
}

