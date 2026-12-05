package com.example.core.detection

import java.util.concurrent.ConcurrentHashMap

/**
 * Extension point for verified, model-specific detector protocols.
 * A transport (BLE UART, USB, or audio) is not itself a data format. Only a decoder
 * registered for an exact profile may turn vendor payload bytes into detector telemetry.
 */
fun interface DetectorTelemetryDecoder {
    fun decode(payload: ByteArray, timestamp: Long, profile: DeviceProfile): DetectionSignal?
}

class DetectorTelemetryDecoderRegistry {
    private val decoders = ConcurrentHashMap<String, DetectorTelemetryDecoder>()

    fun register(profileId: String, decoder: DetectorTelemetryDecoder) {
        require(profileId.isNotBlank()) { "profileId must not be blank" }
        decoders[profileId] = decoder
    }

    fun unregister(profileId: String) {
        decoders.remove(profileId)
    }

    fun decode(profile: DeviceProfile, payload: ByteArray, timestamp: Long): DetectionSignal? {
        if (payload.isEmpty()) return null
        return decoders[profile.id]?.decode(payload, timestamp, profile)
    }

    fun hasDecoder(profileId: String): Boolean = decoders.containsKey(profileId)
}
