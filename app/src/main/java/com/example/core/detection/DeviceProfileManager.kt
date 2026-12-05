package com.example.core.detection

/**
 * Provides documented default manufacturer reference profiles and validates custom profiles
 * without modifying the core DetectionEngine.
 * Strictly avoids fabricating proprietary manufacturer protocols or claiming unverified hardware support.
 */
object DeviceProfileDefaults {

    fun builtInProfiles(): List<DeviceProfile> = listOf(
        DeviceProfile(
            id = "nokta_simplex_audio",
            manufacturer = "Nokta",
            modelName = "Simplex / Legend (Audio Output Adapter)",
            connectionMethod = SignalSourceType.AUDIO_INPUT,
            verificationStatus = VerificationStatus.AWAITING_HARDWARE_VERIFICATION,
            protocolNotes = "Potential audio-input path only when the detector provides a compatible audio output and the phone exposes a real external audio input. Not hardware-tested; no proprietary telemetry decoder.",
            supportsFrequency = true
        ),
        DeviceProfile(
            id = "minelab_equinox_audio",
            manufacturer = "Minelab",
            modelName = "Equinox / X-Terra Series (Audio Adapter)",
            connectionMethod = SignalSourceType.AUDIO_INPUT,
            verificationStatus = VerificationStatus.AWAITING_HARDWARE_VERIFICATION,
            protocolNotes = "Candidate wired-audio integration only with a compatible active audio-input interface. Not hardware-tested; no Multi-IQ or proprietary BLE decoding is claimed.",
            supportsFrequency = true
        ),
        DeviceProfile(
            id = "garrett_ace_apex_audio",
            manufacturer = "Garrett",
            modelName = "ACE / AT Pro / Apex (Audio Input)",
            connectionMethod = SignalSourceType.AUDIO_INPUT,
            verificationStatus = VerificationStatus.AWAITING_HARDWARE_VERIFICATION,
            protocolNotes = "Candidate audio-output integration only with a compatible external audio-input interface. Not hardware-tested; Z-Lynk proprietary radio is not decoded.",
            supportsFrequency = true
        ),
        DeviceProfile(
            id = "xp_deus_ii_bt_pending",
            manufacturer = "XP",
            modelName = "DEUS II / ORX (Audio / BLE Pending)",
            connectionMethod = SignalSourceType.BLUETOOTH_LE,
            verificationStatus = VerificationStatus.AWAITING_HARDWARE_VERIFICATION,
            protocolNotes = "XP wireless audio/telemetry uses proprietary link; requires physical unit verification or wired WS audio adapter."
        ),
        DeviceProfile(
            id = "quest_x10_usb_audio",
            manufacturer = "Quest",
            modelName = "Q30 / X10 Pro (USB / Audio)",
            connectionMethod = SignalSourceType.USB_HOST,
            verificationStatus = VerificationStatus.AWAITING_HARDWARE_VERIFICATION,
            protocolNotes = "USB port on Quest units is primarily firmware/charging; audio output capture via adapter recommended unless USB Audio Class is exposed."
        ),
        DeviceProfile(
            id = "fisher_f75_audio",
            manufacturer = "Fisher",
            modelName = "F75 / F44 (Analog Audio Adapter)",
            connectionMethod = SignalSourceType.AUDIO_INPUT,
            verificationStatus = VerificationStatus.AWAITING_HARDWARE_VERIFICATION,
            protocolNotes = "Potential audio-input path using a suitable impedance-matched capture interface. Not hardware-tested; confirm the exact detector output and phone input adapter.",
            supportsFrequency = true
        ),
        DeviceProfile(
            id = "teknetics_t2_audio",
            manufacturer = "Teknetics",
            modelName = "T2 / G2+ (Analog Audio Adapter)",
            connectionMethod = SignalSourceType.AUDIO_INPUT,
            verificationStatus = VerificationStatus.AWAITING_HARDWARE_VERIFICATION,
            protocolNotes = "Potential audio capture path for VCO or multi-tone output through a compatible external input. Not hardware-tested; tone analysis is not metal identification.",
            supportsFrequency = true
        )
    )
}

class DeviceProfileManager {
    fun filterByMethod(profiles: List<DeviceProfile>, method: SignalSourceType?): List<DeviceProfile> {
        return if (method == null) profiles else profiles.filter { it.connectionMethod == method }
    }
}
