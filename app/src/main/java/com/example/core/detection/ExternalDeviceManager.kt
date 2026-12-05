package com.example.core.detection

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ConnectionDiagnostics {
    private val _reports = MutableStateFlow<Map<SignalSourceType, ConnectionDiagnosticReport>>(emptyMap())
    val reports: StateFlow<Map<SignalSourceType, ConnectionDiagnosticReport>> = _reports.asStateFlow()

    fun record(report: ConnectionDiagnosticReport) {
        val updated = _reports.value.toMutableMap()
        updated[report.sourceType] = report
        _reports.value = updated
    }
}

class ExternalDeviceManager(context: Context) {
    val telemetryDecoders = DetectorTelemetryDecoderRegistry()
    val audioProvider = AudioInputProvider(context)
    val usbProvider = UsbSensorProvider(context)
    val bluetoothProvider = BluetoothSensorProvider(context, telemetryDecoders)
    val diagnostics = ConnectionDiagnostics()

    fun refreshAllDiscovery(): List<ExternalHardwareDevice> {
        val audio = audioProvider.inspectAudioDevices()
        val usb = usbProvider.scanDevices()
        val bt = bluetoothProvider.discoveredDevices.value
        diagnostics.record(
            ConnectionDiagnosticReport(
                sourceType = SignalSourceType.AUDIO_INPUT,
                status = audioProvider.status.value,
                deviceName = audio.firstOrNull { it.supportsAudioInput }?.name,
                sampleRateHz = 0f,
                signalQuality = 0f,
                detailMessage = audioProvider.diagnosticNote.value
            )
        )
        diagnostics.record(
            ConnectionDiagnosticReport(
                sourceType = SignalSourceType.USB_HOST,
                status = usbProvider.status.value,
                deviceName = usb.firstOrNull()?.name,
                sampleRateHz = 0f,
                signalQuality = 0f,
                detailMessage = usbProvider.diagnosticMessage.value
            )
        )
        diagnostics.record(
            ConnectionDiagnosticReport(
                sourceType = SignalSourceType.BLUETOOTH_LE,
                status = bluetoothProvider.status.value,
                deviceName = bt.firstOrNull { it.sourceType == SignalSourceType.BLUETOOTH_LE }?.name,
                sampleRateHz = 0f,
                signalQuality = 0f,
                detailMessage = bluetoothProvider.diagnosticMessage.value
            )
        )
        return audio + usb + bt
    }

    fun startAudio(scope: CoroutineScope, profile: DeviceProfile?): Boolean {
        val ok = audioProvider.start(scope, profile)
        diagnostics.record(
            ConnectionDiagnosticReport(
                sourceType = SignalSourceType.AUDIO_INPUT,
                status = audioProvider.status.value,
                deviceName = profile?.modelName ?: "Audio Input",
                sampleRateHz = if (ok) 44100f else 0f,
                signalQuality = if (ok) 0.35f else 0f,
                detailMessage = audioProvider.diagnosticNote.value
            )
        )
        return ok
    }

    fun stopAll() {
        audioProvider.stop()
        usbProvider.disconnect()
        bluetoothProvider.stopScan()
        bluetoothProvider.disconnect()
    }
}
