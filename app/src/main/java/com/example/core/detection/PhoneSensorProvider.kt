package com.example.core.detection

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

class PhoneSensorProvider(context: Context) {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val magnetometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _isAvailable = MutableStateFlow(magnetometer != null)
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    private val _sensorName = MutableStateFlow(magnetometer?.name ?: "Unavailable")
    val sensorName: StateFlow<String> = _sensorName.asStateFlow()

    private val _latestSignal = MutableStateFlow<DetectionSignal?>(null)
    val latestSignal: StateFlow<DetectionSignal?> = _latestSignal.asStateFlow()

    private val _status = MutableStateFlow(
        if (magnetometer != null) ConnectionStatus.DISCONNECTED else ConnectionStatus.UNAVAILABLE
    )
    val status: StateFlow<ConnectionStatus> = _status.asStateFlow()

    private var listener: SensorEventListener? = null
    private var sampleCount = 0L
    private var startTimeMs = 0L

    fun start(): Boolean {
        val mgr = sensorManager
        val sensor = magnetometer
        if (mgr == null || sensor == null) {
            _isAvailable.value = false
            _status.value = ConnectionStatus.UNAVAILABLE
            return false
        }
        stop()
        _latestSignal.value = null
        sampleCount = 0L
        startTimeMs = System.currentTimeMillis()
        val eventListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD && event.values.size >= 3) {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    val magnitude = sqrt(x * x + y * y + z * z)
                    sampleCount++
                    val accuracyConfidence = when (event.accuracy) {
                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> 0.95f
                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> 0.75f
                        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> 0.45f
                        else -> 0.25f
                    }
                    _latestSignal.value = DetectionSignal(
                        timestamp = System.currentTimeMillis(),
                        sourceType = SignalSourceType.PHONE_MAGNETOMETER,
                        signalStrength = magnitude,
                        magneticField = magnitude,
                        axisX = x,
                        axisY = y,
                        axisZ = z,
                        confidence = accuracyConfidence
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val registered = mgr.registerListener(eventListener, sensor, SensorManager.SENSOR_DELAY_UI)
        if (registered) {
            listener = eventListener
            _status.value = ConnectionStatus.CONNECTED
        } else {
            _status.value = ConnectionStatus.ERROR
        }
        return registered
    }

    fun stop() {
        listener?.let { sensorManager?.unregisterListener(it) }
        listener = null
        if (magnetometer != null) {
            _status.value = ConnectionStatus.DISCONNECTED
        }
    }

    fun currentSampleRateHz(): Float {
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs).coerceAtLeast(1000L)) / 1000f
        return sampleCount / elapsedSec
    }
}
