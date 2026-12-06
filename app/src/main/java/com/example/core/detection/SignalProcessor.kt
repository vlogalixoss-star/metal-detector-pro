package com.example.core.detection

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.math.atan2
import kotlin.math.PI
import java.util.ArrayDeque

/**
 * Pure Kotlin Signal Processing pipeline shared across all detection sources.
 * Maintains completely isolated calibration & filter buffers per SignalSourceType.
 */
class SignalProcessor {

    private data class SourceRuntime(
        val movingWindow: ArrayDeque<Float> = ArrayDeque(),
        val calibrationBuffer: MutableList<Float> = mutableListOf(),
        var lastLowPassValue: Float? = null,
        var sessionPeak: Float = 0f,
        var isAlertLatched: Boolean = false,
        var lastAlertChangeTimeMs: Long = 0L,
        var isCalibrating: Boolean = false,
        var calibrationTargetSamples: Int = 25,
        var calibration: CalibrationState
    )

    private val runtimes: MutableMap<SignalSourceType, SourceRuntime> =
        SignalSourceType.entries.associateWith { source ->
            SourceRuntime(
                calibration = CalibrationState(
                    sourceType = source,
                    baseline = if (source == SignalSourceType.PHONE_MAGNETOMETER) 45f else 0f,
                    noiseFloor = if (source == SignalSourceType.PHONE_MAGNETOMETER) 1.5f else 2.0f,
                    sensitivity = 0.65f
                )
            )
        }.toMutableMap()

    fun getCalibration(sourceType: SignalSourceType): CalibrationState {
        return runtimes.getValue(sourceType).calibration
    }

    fun restoreCalibration(state: CalibrationState) {
        val rt = runtimes.getValue(state.sourceType)
        rt.calibration = state
    }

    fun setSensitivity(sourceType: SignalSourceType, sensitivity: Float) {
        val clamped = sensitivity.coerceIn(0.1f, 1.0f)
        val rt = runtimes.getValue(sourceType)
        rt.calibration = rt.calibration.copy(sensitivity = clamped)
    }

    fun beginCalibration(sourceType: SignalSourceType, sampleCount: Int = 20) {
        val rt = runtimes.getValue(sourceType)
        rt.calibrationBuffer.clear()
        rt.calibrationTargetSamples = sampleCount.coerceAtLeast(5)
        rt.isCalibrating = true
    }

    fun isCalibrating(sourceType: SignalSourceType): Boolean =
        runtimes.getValue(sourceType).isCalibrating

    fun cancelCalibration(sourceType: SignalSourceType) {
        val runtime = runtimes.getValue(sourceType)
        runtime.isCalibrating = false
        runtime.calibrationBuffer.clear()
    }

    fun resetSessionPeak(sourceType: SignalSourceType) {
        val rt = runtimes.getValue(sourceType)
        rt.sessionPeak = 0f
        rt.isAlertLatched = false
        rt.movingWindow.clear()
        rt.lastLowPassValue = null
    }

    /**
     * Immediately calibrates from a given list of real baseline samples (useful for tests & fast capture).
     */
    fun calibrateFromSamples(
        sourceType: SignalSourceType,
        samples: List<Float>,
        timestamp: Long = System.currentTimeMillis()
    ): CalibrationState {
        val rt = runtimes.getValue(sourceType)
        if (samples.isEmpty()) return rt.calibration
        val mean = samples.average().toFloat()
        val variance = samples.map { (it - mean) * (it - mean) }.average().toFloat()
        val stdDev = sqrt(variance)
        val minFloor = if (sourceType == SignalSourceType.PHONE_MAGNETOMETER) 1.2f else 1.5f
        val computedFloor = max(minFloor, stdDev * 2.0f)
        val interference = when (sourceType) {
            SignalSourceType.PHONE_MAGNETOMETER -> stdDev > 7.5f || mean > 120f
            SignalSourceType.AUDIO_INPUT -> stdDev > 14f
            else -> stdDev > 18f
        }
        val quality = (1f - (stdDev / 25f)).coerceIn(0.15f, 1.0f)
        val newCalibration = rt.calibration.copy(
            baseline = mean,
            noiseFloor = computedFloor,
            interferenceDetected = interference,
            signalQuality = quality,
            calibratedAt = timestamp,
            isCalibrated = true
        )
        rt.calibration = newCalibration
        rt.isCalibrating = false
        rt.calibrationBuffer.clear()
        return newCalibration
    }

    fun process(signal: DetectionSignal): ProcessedSignal {
        val rt = runtimes.getValue(signal.sourceType)
        val rawValue = extractPrimaryMetric(signal)

        // Collect calibration samples if calibration is active
        if (rt.isCalibrating) {
            rt.calibrationBuffer.add(rawValue)
            if (rt.calibrationBuffer.size >= rt.calibrationTargetSamples) {
                calibrateFromSamples(signal.sourceType, rt.calibrationBuffer, signal.timestamp)
            }
        } else if (!rt.calibration.isCalibrated && rt.movingWindow.isEmpty()) {
            // Initialize baseline lazily to first real reading so ambient Earth field (~45-60uT) doesn't false-trigger
            rt.calibration = rt.calibration.copy(
                baseline = rawValue,
                calibratedAt = signal.timestamp
            )
        }

        // 1. Moving Average Filter (window size = 5)
        rt.movingWindow.addLast(rawValue)
        if (rt.movingWindow.size > 5) {
            rt.movingWindow.removeFirst()
        }
        val movingAvg = rt.movingWindow.average().toFloat()

        // 2. Exponential Low-Pass Noise Reduction
        val alpha = 0.35f
        val prev = rt.lastLowPassValue ?: movingAvg
        val smoothed = prev + alpha * (movingAvg - prev)
        rt.lastLowPassValue = smoothed

        // 3. Delta from source-specific calibrated baseline
        val baseline = rt.calibration.baseline
        val rawDelta = abs(smoothed - baseline)
        val noiseFloor = rt.calibration.noiseFloor

        // Deadband noise suppression
        val effectiveDelta = if (rawDelta < noiseFloor * 0.65f) 0f else rawDelta

        // 4. Peak Tracking
        if (smoothed > rt.sessionPeak) {
            rt.sessionPeak = smoothed
        }

        // 5. Adaptive Threshold based on Sensitivity (0.1..1.0) and Noise Floor
        val sensitivity = rt.calibration.sensitivity
        val sensitivityScale = 1.65f - (sensitivity * 1.25f) // higher sensitivity = lower threshold
        val baseThreshold = when (signal.sourceType) {
            SignalSourceType.PHONE_MAGNETOMETER -> max(2.8f, noiseFloor * 1.8f) * sensitivityScale
            SignalSourceType.AUDIO_INPUT -> max(8f, noiseFloor * 2.2f) * sensitivityScale
            else -> max(7f, noiseFloor * 2.2f) * sensitivityScale
        }
        val releaseThreshold = baseThreshold * 0.72f

        // 6. Hysteresis to prevent rapid flickering alerts
        val minHoldMs = 180L
        val elapsedSinceSwitch = signal.timestamp - rt.lastAlertChangeTimeMs
        if (!rt.isAlertLatched && effectiveDelta >= baseThreshold) {
            rt.isAlertLatched = true
            rt.lastAlertChangeTimeMs = signal.timestamp
        } else if (rt.isAlertLatched && effectiveDelta < releaseThreshold && elapsedSinceSwitch >= minHoldMs) {
            rt.isAlertLatched = false
            rt.lastAlertChangeTimeMs = signal.timestamp
        }

        val alertTier = when {
            !rt.isAlertLatched -> AlertTier.NONE
            effectiveDelta >= baseThreshold * 3.0f -> AlertTier.HIGH
            effectiveDelta >= baseThreshold * 1.75f -> AlertTier.MEDIUM
            else -> AlertTier.LOW
        }

        val normalizedIntensity = (effectiveDelta / (baseThreshold * 3.5f)).coerceIn(0f, 1f)
        val snrDb = if (noiseFloor > 0.01f && effectiveDelta > 0.01f) {
            (20f * log10((effectiveDelta / noiseFloor).toDouble())).toFloat().coerceIn(0f, 60f)
        } else {
            0f
        }

        val interference = rt.calibration.interferenceDetected ||
            (signal.sourceType == SignalSourceType.PHONE_MAGNETOMETER && abs(rawValue - smoothed) > 25f)

        val metalAnalysis = analyzeMetal(signal, effectiveDelta, baseThreshold)

        return ProcessedSignal(
            rawSignal = signal,
            rawValue = rawValue,
            smoothedValue = smoothed,
            baseline = baseline,
            deltaFromBaseline = effectiveDelta,
            sessionPeak = rt.sessionPeak,
            noiseFloor = noiseFloor,
            snrDb = snrDb,
            normalizedIntensity = normalizedIntensity,
            alertTier = alertTier,
            isAlertActive = rt.isAlertLatched,
            signalQuality = rt.calibration.signalQuality,
            magneticInterference = interference,
            metalAnalysis = metalAnalysis,
            magneticDirectionDegrees = if (
                signal.sourceType == SignalSourceType.PHONE_MAGNETOMETER &&
                signal.axisX != null && signal.axisY != null &&
                (kotlin.math.abs(signal.axisX) + kotlin.math.abs(signal.axisY)) > 0.05f
            ) {
                (atan2(signal.axisY!!, signal.axisX!!) * 180.0 / PI).toFloat()
            } else null,
            magneticDirectionStrength = if (signal.axisX != null && signal.axisY != null) {
                sqrt(signal.axisX * signal.axisX + signal.axisY * signal.axisY)
            } else 0f
        )
    }

    private fun extractPrimaryMetric(signal: DetectionSignal): Float {
        return when (signal.sourceType) {
            SignalSourceType.PHONE_MAGNETOMETER -> signal.magneticField ?: signal.signalStrength
            SignalSourceType.AUDIO_INPUT -> signal.audioLevel ?: signal.signalStrength
            else -> signal.magneticField ?: signal.signalStrength
        }
    }

    /**
     * Scientifically honest metal analysis:
     * - Phone magnetometer CANNOT identify non-ferrous metals or confirm metal species.
     * - External detector data only yields probabilistic estimates when real telemetry fields exist.
     */
    fun analyzeMetal(
        signal: DetectionSignal,
        delta: Float,
        threshold: Float
    ): MetalAnalysisResult {
        if (signal.sourceType == SignalSourceType.PHONE_MAGNETOMETER) {
            return MetalAnalysisResult(
                category = MetalCategory.UNKNOWN_TARGET,
                confidence = if (delta >= threshold) min(0.35f, 0.12f + (delta / (threshold * 10f))) else 0f,
                isPhoneLimitationOnly = true,
                telemetryUsed = listOf("3-axis magnetometer (µT)"),
                summaryKey = if (delta >= threshold) "analysis_phone_magnetic_anomaly"
                    else "analysis_phone_ambient_baseline"
            )
        }

        val verifiedCategory = signal.deviceClassification
        val verifiedConfidence = signal.deviceClassificationConfidence
        if (signal.deviceProfile?.verificationStatus == VerificationStatus.VERIFIED_DEVICE_DECODER &&
            verifiedCategory != null && verifiedConfidence != null && verifiedConfidence in 0.0f..1.0f
        ) {
            return MetalAnalysisResult(
                category = verifiedCategory,
                confidence = verifiedConfidence,
                isPhoneLimitationOnly = false,
                telemetryUsed = listOf("Verified ${signal.deviceProfile.manufacturer} ${signal.deviceProfile.modelName} decoder"),
                summaryKey = "analysis_verified_device_decoder"
            )
        }

        val telemetry = buildList {
            if (signal.audioLevel != null) add("Audio amplitude")
            if (signal.frequency != null) add("Estimated audio frequency")
            if (signal.targetId != null) add("Manufacturer-specific Target ID (${signal.targetId})")
            if (signal.conductivity != null) add("Device-reported conductivity")
            if (signal.phaseAngle != null) add("Device-reported phase")
            if (signal.ferrousIndicator != null) add("Device-reported ferrous flag")
        }

        // Target IDs, conductivity scales and phase values differ between manufacturers and models.
        // Never map them to gold/silver/copper/iron without a verified model-specific decoder.
        val hasVerifiedFerrousFlag = signal.ferrousIndicator != null &&
            signal.deviceProfile?.supportsFerrousFlag == true
        if (hasVerifiedFerrousFlag) {
            return MetalAnalysisResult(
                category = MetalCategory.OTHER_METAL,
                confidence = 0.45f,
                isPhoneLimitationOnly = false,
                telemetryUsed = telemetry,
                summaryKey = "analysis_external_ferrous_response_only"
            )
        }

        return MetalAnalysisResult(
            category = MetalCategory.UNKNOWN_TARGET,
            confidence = if (delta >= threshold && telemetry.isNotEmpty()) 0.2f else 0f,
            isPhoneLimitationOnly = false,
            telemetryUsed = telemetry,
            summaryKey = if (telemetry.isEmpty()) "analysis_insufficient_data"
                else "analysis_device_specific_decoder_required"
        )
    }
}
