package com.example.core.detection

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/**
 * Central DetectionEngine decoupling UI from hardware providers and DSP processing.
 */
class DetectionEngine(context: Context) {

    val phoneProvider = PhoneSensorProvider(context)
    val externalManager = ExternalDeviceManager(context)
    val signalProcessor = SignalProcessor()
    val alertManager = AlertAudioManager(context)

    private val _activeSource = MutableStateFlow(SignalSourceType.PHONE_MAGNETOMETER)
    val activeSource: StateFlow<SignalSourceType> = _activeSource.asStateFlow()

    private val _isDetecting = MutableStateFlow(false)
    val isDetecting: StateFlow<Boolean> = _isDetecting.asStateFlow()

    private val _processedSignal = MutableStateFlow<ProcessedSignal?>(null)
    val processedSignal: StateFlow<ProcessedSignal?> = _processedSignal.asStateFlow()

    private val _waveformHistory = MutableStateFlow<List<ProcessedSignal>>(emptyList())
    val waveformHistory: StateFlow<List<ProcessedSignal>> = _waveformHistory.asStateFlow()

    private var streamJob: Job? = null
    private var sessionStartTimeMs: Long = 0L
    private var sessionSampleSum: Double = 0.0
    private var sessionSampleCount: Long = 0L
    private var sessionPeak: Float = 0f
    private var sessionMaxAlertTier: AlertTier = AlertTier.NONE

    data class SessionSummary(
        val startedAt: Long,
        val durationMs: Long,
        val sourceType: SignalSourceType,
        val peakValue: Float,
        val averageValue: Float,
        val alertTier: AlertTier
    )

    fun startPhoneDetection(
        scope: CoroutineScope,
        onAlertTriggered: (ProcessedSignal) -> Unit
    ): Boolean {
        stopDetection()
        _activeSource.value = SignalSourceType.PHONE_MAGNETOMETER
        val started = phoneProvider.start()
        if (!started) {
            _isDetecting.value = false
            return false
        }
        beginSessionMetrics()
        _isDetecting.value = true
        streamJob = scope.launch {
            phoneProvider.latestSignal.filterNotNull().collect { sig ->
                handleIncomingSignal(sig, onAlertTriggered)
            }
        }
        return true
    }

    fun startAudioDetection(
        scope: CoroutineScope,
        profile: DeviceProfile?,
        onAlertTriggered: (ProcessedSignal) -> Unit
    ): Boolean {
        stopDetection()
        _activeSource.value = SignalSourceType.AUDIO_INPUT
        val started = externalManager.startAudio(scope, profile)
        if (!started) {
            _isDetecting.value = false
            return false
        }
        beginSessionMetrics()
        _isDetecting.value = true
        streamJob = scope.launch {
            externalManager.audioProvider.latestSignal.filterNotNull().collect { sig ->
                handleIncomingSignal(sig, onAlertTriggered)
            }
        }
        return true
    }

    fun startBluetoothDetection(
        scope: CoroutineScope,
        address: String,
        profile: DeviceProfile?,
        onAlertTriggered: (ProcessedSignal) -> Unit
    ): Boolean {
        stopDetection()
        val discoveredType = externalManager.bluetoothProvider.discoveredDevices.value
            .firstOrNull { it.addressOrPath.equals(address, ignoreCase = true) }?.sourceType
            ?: SignalSourceType.BLUETOOTH_LE
        _activeSource.value = discoveredType
        val started = externalManager.bluetoothProvider.connectToDevice(address, profile, scope)
        if (!started) {
            _isDetecting.value = false
            return false
        }
        beginSessionMetrics()
        _isDetecting.value = true
        streamJob = scope.launch {
            externalManager.bluetoothProvider.latestSignal.filterNotNull().collect { sig ->
                handleIncomingSignal(sig.copy(sourceType = discoveredType), onAlertTriggered)
            }
        }
        return true
    }

    private fun beginSessionMetrics() {
        sessionStartTimeMs = System.currentTimeMillis()
        sessionSampleSum = 0.0
        sessionSampleCount = 0L
        sessionPeak = 0f
        sessionMaxAlertTier = AlertTier.NONE
        signalProcessor.resetSessionPeak(_activeSource.value)
        _processedSignal.value = null
        _waveformHistory.value = emptyList()
    }

    private fun handleIncomingSignal(
        signal: DetectionSignal,
        onAlertTriggered: (ProcessedSignal) -> Unit
    ) {
        val processed = signalProcessor.process(signal)
        _processedSignal.value = processed

        sessionSampleSum += processed.smoothedValue
        sessionSampleCount++
        if (processed.smoothedValue > sessionPeak) {
            sessionPeak = processed.smoothedValue
        }
        if (processed.alertTier.ordinal > sessionMaxAlertTier.ordinal) {
            sessionMaxAlertTier = processed.alertTier
        }

        val history = (_waveformHistory.value + processed).takeLast(60)
        _waveformHistory.value = history

        if (processed.isAlertActive) {
            onAlertTriggered(processed)
        }
    }

    fun calibrateCurrentSource() {
        signalProcessor.beginCalibration(_activeSource.value, sampleCount = 20)
    }

    fun setSensitivity(sourceType: SignalSourceType, value: Float) {
        signalProcessor.setSensitivity(sourceType, value)
    }

    fun stopDetection(): SessionSummary? {
        val wasRunning = _isDetecting.value
        streamJob?.cancel()
        streamJob = null
        phoneProvider.stop()
        externalManager.stopAll()
        _isDetecting.value = false
        if (!wasRunning || sessionSampleCount == 0L) return null
        val duration = (System.currentTimeMillis() - sessionStartTimeMs).coerceAtLeast(500L)
        return SessionSummary(
            startedAt = sessionStartTimeMs,
            durationMs = duration,
            sourceType = _activeSource.value,
            peakValue = sessionPeak,
            averageValue = (sessionSampleSum / sessionSampleCount).toFloat(),
            alertTier = sessionMaxAlertTier
        )
    }
}
