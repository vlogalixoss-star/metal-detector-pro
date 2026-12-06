package com.example.core.detection

enum class SignalSourceType {
    PHONE_MAGNETOMETER,
    AUDIO_INPUT,
    USB_HOST,
    BLUETOOTH_CLASSIC,
    BLUETOOTH_LE
}

enum class ConnectionStatus {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED,
    ERROR,
    PERMISSION_REQUIRED,
    UNAVAILABLE
}

enum class AlertTier {
    NONE,
    LOW,
    MEDIUM,
    HIGH
}

enum class MetalCategory {
    GOLD,
    SILVER,
    COPPER,
    IRON,
    STEEL,
    OTHER_METAL,
    UNKNOWN_TARGET
}

enum class AlertPattern {
    SONAR_PING,
    DOUBLE_PULSE,
    CONTINUOUS_TONE,
    TACTICAL_BEEP
}

enum class VerificationStatus {
    TESTED_AUDIO_ADAPTER,
    USB_AUDIO_CLASS_SUPPORTED,
    AWAITING_HARDWARE_VERIFICATION,
    VERIFIED_DEVICE_DECODER,
    USER_CUSTOM_PROFILE
}

data class DeviceProfile(
    val id: String,
    val manufacturer: String,
    val modelName: String,
    val connectionMethod: SignalSourceType,
    val verificationStatus: VerificationStatus,
    val protocolNotes: String,
    val supportsFrequency: Boolean = false,
    val supportsTargetId: Boolean = false,
    val supportsConductivity: Boolean = false,
    val supportsPhase: Boolean = false,
    val supportsFerrousFlag: Boolean = false,
    val isCustom: Boolean = false
)

data class DetectionSignal(
    val timestamp: Long,
    val sourceType: SignalSourceType,
    val signalStrength: Float,
    val frequency: Float? = null,
    val magneticField: Float? = null,
    val axisX: Float? = null,
    val axisY: Float? = null,
    val axisZ: Float? = null,
    val audioLevel: Float? = null,
    val targetId: Int? = null,
    val conductivity: Float? = null,
    val phaseAngle: Float? = null,
    val ferrousIndicator: Boolean? = null,
    val confidence: Float = 0f,
    val deviceProfile: DeviceProfile? = null,
    val deviceClassification: MetalCategory? = null,
    val deviceClassificationConfidence: Float? = null
)

data class MetalAnalysisResult(
    val category: MetalCategory,
    val confidence: Float,
    val isPhoneLimitationOnly: Boolean,
    val telemetryUsed: List<String>,
    val summaryKey: String
)

data class CalibrationState(
    val sourceType: SignalSourceType,
    val baseline: Float = 0f,
    val noiseFloor: Float = 1.5f,
    val sensitivity: Float = 0.65f,
    val interferenceDetected: Boolean = false,
    val signalQuality: Float = 1f,
    val calibratedAt: Long = 0L,
    val isCalibrated: Boolean = false
)

data class ProcessedSignal(
    val rawSignal: DetectionSignal,
    val rawValue: Float,
    val smoothedValue: Float,
    val baseline: Float,
    val deltaFromBaseline: Float,
    val sessionPeak: Float,
    val noiseFloor: Float,
    val snrDb: Float,
    val normalizedIntensity: Float,
    val alertTier: AlertTier,
    val isAlertActive: Boolean,
    val signalQuality: Float,
    val magneticInterference: Boolean,
    val metalAnalysis: MetalAnalysisResult,
    /** Horizontal field-vector angle in the phone sensor coordinate frame; not a target bearing. */
    val magneticDirectionDegrees: Float? = null,
    val magneticDirectionStrength: Float = 0f
)

data class ConnectionDiagnosticReport(
    val sourceType: SignalSourceType,
    val status: ConnectionStatus,
    val deviceName: String?,
    val sampleRateHz: Float,
    val signalQuality: Float,
    val detailMessage: String,
    val errorDetail: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class ExternalHardwareDevice(
    val id: String,
    val name: String,
    val addressOrPath: String,
    val sourceType: SignalSourceType,
    val rssiDbm: Int? = null,
    val isPairedOrAuthorized: Boolean = false,
    val supportsAudioInput: Boolean = false,
    val isOutputOnlyWarning: Boolean = false,
    val vendorId: Int? = null,
    val productId: Int? = null
)
