package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DetectionHistoryEntity::class,
        CalibrationEntity::class,
        DeviceProfileEntity::class,
        MeteoriteNoteEntity::class,
        LocalUserEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun calibrationDao(): CalibrationDao
    abstract fun deviceProfileDao(): DeviceProfileDao
    abstract fun meteoriteNoteDao(): MeteoriteNoteDao
    abstract fun localUserDao(): LocalUserDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "metal_detector_pro.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
