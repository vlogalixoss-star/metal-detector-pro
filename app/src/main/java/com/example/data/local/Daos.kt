package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM detection_history ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<DetectionHistoryEntity>>

    @Query("SELECT * FROM detection_history WHERE ownerUsername IS :ownerUsername ORDER BY timestamp DESC")
    fun observeByOwner(ownerUsername: String?): Flow<List<DetectionHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: DetectionHistoryEntity): Long

    @Query("DELETE FROM detection_history WHERE id = :id AND ownerUsername IS :ownerUsername")
    suspend fun deleteByIdAndOwner(id: Long, ownerUsername: String?)

    @Query("DELETE FROM detection_history WHERE ownerUsername IS :ownerUsername")
    suspend fun clearByOwner(ownerUsername: String?)

    @Query("DELETE FROM detection_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM detection_history")
    suspend fun clearAll()
}

@Dao
interface CalibrationDao {
    @Query("SELECT * FROM calibration_profiles")
    fun observeAll(): Flow<List<CalibrationEntity>>

    @Query("SELECT * FROM calibration_profiles WHERE sourceType = :sourceType LIMIT 1")
    suspend fun getBySource(sourceType: String): CalibrationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CalibrationEntity)
}

@Dao
interface DeviceProfileDao {
    @Query("SELECT * FROM device_profiles ORDER BY isCustom ASC, manufacturer ASC")
    fun observeAll(): Flow<List<DeviceProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<DeviceProfileEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DeviceProfileEntity)

    @Query("DELETE FROM device_profiles WHERE id = :id AND isCustom = 1")
    suspend fun deleteCustomById(id: String)
}

@Dao
interface MeteoriteNoteDao {
    @Query("SELECT * FROM meteorite_notes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MeteoriteNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: MeteoriteNoteEntity): Long

    @Query("DELETE FROM meteorite_notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface LocalUserDao {
    @Query("SELECT * FROM local_users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findByUsername(username: String): LocalUserEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: LocalUserEntity): Long
}
