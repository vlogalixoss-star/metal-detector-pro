package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "detection_history")
data class DetectionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val sourceType: String,
    val deviceName: String,
    val peakValue: Float,
    val avgValue: Float,
    val durationMs: Long,
    val alertType: String,
    val notes: String = "",
    val ownerUsername: String? = null
)

@Entity(tableName = "calibration_profiles")
data class CalibrationEntity(
    @PrimaryKey val sourceType: String,
    val baseline: Float,
    val noiseFloor: Float,
    val sensitivity: Float,
    val interferenceDetected: Boolean,
    val signalQuality: Float,
    val calibratedAt: Long,
    val isCalibrated: Boolean
)

@Entity(tableName = "device_profiles")
data class DeviceProfileEntity(
    @PrimaryKey val id: String,
    val manufacturer: String,
    val modelName: String,
    val connectionMethod: String,
    val verificationStatus: String,
    val protocolNotes: String,
    val supportsFrequency: Boolean,
    val supportsTargetId: Boolean,
    val supportsConductivity: Boolean,
    val supportsPhase: Boolean,
    val supportsFerrousFlag: Boolean,
    val isCustom: Boolean
)

@Entity(tableName = "meteorite_notes")
data class MeteoriteNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val meteoriteType: String,
    val title: String,
    val observationNote: String,
    val photoUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "local_users",
    indices = [Index(value = ["username"], unique = true)]
)
data class LocalUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long = System.currentTimeMillis()
)
