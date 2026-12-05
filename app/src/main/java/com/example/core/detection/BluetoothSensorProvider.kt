package com.example.core.detection

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.UUID
import java.io.IOException

/**
 * BLE discovery/GATT transport with explicit Classic-device diagnostics.
 * Raw payloads are decoded only through a registered, model-specific decoder; generic BLE
 * connections never imply that a detector's proprietary target telemetry is supported.
 */
class BluetoothSensorProvider(
    private val context: Context,
    private val decoderRegistry: DetectorTelemetryDecoderRegistry = DetectorTelemetryDecoderRegistry()
) {

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _status = MutableStateFlow(
        if (adapter != null) ConnectionStatus.DISCONNECTED else ConnectionStatus.UNAVAILABLE
    )
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<ExternalHardwareDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<ExternalHardwareDevice>> = _discoveredDevices.asStateFlow()

    private val _latestSignal = MutableStateFlow<DetectionSignal?>(null)
    val latestSignal: StateFlow<DetectionSignal?> = _latestSignal.asStateFlow()

    private val _diagnosticMessage = MutableStateFlow("Bluetooth idle")
    val diagnosticMessage: StateFlow<String> = _diagnosticMessage.asStateFlow()

    val connectedSourceType: SignalSourceType?
        get() = activeConnectionType

    private var activeGatt: BluetoothGatt? = null
    private var classicSocket: BluetoothSocket? = null
    private var classicJob: Job? = null
    private var activeConnectionType: SignalSourceType? = null
    private var lastConnectedAddress: String? = null
    private var activeProfile: DeviceProfile? = null
    private var scanCallback: ScanCallback? = null

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    fun hasPermissions(): Boolean = requiredPermissions().all { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun startScan(): Boolean {
        val btAdapter = adapter
        if (btAdapter == null) {
            _status.value = ConnectionStatus.UNAVAILABLE
            _diagnosticMessage.value = "Bluetooth hardware unavailable on this device."
            return false
        }
        if (!btAdapter.isEnabled) {
            _status.value = ConnectionStatus.ERROR
            _diagnosticMessage.value = "Bluetooth is turned off. Enable Bluetooth in system settings."
            return false
        }
        if (!hasPermissions()) {
            _status.value = ConnectionStatus.PERMISSION_REQUIRED
            _diagnosticMessage.value = "Bluetooth scan/connect permission required."
            return false
        }

        val list = mutableListOf<ExternalHardwareDevice>()
        btAdapter.bondedDevices?.forEach { bonded ->
            list.add(
                ExternalHardwareDevice(
                    id = "bt_${bonded.address}",
                    name = bonded.name ?: "Paired Device (${bonded.address})",
                    addressOrPath = bonded.address,
                    sourceType = SignalSourceType.BLUETOOTH_CLASSIC,
                    isPairedOrAuthorized = true
                )
            )
        }
        _discoveredDevices.value = list.distinctBy { it.addressOrPath }

        val scanner = btAdapter.bluetoothLeScanner
        if (scanner != null) {
            stopScan()
            _status.value = ConnectionStatus.SCANNING
            _diagnosticMessage.value = "Scanning BLE & paired Bluetooth devices..."
            val cb = object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    val dev = result.device ?: return
                    val name = dev.name ?: result.scanRecord?.deviceName ?: "BLE Device ${dev.address.takeLast(5)}"
                    val item = ExternalHardwareDevice(
                        id = "ble_${dev.address}",
                        name = name,
                        addressOrPath = dev.address,
                        sourceType = SignalSourceType.BLUETOOTH_LE,
                        rssiDbm = result.rssi,
                        isPairedOrAuthorized = dev.bondState == BluetoothDevice.BOND_BONDED
                    )
                    val current = _discoveredDevices.value.toMutableList()
                    val existingIdx = current.indexOfFirst { it.addressOrPath == item.addressOrPath }
                    if (existingIdx >= 0) {
                        current[existingIdx] = item
                    } else {
                        current.add(item)
                    }
                    _discoveredDevices.value = current
                }

                override fun onScanFailed(errorCode: Int) {
                    _status.value = ConnectionStatus.ERROR
                    _diagnosticMessage.value = "BLE scan failed (code $errorCode)."
                }
            }
            scanCallback = cb
            scanner.startScan(cb)
        }
        return true
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        val cb = scanCallback ?: return
        try {
            if (hasPermissions()) {
                adapter?.bluetoothLeScanner?.stopScan(cb)
            }
        } catch (_: Exception) {
        }
        scanCallback = null
        if (_status.value == ConnectionStatus.SCANNING) {
            _status.value = ConnectionStatus.DISCONNECTED
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String, profile: DeviceProfile?, scope: CoroutineScope): Boolean {
        val btAdapter = adapter ?: return false
        if (!hasPermissions()) {
            _status.value = ConnectionStatus.PERMISSION_REQUIRED
            return false
        }
        stopScan()
        disconnect()
        val discovered = _discoveredDevices.value.firstOrNull { it.addressOrPath.equals(address, ignoreCase = true) }
        if (discovered?.sourceType == SignalSourceType.BLUETOOTH_CLASSIC) {
            return connectClassic(deviceAddress = address, profile = profile, scope = scope)
        }
        if (discovered?.sourceType != SignalSourceType.BLUETOOTH_LE) {
            _status.value = ConnectionStatus.ERROR
            _diagnosticMessage.value = "Select a discovered BLE or paired Classic Bluetooth device. Only standard SPP transport is attempted for Classic devices."
            return false
        }
        val device = try {
            btAdapter.getRemoteDevice(address)
        } catch (_: IllegalArgumentException) {
            _status.value = ConnectionStatus.ERROR
            _diagnosticMessage.value = "Invalid Bluetooth address."
            return false
        }

        lastConnectedAddress = address
        activeConnectionType = SignalSourceType.BLUETOOTH_LE
        _latestSignal.value = null
        activeProfile = profile?.takeIf { it.connectionMethod == SignalSourceType.BLUETOOTH_LE }
        _status.value = ConnectionStatus.CONNECTING
        _diagnosticMessage.value = "Connecting BLE GATT to ${device.name ?: address}. Detector data support depends on a documented model-specific protocol."

        activeGatt = device.connectGatt(context, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    _status.value = ConnectionStatus.CONNECTED
                    _diagnosticMessage.value = "Connected to ${device.name ?: address}. Discovering GATT services..."
                    gatt.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    _status.value = ConnectionStatus.DISCONNECTED
                    _diagnosticMessage.value = "Disconnected from ${device.name ?: address}."
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _diagnosticMessage.value = "Service discovery failed ($status)."
                    return
                }
                // Nordic UART is a transport, not a detector data format. Subscribe only for
                // diagnostics; do not interpret arbitrary bytes as a floating-point metal signal.
                val nusUuid = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
                val notifyChar = gatt.services
                    .firstOrNull { it.uuid == nusUuid }
                    ?.characteristics
                    ?.firstOrNull { (it.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 }

                if (notifyChar == null) {
                    _diagnosticMessage.value =
                        "BLE connected, but no supported open detector telemetry characteristic was found. Connection alone does not provide target data."
                    return
                }
                val notificationEnabled = gatt.setCharacteristicNotification(notifyChar, true)
                val cccd = notifyChar.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805F9B34FB"))
                if (!notificationEnabled || cccd == null) {
                    _diagnosticMessage.value = "BLE UART characteristic found, but notification setup is unavailable."
                    return
                }
                @Suppress("DEPRECATION")
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                val descriptorWriteStarted = gatt.writeDescriptor(cccd)
                _diagnosticMessage.value = if (descriptorWriteStarted) {
                    "BLE UART transport subscribed. Waiting for a model-specific detector decoder; raw bytes are not treated as metal IDs."
                } else {
                    "BLE UART found, but notification subscription could not be started."
                }
            }

            @Deprecated("Deprecated in API 33")
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic
            ) {
                noteRawPayload(characteristic.value)
            }

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                noteRawPayload(value)
            }
        })
        return activeGatt != null
    }

    private fun noteRawPayload(bytes: ByteArray?) {
        if (bytes == null || bytes.isEmpty()) return
        val profile = activeProfile
        val decoded = profile?.let { decoderRegistry.decode(it, bytes, System.currentTimeMillis()) }
        if (decoded != null) {
            _latestSignal.value = decoded.copy(
                timestamp = System.currentTimeMillis(),
                sourceType = SignalSourceType.BLUETOOTH_LE,
                deviceProfile = profile
            )
            _diagnosticMessage.value = "Received BLE payload and decoded it with the registered ${profile.manufacturer} / ${profile.modelName} profile."
        } else {
            _diagnosticMessage.value =
                "Received ${bytes.size} BLE bytes. No verified decoder is registered for this detector profile; signal values are not fabricated."
        }
    }

    /**
     * Bluetooth Classic SPP transport. This only opens the standard Serial Port Profile UUID;
     * it does not claim that every detector exposes SPP or that received bytes have a known format.
     * A model-specific decoder must be registered before payloads can become detection signals.
     */
    @SuppressLint("MissingPermission")
    private fun connectClassic(
        deviceAddress: String,
        profile: DeviceProfile?,
        scope: CoroutineScope
    ): Boolean {
        val btAdapter = adapter ?: return false
        if (!hasPermissions()) {
            _status.value = ConnectionStatus.PERMISSION_REQUIRED
            _diagnosticMessage.value = "Bluetooth connect permission required."
            return false
        }
        val device = try {
            btAdapter.getRemoteDevice(deviceAddress)
        } catch (_: IllegalArgumentException) {
            _status.value = ConnectionStatus.ERROR
            _diagnosticMessage.value = "Invalid Bluetooth address."
            return false
        }
        if (device.bondState != BluetoothDevice.BOND_BONDED) {
            _status.value = ConnectionStatus.PERMISSION_REQUIRED
            _diagnosticMessage.value = "Pair this Bluetooth Classic device in Android settings before connecting."
            return false
        }

        lastConnectedAddress = deviceAddress
        activeConnectionType = SignalSourceType.BLUETOOTH_CLASSIC
        activeProfile = profile?.takeIf { it.connectionMethod == SignalSourceType.BLUETOOTH_CLASSIC }
        _latestSignal.value = null
        _status.value = ConnectionStatus.CONNECTING
        _diagnosticMessage.value = "Opening standard Bluetooth SPP connection. Device-specific decoding is required for target data."

        classicJob = scope.launch(Dispatchers.IO) {
            val socket = try {
                device.createRfcommSocketToServiceRecord(
                    UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
                ).also { classicSocket = it }
            } catch (error: Exception) {
                _status.value = ConnectionStatus.ERROR
                _diagnosticMessage.value = "Could not create Bluetooth SPP socket: ${error.localizedMessage ?: "unsupported"}"
                return@launch
            }
            try {
                btAdapter.cancelDiscovery()
                socket.connect()
                _status.value = ConnectionStatus.CONNECTED
                _diagnosticMessage.value = "Bluetooth SPP connected to ${device.name ?: deviceAddress}. Waiting for supported detector telemetry."
                val input = socket.inputStream
                val buffer = ByteArray(512)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count == 0) continue
                    val payload = buffer.copyOf(count)
                    val profileForDecode = activeProfile
                    val decoded = profileForDecode?.let {
                        decoderRegistry.decode(it, payload, System.currentTimeMillis())
                    }
                    if (decoded != null) {
                        _latestSignal.value = decoded.copy(
                            timestamp = System.currentTimeMillis(),
                            sourceType = SignalSourceType.BLUETOOTH_CLASSIC,
                            deviceProfile = profileForDecode
                        )
                        _diagnosticMessage.value = "Received and decoded Bluetooth SPP telemetry for ${profileForDecode.modelName}."
                    } else {
                        _diagnosticMessage.value = "Received $count Bluetooth SPP bytes. No verified decoder is registered for this exact model; no metal result is inferred."
                    }
                }
                _status.value = ConnectionStatus.DISCONNECTED
                _diagnosticMessage.value = "Bluetooth SPP stream closed by the device."
            } catch (error: SecurityException) {
                _status.value = ConnectionStatus.PERMISSION_REQUIRED
                _diagnosticMessage.value = "Bluetooth permission was revoked."
            } catch (error: IOException) {
                if (classicJob?.isCancelled == true) {
                    _status.value = ConnectionStatus.DISCONNECTED
                    _diagnosticMessage.value = "Bluetooth SPP disconnected."
                } else {
                    _status.value = ConnectionStatus.ERROR
                    _diagnosticMessage.value = "Bluetooth SPP connection failed: ${error.localizedMessage ?: "I/O error"}. Confirm the device supports standard SPP."
                }
            } catch (error: Exception) {
                _status.value = ConnectionStatus.ERROR
                _diagnosticMessage.value = "Bluetooth SPP error: ${error.localizedMessage ?: "Unknown error"}"
            } finally {
                try { socket.close() } catch (_: Exception) { }
                if (classicSocket === socket) classicSocket = null
            }
        }
        return true
    }

    fun attemptReconnect(scope: CoroutineScope): Boolean {
        val addr = lastConnectedAddress ?: return false
        return connectToDevice(addr, activeProfile, scope)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        classicJob?.cancel()
        classicJob = null
        try { classicSocket?.close() } catch (_: Exception) { }
        classicSocket = null
        activeConnectionType = null
        try {
            if (hasPermissions()) {
                activeGatt?.disconnect()
                activeGatt?.close()
            }
        } catch (_: Exception) {
        }
        activeGatt = null
        if (_status.value == ConnectionStatus.CONNECTED || _status.value == ConnectionStatus.CONNECTING) {
            _status.value = ConnectionStatus.DISCONNECTED
        }
    }
}
