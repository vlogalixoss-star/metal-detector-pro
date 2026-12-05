package com.example.core.detection

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Captures an actual external audio INPUT routed by Android.
 * It deliberately excludes the phone's built-in microphone: ambient room sound is not
 * evidence that a metal detector is connected. A headphone output requires a compatible
 * USB/TRRS input interface; a passive output-only cable cannot be captured by AudioRecord.
 */
class AudioInputProvider(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val _status = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()
    private val _detectedInputDevices = MutableStateFlow<List<ExternalHardwareDevice>>(emptyList())
    val detectedInputDevices: StateFlow<List<ExternalHardwareDevice>> = _detectedInputDevices.asStateFlow()
    private val _latestSignal = MutableStateFlow<DetectionSignal?>(null)
    val latestSignal: StateFlow<DetectionSignal?> = _latestSignal.asStateFlow()
    private val _diagnosticNote = MutableStateFlow("Idle")
    val diagnosticNote: StateFlow<String> = _diagnosticNote.asStateFlow()

    private var recordJob: Job? = null
    private var audioRecord: AudioRecord? = null

    fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun isExternalInputType(type: Int): Boolean = when (type) {
        AudioDeviceInfo.TYPE_USB_DEVICE,
        AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_LINE_ANALOG,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
        else -> false
    }

    fun inspectAudioDevices(): List<ExternalHardwareDevice> {
        val manager = audioManager ?: return emptyList()
        val devices = mutableListOf<ExternalHardwareDevice>()
        manager.getDevices(AudioManager.GET_DEVICES_INPUTS).forEach { info ->
            val external = isExternalInputType(info.type)
            val label = when (info.type) {
                AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> "USB audio input"
                AudioDeviceInfo.TYPE_WIRED_HEADSET -> "3.5mm TRRS microphone input"
                AudioDeviceInfo.TYPE_LINE_ANALOG -> "Analog line input"
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth audio input"
                AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Built-in microphone (not an external detector input)"
                else -> "Audio input (${info.type})"
            }
            devices += ExternalHardwareDevice(
                id = "audio_in_${info.id}",
                name = "${info.productName} ($label)",
                addressOrPath = "AudioDevice#${info.id}",
                sourceType = SignalSourceType.AUDIO_INPUT,
                isPairedOrAuthorized = true,
                supportsAudioInput = external,
                isOutputOnlyWarning = false
            )
        }
        manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES }
            .forEach { info ->
                devices += ExternalHardwareDevice(
                    id = "audio_out_only_${info.id}",
                    name = "${info.productName} (headphone output only)",
                    addressOrPath = "AudioOut#${info.id}",
                    sourceType = SignalSourceType.AUDIO_INPUT,
                    isPairedOrAuthorized = false,
                    supportsAudioInput = false,
                    isOutputOnlyWarning = true
                )
            }
        _detectedInputDevices.value = devices
        return devices
    }

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope, activeProfile: DeviceProfile?): Boolean {
        if (!hasRecordPermission()) {
            _status.value = ConnectionStatus.PERMISSION_REQUIRED
            _diagnosticNote.value = "Microphone permission is required to capture an external detector's audio output."
            return false
        }
        val manager = audioManager
        // Prefer a wired USB/line input over Bluetooth SCO when several inputs are exposed.
        val externalInput = manager?.getDevices(AudioManager.GET_DEVICES_INPUTS)
            ?.filter { isExternalInputType(it.type) }
            ?.sortedBy { device ->
                when (device.type) {
                    AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> 0
                    AudioDeviceInfo.TYPE_LINE_ANALOG -> 1
                    AudioDeviceInfo.TYPE_WIRED_HEADSET -> 2
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> 3
                    else -> 4
                }
            }
            ?.firstOrNull()
        if (externalInput == null) {
            inspectAudioDevices()
            _status.value = ConnectionStatus.UNAVAILABLE
            _diagnosticNote.value = "No external audio input detected. Connect a compatible USB audio input or TRRS adapter. A headphone output alone cannot be captured."
            return false
        }

        stop()
        _latestSignal.value = null
        val supportedRateAndBuffer = listOf(48_000, 44_100, 22_050)
            .asSequence()
            .map { rate ->
                rate to AudioRecord.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
            }
            .firstOrNull { (_, size) -> size > 0 }
        if (supportedRateAndBuffer == null) {
            _status.value = ConnectionStatus.ERROR
            _diagnosticNote.value = "This Android audio device does not expose a supported PCM input sample rate."
            return false
        }
        val (sampleRate, minBuffer) = supportedRateAndBuffer

        return try {
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(minBuffer * 2, 4096)
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                _status.value = ConnectionStatus.ERROR
                _diagnosticNote.value = "Audio input could not be initialized. Check the adapter and Android audio routing."
                return false
            }
            if (!recorder.setPreferredDevice(externalInput)) {
                recorder.release()
                _status.value = ConnectionStatus.ERROR
                _diagnosticNote.value = "Android rejected the selected external audio input route."
                return false
            }
            recorder.startRecording()
            if (recorder.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                recorder.release()
                _status.value = ConnectionStatus.ERROR
                _diagnosticNote.value = "External audio input did not enter recording state."
                return false
            }
            audioRecord = recorder
            _status.value = ConnectionStatus.CONNECTED
            _diagnosticNote.value = "Capturing routed external input: ${externalInput.productName} at ${sampleRate}Hz. Audio amplitude/tone estimates only; metal identity requires verified detector telemetry."

            recordJob = scope.launch(Dispatchers.IO) {
                val buffer = ShortArray(1024)
                while (isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        var sumSquares = 0.0
                        var crossings = 0
                        var previousPositive = buffer[0] >= 0
                        for (i in 0 until read) {
                            val sample = buffer[i].toDouble()
                            sumSquares += sample * sample
                            val positive = buffer[i] >= 0
                            if (positive != previousPositive) crossings++
                            previousPositive = positive
                        }
                        val rms = sqrt(sumSquares / read)
                        val dbFs = if (rms > 1.0) 20.0 * log10(rms / 32768.0) else -96.0
                        val level = ((dbFs + 96.0) * (100.0 / 96.0)).toFloat().coerceIn(0f, 100f)
                        val estimatedFrequency = if (crossings > 0) {
                            (crossings * sampleRate / (2f * read)).coerceAtMost(sampleRate / 2f)
                        } else null
                        _latestSignal.value = DetectionSignal(
                            timestamp = System.currentTimeMillis(),
                            sourceType = SignalSourceType.AUDIO_INPUT,
                            signalStrength = level,
                            frequency = estimatedFrequency,
                            audioLevel = level,
                            confidence = if (level > 8f) 0.35f else 0.1f,
                            deviceProfile = activeProfile
                        )
                    } else if (read == AudioRecord.ERROR_DEAD_OBJECT || read == AudioRecord.ERROR_INVALID_OPERATION) {
                        _status.value = ConnectionStatus.ERROR
                        _diagnosticNote.value = "External audio route was lost. Reconnect the adapter and try again."
                        break
                    } else {
                        delay(10)
                    }
                }
            }
            true
        } catch (error: SecurityException) {
            _status.value = ConnectionStatus.PERMISSION_REQUIRED
            _diagnosticNote.value = "Audio permission is missing."
            false
        } catch (error: Exception) {
            _status.value = ConnectionStatus.ERROR
            _diagnosticNote.value = "Audio input error: ${error.localizedMessage ?: "Unknown error"}"
            false
        }
    }

    fun stop() {
        recordJob?.cancel()
        recordJob = null
        try { audioRecord?.stop() } catch (_: Exception) { }
        try { audioRecord?.release() } catch (_: Exception) { }
        audioRecord = null
        if (_status.value == ConnectionStatus.CONNECTED) _status.value = ConnectionStatus.DISCONNECTED
    }
}
