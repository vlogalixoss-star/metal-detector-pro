package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.detection.AlertPattern
import com.example.core.detection.AlertTier
import com.example.core.detection.CalibrationState
import com.example.core.detection.ConnectionDiagnosticReport
import com.example.core.detection.ConnectionStatus
import com.example.core.detection.DetectionEngine
import com.example.core.detection.DeviceProfile
import com.example.core.detection.ExternalHardwareDevice
import com.example.core.detection.ProcessedSignal
import com.example.core.detection.SignalSourceType
import com.example.core.detection.VerificationStatus
import com.example.data.local.AppDatabase
import com.example.data.local.DetectionHistoryEntity
import com.example.data.local.MeteoriteNoteEntity
import com.example.data.preferences.AppPreferencesRepository
import com.example.data.preferences.UserPreferences
import com.example.data.repository.AuthResult
import com.example.data.repository.MetalDetectorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val prefsRepo = AppPreferencesRepository(application)
    val repository = MetalDetectorRepository(database, prefsRepo)
    val detectionEngine = DetectionEngine(application)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    val historyList: StateFlow<List<DetectionHistoryEntity>> = repository.historyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val deviceProfiles: StateFlow<List<DeviceProfile>> = repository.deviceProfilesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val meteoriteNotes: StateFlow<List<MeteoriteNoteEntity>> = repository.meteoriteNotesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val calibrationsMap: StateFlow<Map<SignalSourceType, CalibrationState>> =
        repository.calibrationsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val isDetecting: StateFlow<Boolean> = detectionEngine.isDetecting
    val activeSource: StateFlow<SignalSourceType> = detectionEngine.activeSource
    val processedSignal: StateFlow<ProcessedSignal?> = detectionEngine.processedSignal
    val waveformHistory: StateFlow<List<ProcessedSignal>> = detectionEngine.waveformHistory

    val phoneMagnetometerAvailable: StateFlow<Boolean> = detectionEngine.phoneProvider.isAvailable
    val phoneSensorName: StateFlow<String> = detectionEngine.phoneProvider.sensorName

    val audioDevices: StateFlow<List<ExternalHardwareDevice>> =
        detectionEngine.externalManager.audioProvider.detectedInputDevices
    val usbDevices: StateFlow<List<ExternalHardwareDevice>> =
        detectionEngine.externalManager.usbProvider.discoveredDevices
    val btDevices: StateFlow<List<ExternalHardwareDevice>> =
        detectionEngine.externalManager.bluetoothProvider.discoveredDevices

    val audioStatus: StateFlow<ConnectionStatus> =
        detectionEngine.externalManager.audioProvider.status
    val usbStatus: StateFlow<ConnectionStatus> =
        detectionEngine.externalManager.usbProvider.status
    val btStatus: StateFlow<ConnectionStatus> =
        detectionEngine.externalManager.bluetoothProvider.status

    val audioDiagnosticNote: StateFlow<String> =
        detectionEngine.externalManager.audioProvider.diagnosticNote
    val usbDiagnosticNote: StateFlow<String> =
        detectionEngine.externalManager.usbProvider.diagnosticMessage
    val btDiagnosticNote: StateFlow<String> =
        detectionEngine.externalManager.bluetoothProvider.diagnosticMessage
    val diagnosticsReports: StateFlow<Map<SignalSourceType, ConnectionDiagnosticReport>> =
        detectionEngine.externalManager.diagnostics.reports

    private val _selectedProfile = MutableStateFlow<DeviceProfile?>(null)
    val selectedProfile: StateFlow<DeviceProfile?> = _selectedProfile.asStateFlow()

    private val _calibrationInProgress = MutableStateFlow(false)
    val calibrationInProgress: StateFlow<Boolean> = _calibrationInProgress.asStateFlow()

    private val _authMessageKey = MutableStateFlow<String?>(null)
    val authMessageKey: StateFlow<String?> = _authMessageKey.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureBuiltInProfilesSeeded()
            val savedCalibrations = repository.calibrationsFlow.first()
            savedCalibrations.values.forEach { state ->
                detectionEngine.signalProcessor.restoreCalibration(state)
            }
            val profiles = repository.deviceProfilesFlow.first()
            if (_selectedProfile.value == null && profiles.isNotEmpty()) {
                _selectedProfile.value = profiles.first()
            }
        }
    }

    fun selectProfile(profile: DeviceProfile) {
        _selectedProfile.value = profile
    }

    fun startPhoneDetection() {
        detectionEngine.startPhoneDetection(viewModelScope) { signal ->
            triggerAlertFromPrefs(signal)
        }
    }

    fun startAudioDetection() {
        val ok = detectionEngine.startAudioDetection(viewModelScope, _selectedProfile.value) { signal ->
            triggerAlertFromPrefs(signal)
        }
        if (ok) {
            val prefs = preferences.value
            detectionEngine.alertManager.playExternalConnectedChime(
                viewModelScope,
                prefs.soundEnabled,
                prefs.alertVolume
            )
        }
    }

    fun startBluetoothDetection(address: String) {
        val ok = detectionEngine.startBluetoothDetection(viewModelScope, address, _selectedProfile.value) { signal ->
            triggerAlertFromPrefs(signal)
        }
        if (ok) {
            val prefs = preferences.value
            detectionEngine.alertManager.playExternalConnectedChime(
                viewModelScope,
                prefs.soundEnabled,
                prefs.alertVolume
            )
        }
    }

    fun previewAlertPattern(pattern: AlertPattern) {
        val prefs = preferences.value
        if (!prefs.soundEnabled || prefs.alertVolume <= 0f) return
        detectionEngine.alertManager.previewPattern(viewModelScope, pattern, prefs.alertVolume)
    }

    private fun triggerAlertFromPrefs(processed: ProcessedSignal) {
        val prefs = preferences.value
        detectionEngine.alertManager.triggerAlert(
            scope = viewModelScope,
            tier = processed.alertTier,
            soundEnabled = prefs.soundEnabled,
            vibrationEnabled = prefs.vibrationEnabled,
            volume = prefs.alertVolume,
            pattern = prefs.alertPattern
        )
    }

    fun stopDetectionAndSave(notes: String = "") {
        val summary = detectionEngine.stopDetection() ?: return
        val prefs = preferences.value
        val deviceName = when (summary.sourceType) {
            SignalSourceType.PHONE_MAGNETOMETER -> phoneSensorName.value
            else -> _selectedProfile.value?.modelName ?: summary.sourceType.name
        }
        viewModelScope.launch {
            repository.saveHistorySession(
                DetectionHistoryEntity(
                    timestamp = summary.startedAt,
                    sourceType = summary.sourceType.name,
                    deviceName = deviceName,
                    peakValue = summary.peakValue,
                    avgValue = summary.averageValue,
                    durationMs = summary.durationMs,
                    alertType = summary.alertTier.name,
                    notes = notes,
                    ownerUsername = prefs.activeUsername
                )
            )
        }
    }

    fun calibrateSource(sourceType: SignalSourceType) {
        // Calibration must be based on real samples from the matching active source.
        // Never mark an empty/idle source as calibrated merely because a timer elapsed.
        if (!detectionEngine.isDetecting.value || detectionEngine.activeSource.value != sourceType) {
            _calibrationInProgress.value = false
            return
        }
        _calibrationInProgress.value = true
        detectionEngine.signalProcessor.beginCalibration(sourceType, sampleCount = 20)
        viewModelScope.launch {
            val deadline = System.currentTimeMillis() + 8_000L
            while (detectionEngine.signalProcessor.isCalibrating(sourceType) &&
                System.currentTimeMillis() < deadline
            ) {
                kotlinx.coroutines.delay(100L)
            }
            if (!detectionEngine.signalProcessor.isCalibrating(sourceType)) {
                val finalized = detectionEngine.signalProcessor.getCalibration(sourceType)
                if (finalized.isCalibrated) repository.saveCalibration(finalized)
            } else {
                detectionEngine.signalProcessor.cancelCalibration(sourceType)
            }
            _calibrationInProgress.value = false
        }
    }

    fun setSensitivity(sourceType: SignalSourceType, value: Float) {
        detectionEngine.setSensitivity(sourceType, value)
        viewModelScope.launch {
            val updated = detectionEngine.signalProcessor.getCalibration(sourceType)
            repository.saveCalibration(updated)
        }
    }

    fun refreshExternalHardware() {
        detectionEngine.externalManager.refreshAllDiscovery()
    }

    fun startBluetoothScan() {
        detectionEngine.externalManager.bluetoothProvider.startScan()
    }

    fun stopBluetoothScan() {
        detectionEngine.externalManager.bluetoothProvider.stopScan()
    }

    fun connectUsbDevice(deviceId: String): ConnectionDiagnosticReport {
        val report = detectionEngine.externalManager.usbProvider.connect(deviceId, _selectedProfile.value)
        detectionEngine.externalManager.diagnostics.record(report)
        return report
    }

    fun attemptBluetoothReconnect(): Boolean =
        detectionEngine.externalManager.bluetoothProvider.attemptReconnect(viewModelScope)

    fun disconnectExternalDevices() {
        detectionEngine.stopDetection()
        detectionEngine.externalManager.stopAll()
    }

    fun addCustomProfile(
        manufacturer: String,
        modelName: String,
        method: SignalSourceType,
        notes: String,
        supportsFreq: Boolean,
        supportsTargetId: Boolean
    ) {
        val mfg = manufacturer.trim()
        val mdl = modelName.trim()
        if (mfg.isEmpty() || mdl.isEmpty()) return
        val profile = DeviceProfile(
            id = "custom_${System.currentTimeMillis()}",
            manufacturer = mfg,
            modelName = mdl,
            connectionMethod = method,
            verificationStatus = VerificationStatus.USER_CUSTOM_PROFILE,
            protocolNotes = notes.ifBlank { "User-defined custom detector profile." },
            supportsFrequency = supportsFreq,
            supportsTargetId = supportsTargetId,
            isCustom = true
        )
        viewModelScope.launch {
            repository.saveCustomDeviceProfile(profile)
            _selectedProfile.value = profile
        }
    }

    fun deleteCustomProfile(id: String) {
        viewModelScope.launch { repository.deleteCustomDeviceProfile(id) }
    }

    fun saveMeteoriteNote(type: String, title: String, note: String, photoUri: String?) {
        if (title.isBlank() && note.isBlank()) return
        viewModelScope.launch {
            repository.saveMeteoriteNote(
                MeteoriteNoteEntity(
                    meteoriteType = type,
                    title = title.trim().ifBlank { type },
                    observationNote = note.trim(),
                    photoUri = photoUri
                )
            )
        }
    }

    fun deleteMeteoriteNote(id: Long) {
        viewModelScope.launch { repository.deleteMeteoriteNote(id) }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistorySession(id, preferences.value.activeUsername)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAllHistory(preferences.value.activeUsername)
        }
    }

    fun registerLocalUser(username: String, password: String) {
        viewModelScope.launch {
            when (val res = repository.registerLocalUser(username, password)) {
                is AuthResult.Success -> _authMessageKey.value = "auth_success_registered"
                is AuthResult.Error -> _authMessageKey.value = res.messageKey
            }
        }
    }

    fun loginLocalUser(username: String, password: String) {
        viewModelScope.launch {
            when (val res = repository.loginLocalUser(username, password)) {
                is AuthResult.Success -> _authMessageKey.value = "auth_success_logged_in"
                is AuthResult.Error -> _authMessageKey.value = res.messageKey
            }
        }
    }

    fun logoutLocalUser() {
        viewModelScope.launch {
            repository.logoutLocalUser()
            _authMessageKey.value = null
        }
    }

    fun clearAuthMessage() {
        _authMessageKey.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
    }

    fun setLanguage(code: String) {
        viewModelScope.launch { prefsRepo.setLanguageCode(code) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setVibrationEnabled(enabled) }
    }

    fun setAlertVolume(volume: Float) {
        viewModelScope.launch { prefsRepo.setAlertVolume(volume) }
    }

    fun setAlertPattern(pattern: AlertPattern) {
        viewModelScope.launch { prefsRepo.setAlertPattern(pattern) }
    }

    fun unlockExtendedSpectrum() {
        viewModelScope.launch { prefsRepo.setExtendedSpectrumUnlocked(true) }
    }

    override fun onCleared() {
        super.onCleared()
        detectionEngine.stopDetection()
    }
}
