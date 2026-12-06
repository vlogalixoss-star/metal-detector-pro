package com.example.data.repository

import com.example.core.detection.CalibrationState
import com.example.core.detection.DeviceProfile
import com.example.core.detection.DeviceProfileDefaults
import com.example.core.detection.SignalSourceType
import com.example.data.local.AppDatabase
import com.example.data.local.CalibrationEntity
import com.example.data.local.DetectionHistoryEntity
import com.example.data.local.DeviceProfileEntity
import com.example.data.local.LocalUserEntity
import com.example.data.local.MeteoriteNoteEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

sealed class AuthResult {
    data class Success(val username: String) : AuthResult()
    data class Error(val messageKey: String) : AuthResult()
}

class MetalDetectorRepository(
    private val db: AppDatabase,
    val preferences: AppPreferencesRepository
) {
    private val historyDao = db.historyDao()
    private val calibrationDao = db.calibrationDao()
    private val profileDao = db.deviceProfileDao()
    private val noteDao = db.meteoriteNoteDao()
    private val userDao = db.localUserDao()

    // Keep locally stored history isolated between optional local accounts.
    val historyFlow: Flow<List<DetectionHistoryEntity>> = combine(
        historyDao.observeAll(),
        preferences.preferencesFlow
    ) { entries, userPrefs ->
        entries.filter { it.ownerUsername == userPrefs.activeUsername }
    }

    val calibrationsFlow: Flow<Map<SignalSourceType, CalibrationState>> =
        calibrationDao.observeAll().map { entities ->
            entities.mapNotNull { entity ->
                runCatching { SignalSourceType.valueOf(entity.sourceType) }.getOrNull()?.let { src ->
                    src to CalibrationState(
                        sourceType = src,
                        baseline = entity.baseline,
                        noiseFloor = entity.noiseFloor,
                        sensitivity = entity.sensitivity,
                        interferenceDetected = entity.interferenceDetected,
                        signalQuality = entity.signalQuality,
                        calibratedAt = entity.calibratedAt,
                        isCalibrated = entity.isCalibrated
                    )
                }
            }.toMap()
        }

    val deviceProfilesFlow: Flow<List<DeviceProfile>> =
        profileDao.observeAll().map { list ->
            list.map { entity ->
                DeviceProfile(
                    id = entity.id,
                    manufacturer = entity.manufacturer,
                    modelName = entity.modelName,
                    connectionMethod = runCatching { SignalSourceType.valueOf(entity.connectionMethod) }
                        .getOrDefault(SignalSourceType.AUDIO_INPUT),
                    verificationStatus = runCatching {
                        com.example.core.detection.VerificationStatus.valueOf(entity.verificationStatus)
                    }.getOrDefault(com.example.core.detection.VerificationStatus.AWAITING_HARDWARE_VERIFICATION),
                    protocolNotes = entity.protocolNotes,
                    supportsFrequency = entity.supportsFrequency,
                    supportsTargetId = entity.supportsTargetId,
                    supportsConductivity = entity.supportsConductivity,
                    supportsPhase = entity.supportsPhase,
                    supportsFerrousFlag = entity.supportsFerrousFlag,
                    isCustom = entity.isCustom
                )
            }
        }

    val meteoriteNotesFlow: Flow<List<MeteoriteNoteEntity>> = noteDao.observeAll()

    suspend fun ensureBuiltInProfilesSeeded() {
        val entities = DeviceProfileDefaults.builtInProfiles().map { p ->
            DeviceProfileEntity(
                id = p.id,
                manufacturer = p.manufacturer,
                modelName = p.modelName,
                connectionMethod = p.connectionMethod.name,
                verificationStatus = p.verificationStatus.name,
                protocolNotes = p.protocolNotes,
                supportsFrequency = p.supportsFrequency,
                supportsTargetId = p.supportsTargetId,
                supportsConductivity = p.supportsConductivity,
                supportsPhase = p.supportsPhase,
                supportsFerrousFlag = p.supportsFerrousFlag,
                isCustom = false
            )
        }
        profileDao.insertAllIgnore(entities)
    }

    suspend fun saveCalibration(state: CalibrationState) {
        calibrationDao.upsert(
            CalibrationEntity(
                sourceType = state.sourceType.name,
                baseline = state.baseline,
                noiseFloor = state.noiseFloor,
                sensitivity = state.sensitivity,
                interferenceDetected = state.interferenceDetected,
                signalQuality = state.signalQuality,
                calibratedAt = state.calibratedAt,
                isCalibrated = state.isCalibrated
            )
        )
    }

    suspend fun saveHistorySession(entry: DetectionHistoryEntity): Long = historyDao.insert(entry)

    suspend fun deleteHistorySession(id: Long, ownerUsername: String?) =
        historyDao.deleteByIdAndOwner(id, ownerUsername)

    suspend fun clearAllHistory(ownerUsername: String?) = historyDao.clearByOwner(ownerUsername)

    suspend fun saveCustomDeviceProfile(profile: DeviceProfile) {
        profileDao.upsert(
            DeviceProfileEntity(
                id = profile.id,
                manufacturer = profile.manufacturer,
                modelName = profile.modelName,
                connectionMethod = profile.connectionMethod.name,
                verificationStatus = profile.verificationStatus.name,
                protocolNotes = profile.protocolNotes,
                supportsFrequency = profile.supportsFrequency,
                supportsTargetId = profile.supportsTargetId,
                supportsConductivity = profile.supportsConductivity,
                supportsPhase = profile.supportsPhase,
                supportsFerrousFlag = profile.supportsFerrousFlag,
                isCustom = true
            )
        )
    }

    suspend fun deleteCustomDeviceProfile(id: String) = profileDao.deleteCustomById(id)

    suspend fun saveMeteoriteNote(note: MeteoriteNoteEntity): Long = noteDao.insert(note)

    suspend fun deleteMeteoriteNote(id: Long) = noteDao.deleteById(id)

    suspend fun registerLocalUser(usernameRaw: String, password: String): AuthResult {
        val username = usernameRaw.trim()
        if (username.length < 3) return AuthResult.Error("auth_error_username_short")
        if (password.length < 6) return AuthResult.Error("auth_error_password_short")
        val existing = userDao.findByUsername(username)
        if (existing != null) return AuthResult.Error("auth_error_user_exists")

        val hashed = PasswordHasher.hashPassword(password)
        userDao.insert(
            LocalUserEntity(
                username = username,
                passwordHash = hashed.hashBase64,
                salt = hashed.saltBase64
            )
        )
        preferences.setActiveUsername(username)
        return AuthResult.Success(username)
    }

    suspend fun loginLocalUser(usernameRaw: String, password: String): AuthResult {
        val username = usernameRaw.trim()
        if (username.isBlank() || password.isBlank()) return AuthResult.Error("auth_error_empty_fields")
        val user = userDao.findByUsername(username) ?: return AuthResult.Error("auth_error_invalid_credentials")
        val ok = PasswordHasher.verifyPassword(password, user.passwordHash, user.salt)
        if (!ok) return AuthResult.Error("auth_error_invalid_credentials")
        preferences.setActiveUsername(user.username)
        return AuthResult.Success(user.username)
    }

    suspend fun logoutLocalUser() {
        preferences.setActiveUsername(null)
    }
}
