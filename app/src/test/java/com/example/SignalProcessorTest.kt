package com.example

import com.example.core.detection.AlertTier
import com.example.core.detection.DetectionSignal
import com.example.core.detection.MetalCategory
import com.example.core.detection.SignalProcessor
import com.example.core.detection.SignalSourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignalProcessorTest {

    @Test
    fun `baseline calibration and noise reduction suppress small ambient jitter`() {
        val processor = SignalProcessor()
        val cal = processor.calibrateFromSamples(
            SignalSourceType.PHONE_MAGNETOMETER,
            listOf(45.0f, 45.4f, 44.8f, 45.1f, 45.2f),
            timestamp = 1000L
        )
        assertTrue(cal.isCalibrated)
        assertEquals(45.1f, cal.baseline, 0.2f)
        assertFalse(cal.interferenceDetected)

        val quietSignal = processor.process(
            DetectionSignal(
                timestamp = 1100L,
                sourceType = SignalSourceType.PHONE_MAGNETOMETER,
                signalStrength = 45.5f,
                magneticField = 45.5f
            )
        )
        assertFalse(quietSignal.isAlertActive)
        assertEquals(AlertTier.NONE, quietSignal.alertTier)
    }

    @Test
    fun `strong magnetic spike triggers alert and tracks session peak`() {
        val processor = SignalProcessor()
        processor.calibrateFromSamples(
            SignalSourceType.PHONE_MAGNETOMETER,
            listOf(45f, 45f, 45f, 45f, 45f),
            timestamp = 1000L
        )

        var lastProcessed = processor.process(
            DetectionSignal(
                timestamp = 1100L,
                sourceType = SignalSourceType.PHONE_MAGNETOMETER,
                signalStrength = 140f,
                magneticField = 140f
            )
        )
        repeat(6) { step ->
            lastProcessed = processor.process(
                DetectionSignal(
                    timestamp = 1200L + step * 50L,
                    sourceType = SignalSourceType.PHONE_MAGNETOMETER,
                    signalStrength = 145f,
                    magneticField = 145f
                )
            )
        }

        assertTrue(lastProcessed.isAlertActive)
        assertEquals(AlertTier.HIGH, lastProcessed.alertTier)
        assertTrue(lastProcessed.sessionPeak >= 120f)
        // Phone magnetometer must NEVER fabricate Gold/Silver/Copper!
        assertEquals(MetalCategory.UNKNOWN_TARGET, lastProcessed.metalAnalysis.category)
        assertTrue(lastProcessed.metalAnalysis.isPhoneLimitationOnly)
    }

    @Test
    fun `hysteresis prevents immediate alert release until below release threshold`() {
        val processor = SignalProcessor()
        processor.calibrateFromSamples(
            SignalSourceType.PHONE_MAGNETOMETER,
            listOf(45f, 45f, 45f, 45f, 45f),
            timestamp = 1000L
        )
        processor.setSensitivity(SignalSourceType.PHONE_MAGNETOMETER, 0.8f)

        // Trigger alert
        var result = processor.process(
            DetectionSignal(
                timestamp = 1050L,
                sourceType = SignalSourceType.PHONE_MAGNETOMETER,
                signalStrength = 75f,
                magneticField = 75f
            )
        )
        assertTrue(result.isAlertActive)

        // Drop slightly within hold window: remains latched due to hysteresis
        result = processor.process(
            DetectionSignal(
                timestamp = 1100L,
                sourceType = SignalSourceType.PHONE_MAGNETOMETER,
                signalStrength = 50f,
                magneticField = 50f
            )
        )
        assertTrue(result.isAlertActive)
    }

    @Test
    fun `calibrations remain strictly isolated per source type`() {
        val processor = SignalProcessor()
        processor.calibrateFromSamples(SignalSourceType.PHONE_MAGNETOMETER, listOf(48f, 48f, 48f), 1000L)
        processor.calibrateFromSamples(SignalSourceType.AUDIO_INPUT, listOf(12f, 12f, 12f), 1000L)

        val phoneCal = processor.getCalibration(SignalSourceType.PHONE_MAGNETOMETER)
        val audioCal = processor.getCalibration(SignalSourceType.AUDIO_INPUT)

        assertNotEquals(phoneCal.baseline, audioCal.baseline)
        assertEquals(48f, phoneCal.baseline, 0.1f)
        assertEquals(12f, audioCal.baseline, 0.1f)
    }

    @Test
    fun `manufacturer target ID alone never claims a specific metal`() {
        val processor = SignalProcessor()
        val result = processor.analyzeMetal(
            DetectionSignal(
                timestamp = 1000L,
                sourceType = SignalSourceType.BLUETOOTH_LE,
                signalStrength = 80f,
                targetId = 15
            ),
            delta = 40f,
            threshold = 10f
        )
        assertEquals(MetalCategory.UNKNOWN_TARGET, result.category)
        assertEquals("analysis_device_specific_decoder_required", result.summaryKey)
    }

    @Test
    fun `ferrous flag is only reported as a broad ferrous response when profile declares it`() {
        val processor = SignalProcessor()
        val profile = com.example.core.detection.DeviceProfile(
            id = "verified_test_profile",
            manufacturer = "Test",
            modelName = "Test detector",
            connectionMethod = SignalSourceType.BLUETOOTH_LE,
            verificationStatus = com.example.core.detection.VerificationStatus.USER_CUSTOM_PROFILE,
            protocolNotes = "Test fixture",
            supportsFerrousFlag = true
        )
        val result = processor.analyzeMetal(
            DetectionSignal(
                timestamp = 1000L,
                sourceType = SignalSourceType.BLUETOOTH_LE,
                signalStrength = 80f,
                ferrousIndicator = true,
                deviceProfile = profile
            ),
            delta = 40f,
            threshold = 10f
        )
        assertEquals(MetalCategory.OTHER_METAL, result.category)
        assertTrue(result.confidence <= 0.5f)
    }
    @Test
    fun `decoder registry only decodes payloads for the exact registered profile`() {
        val registry = com.example.core.detection.DetectorTelemetryDecoderRegistry()
        val profile = com.example.core.detection.DeviceProfile(
            id = "vendor_model_v1",
            manufacturer = "Example",
            modelName = "Detector V1",
            connectionMethod = SignalSourceType.BLUETOOTH_LE,
            verificationStatus = com.example.core.detection.VerificationStatus.USER_CUSTOM_PROFILE,
            protocolNotes = "Test-only decoder profile"
        )
        registry.register(profile.id) { payload, timestamp, deviceProfile ->
            DetectionSignal(
                timestamp = timestamp,
                sourceType = SignalSourceType.BLUETOOTH_LE,
                signalStrength = (payload.first().toInt() and 0xFF).toFloat(),
                confidence = 0.5f,
                deviceProfile = deviceProfile
            )
        }
        val decoded = registry.decode(profile, byteArrayOf(42), 123L)
        assertEquals(42f, decoded?.signalStrength ?: 0f, 0f)
        assertEquals(null, registry.decode(profile.copy(id = "another_model"), byteArrayOf(42), 123L))
    }

    @Test
    fun `only a verified model decoder may report a specific metal category`() {
        val processor = SignalProcessor()
        val verifiedProfile = com.example.core.detection.DeviceProfile(
            id = "verified_gold_profile",
            manufacturer = "Test Manufacturer",
            modelName = "Test Model",
            connectionMethod = SignalSourceType.BLUETOOTH_LE,
            verificationStatus = com.example.core.detection.VerificationStatus.VERIFIED_DEVICE_DECODER,
            protocolNotes = "Physically verified decoder fixture"
        )
        val result = processor.analyzeMetal(
            DetectionSignal(
                timestamp = 1000L,
                sourceType = SignalSourceType.BLUETOOTH_LE,
                signalStrength = 70f,
                deviceProfile = verifiedProfile,
                deviceClassification = MetalCategory.GOLD,
                deviceClassificationConfidence = 0.82f
            ),
            delta = 20f,
            threshold = 10f
        )
        assertEquals(MetalCategory.GOLD, result.category)
        assertEquals(0.82f, result.confidence, 0f)
    }


    @Test
    fun `phone signal exposes sensor-relative magnetic vector direction`() {
        val processor = SignalProcessor()
        val result = processor.process(
            DetectionSignal(
                timestamp = 1000L,
                sourceType = SignalSourceType.PHONE_MAGNETOMETER,
                signalStrength = 50f,
                magneticField = 50f,
                axisX = 0f,
                axisY = 40f,
                axisZ = 30f
            )
        )
        assertEquals(90f, result.magneticDirectionDegrees ?: -1f, 0.1f)
        assertTrue(result.magneticDirectionStrength > 0f)
    }

}
