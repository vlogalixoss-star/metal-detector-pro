package com.example.core.detection

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * USB Host discovery & protocol diagnostics provider.
 * Detects connected USB devices, inspects USB Audio Class / CDC interfaces,
 * requests UsbManager permission, and reports transparent protocol compatibility status.
 */
class UsbSensorProvider(private val context: Context) {

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
    private val hasUsbHostFeature =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)

    private val _status = MutableStateFlow(
        if (hasUsbHostFeature && usbManager != null) ConnectionStatus.DISCONNECTED else ConnectionStatus.UNAVAILABLE
    )
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<ExternalHardwareDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<ExternalHardwareDevice>> = _discoveredDevices.asStateFlow()

    private val _diagnosticMessage = MutableStateFlow("Ready to scan USB Host devices")
    val diagnosticMessage: StateFlow<String> = _diagnosticMessage.asStateFlow()

    private var activeUsbDevice: UsbDevice? = null
    private val permissionAction = "${context.packageName}.USB_PERMISSION"
    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(receiverContext: Context?, intent: Intent?) {
            if (intent?.action != permissionAction) return
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            if (granted) {
                _status.value = ConnectionStatus.DISCONNECTED
                _diagnosticMessage.value = "USB permission granted. Select Connect again to validate the device interface."
            } else {
                _status.value = ConnectionStatus.ERROR
                _diagnosticMessage.value = "USB permission was denied by Android."
            }
        }
    }

    init {
        ContextCompat.registerReceiver(
            context.applicationContext,
            permissionReceiver,
            IntentFilter(permissionAction),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    fun scanDevices(): List<ExternalHardwareDevice> {
        val mgr = usbManager
        if (!hasUsbHostFeature || mgr == null) {
            _status.value = ConnectionStatus.UNAVAILABLE
            _diagnosticMessage.value = "USB Host mode is not supported on this Android device."
            _discoveredDevices.value = emptyList()
            return emptyList()
        }
        val list = mgr.deviceList.values.map { dev ->
            val hasAudioInterface = (0 until dev.interfaceCount).any { idx ->
                dev.getInterface(idx).interfaceClass == UsbConstants.USB_CLASS_AUDIO
            }
            ExternalHardwareDevice(
                id = "usb_${dev.vendorId}_${dev.productId}_${dev.deviceId}",
                name = dev.productName ?: "USB Device (${dev.vendorId}:${dev.productId})",
                addressOrPath = dev.deviceName,
                sourceType = SignalSourceType.USB_HOST,
                isPairedOrAuthorized = mgr.hasPermission(dev),
                supportsAudioInput = hasAudioInterface,
                vendorId = dev.vendorId,
                productId = dev.productId
            )
        }
        _discoveredDevices.value = list
        _diagnosticMessage.value = if (list.isEmpty()) {
            "No USB devices connected. Attach an OTG detector interface or USB-C audio adapter."
        } else {
            "Detected ${list.size} USB device(s)."
        }
        return list
    }

    fun connect(deviceId: String, profile: DeviceProfile?): ConnectionDiagnosticReport {
        val mgr = usbManager
        if (!hasUsbHostFeature || mgr == null) {
            _status.value = ConnectionStatus.UNAVAILABLE
            return ConnectionDiagnosticReport(
                sourceType = SignalSourceType.USB_HOST,
                status = ConnectionStatus.UNAVAILABLE,
                deviceName = null,
                sampleRateHz = 0f,
                signalQuality = 0f,
                detailMessage = "USB Host API unavailable on this hardware."
            )
        }

        val target = mgr.deviceList.values.firstOrNull {
            "usb_${it.vendorId}_${it.productId}_${it.deviceId}" == deviceId
        }
        if (target == null) {
            _status.value = ConnectionStatus.ERROR
            return ConnectionDiagnosticReport(
                sourceType = SignalSourceType.USB_HOST,
                status = ConnectionStatus.ERROR,
                deviceName = null,
                sampleRateHz = 0f,
                signalQuality = 0f,
                detailMessage = "Selected USB device is no longer attached."
            )
        }

        if (!mgr.hasPermission(target)) {
            val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val permissionIntent = PendingIntent.getBroadcast(
                context,
                target.deviceId,
                Intent(permissionAction).setPackage(context.packageName),
                pendingIntentFlags
            )
            mgr.requestPermission(target, permissionIntent)
            _status.value = ConnectionStatus.PERMISSION_REQUIRED
            _diagnosticMessage.value = "Awaiting Android USB Host permission dialog..."
            return ConnectionDiagnosticReport(
                sourceType = SignalSourceType.USB_HOST,
                status = ConnectionStatus.PERMISSION_REQUIRED,
                deviceName = target.productName ?: target.deviceName,
                sampleRateHz = 0f,
                signalQuality = 0f,
                detailMessage = "USB permission requested from system."
            )
        }

        val hasAudioClass = (0 until target.interfaceCount).any { idx ->
            target.getInterface(idx).interfaceClass == UsbConstants.USB_CLASS_AUDIO
        }

        return if (hasAudioClass) {
            activeUsbDevice = target
            _status.value = ConnectionStatus.CONNECTED
            _diagnosticMessage.value = "USB Audio Class device authorized. Android must expose it as an external audio input before live capture can start; no detector target data is decoded by USB enumeration alone."
            ConnectionDiagnosticReport(
                sourceType = SignalSourceType.USB_HOST,
                status = ConnectionStatus.CONNECTED,
                deviceName = target.productName ?: target.deviceName,
                sampleRateHz = 0f,
                signalQuality = 0f,
                detailMessage = "USB Audio Class interface recognized. Switch to Audio Input and verify Android exposes a routed input. Vendor target telemetry is not decoded."
            )
        } else {
            // Do NOT fabricate proprietary manufacturer USB protocols
            val connection = mgr.openDevice(target)
            if (connection == null) {
                _status.value = ConnectionStatus.ERROR
                ConnectionDiagnosticReport(
                    sourceType = SignalSourceType.USB_HOST,
                    status = ConnectionStatus.ERROR,
                    deviceName = target.productName ?: target.deviceName,
                    sampleRateHz = 0f,
                    signalQuality = 0f,
                    detailMessage = "Could not open USB endpoint.",
                    errorDetail = "UsbManager.openDevice returned null"
                )
            } else {
                connection.close()
                _status.value = ConnectionStatus.ERROR
                val msg = "USB device connected (${target.vendorId}:${target.productId}), " +
                    "but no standard USB Audio Class or documented open detector telemetry protocol was exposed."
                _diagnosticMessage.value = msg
                ConnectionDiagnosticReport(
                    sourceType = SignalSourceType.USB_HOST,
                    status = ConnectionStatus.ERROR,
                    deviceName = target.productName ?: target.deviceName,
                    sampleRateHz = 0f,
                    signalQuality = 0f,
                    detailMessage = msg,
                    errorDetail = "Proprietary/undocumented USB protocol — use Audio Output Adapter instead."
                )
            }
        }
    }

    fun disconnect() {
        activeUsbDevice = null
        if (_status.value != ConnectionStatus.UNAVAILABLE) {
            _status.value = ConnectionStatus.DISCONNECTED
        }
    }
}
