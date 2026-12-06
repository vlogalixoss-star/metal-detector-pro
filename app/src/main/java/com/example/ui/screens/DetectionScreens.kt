package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.detection.AlertTier
import com.example.core.detection.CalibrationState
import com.example.core.detection.DeviceProfile
import com.example.core.detection.ProcessedSignal
import com.example.core.detection.SignalSourceType
import com.example.ui.components.CircularMagneticGauge
import com.example.ui.components.GlassCard
import com.example.ui.components.LiveWaveformChart
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PhoneDetectionScreen(
    magnetometerAvailable: Boolean,
    isDetecting: Boolean,
    isCalibrating: Boolean,
    processedSignal: ProcessedSignal?,
    waveformHistory: List<ProcessedSignal>,
    calibration: CalibrationState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onCalibrate: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onSwitchToExternal: () -> Unit,
    onOpenAnalysis: () -> Unit
) {
    var showSensitivityBar by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!magnetometerAvailable) {
            item {
                GlassCard(
                    accentColor = GoldAccent,
                    elevated = true,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = GoldAccent)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.label_magnetometer_unavailable),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                        Button(
                            onClick = onSwitchToExternal,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("fallback_external_button")
                        ) {
                            Text(stringResource(R.string.label_switch_external))
                        }
                    }
                }
            }
        }

        item {
            val currentVal = processedSignal?.smoothedValue ?: calibration.baseline
            val peakVal = processedSignal?.sessionPeak ?: 0f
            val statusText = when {
                isCalibrating -> stringResource(R.string.label_status_calibrating)
                !isDetecting -> stringResource(R.string.label_status_standby)
                processedSignal?.isAlertActive == true -> stringResource(R.string.label_status_anomaly)
                else -> stringResource(R.string.label_status_scanning)
            }
            CircularMagneticGauge(
                currentValue = currentVal,
                peakValue = peakVal,
                unitLabel = "µT",
                peakLabel = stringResource(R.string.label_peak),
                statusLabel = statusText,
                normalizedIntensity = processedSignal?.normalizedIntensity ?: 0f,
                alertTier = processedSignal?.alertTier ?: AlertTier.NONE,
                isDetecting = isDetecting,
                gaugeSize = 220.dp
            )
        }

        item {
            val direction = processedSignal?.magneticDirectionDegrees
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = ElectricCyan.copy(alpha = 0.55f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Canvas(modifier = Modifier.size(76.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension * 0.34f
                        drawCircle(color = TextSecondary.copy(alpha = 0.35f), radius = radius, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
                        if (direction != null && isDetecting) {
                            rotate(degrees = direction + 90f, pivot = center) {
                                val tip = Offset(center.x, center.y - radius)
                                drawLine(ElectricCyan, center, tip, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(ElectricCyan, tip, Offset(tip.x - 8.dp.toPx(), tip.y + 12.dp.toPx()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(ElectricCyan, tip, Offset(tip.x + 8.dp.toPx(), tip.y + 12.dp.toPx()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                            }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.label_magnetic_direction), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(
                            text = if (direction != null && isDetecting) stringResource(R.string.label_direction_relative, direction.toInt()) else stringResource(R.string.label_direction_start),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            stringResource(R.string.label_direction_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        if (processedSignal?.magneticInterference == true) {
            item {
                GlassCard(accentColor = AlertCrimson, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = AlertCrimson)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.label_magnetic_interference),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Control bar: START / STOP / CALIBRATE / SENSITIVITY
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = if (isDetecting) onStop else onStart,
                        enabled = magnetometerAvailable,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDetecting) AlertCrimson else ElectricCyan,
                            contentColor = if (isDetecting) TextPrimary else DeepBlack
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag(if (isDetecting) "phone_stop_button" else "phone_start_button")
                    ) {
                        Icon(
                            imageVector = if (isDetecting) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (isDetecting) stringResource(R.string.action_stop)
                            else stringResource(R.string.action_start)
                        )
                    }

                    OutlinedButton(
                        onClick = onCalibrate,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("phone_calibrate_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = GoldAccent)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.action_calibrate))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSensitivityBar = !showSensitivityBar },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("phone_sensitivity_button")
                    ) {
                        Text("${stringResource(R.string.action_sensitivity)}: ${(calibration.sensitivity * 100).toInt()}%")
                    }
                    OutlinedButton(
                        onClick = onOpenAnalysis,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("phone_analysis_button")
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.screen_metal_analysis), maxLines = 1)
                    }
                }
            }
        }

        if (showSensitivityBar) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = "${stringResource(R.string.action_sensitivity)}: ${(calibration.sensitivity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = calibration.sensitivity,
                            onValueChange = onSensitivityChange,
                            valueRange = 0.1f..1.0f,
                            modifier = Modifier.testTag("phone_sensitivity_slider")
                        )
                    }
                }
            }
        }

        item {
            TelemetryMetricsRow(
                baseline = processedSignal?.baseline ?: calibration.baseline,
                noiseFloor = processedSignal?.noiseFloor ?: calibration.noiseFloor,
                snrDb = processedSignal?.snrDb ?: 0f
            )
        }

        item {
            LiveWaveformChart(
                history = waveformHistory,
                title = stringResource(R.string.label_live_waveform),
                showAxes = true
            )
        }
    }
}

@Composable
fun ExternalDeviceDetectionScreen(
    isDetecting: Boolean,
    activeSource: SignalSourceType,
    selectedProfile: DeviceProfile?,
    processedSignal: ProcessedSignal?,
    waveformHistory: List<ProcessedSignal>,
    calibration: CalibrationState,
    audioDiagnostic: String,
    onStartAudio: () -> Unit,
    onStop: () -> Unit,
    onCalibrate: () -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onOpenConnections: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenAnalysis: () -> Unit
) {
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf(SignalSourceType.AUDIO_INPUT) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onStartAudio()
        } else {
            permissionDeniedNote = true
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    SignalSourceType.AUDIO_INPUT to "Audio",
                    SignalSourceType.USB_HOST to "USB",
                    SignalSourceType.BLUETOOTH_LE to "Bluetooth"
                ).forEach { (src, label) ->
                    FilterChip(
                        selected = selectedMode == src,
                        onClick = { selectedMode = src },
                        label = { Text(label) },
                        modifier = Modifier.testTag("external_mode_chip_${src.name.lowercase()}")
                    )
                }
            }
        }

        item {
            GlassCard(accentColor = NeonBlue.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedProfile?.let { "${it.manufacturer} • ${it.modelName}" }
                                ?: "Generic External Detector",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = audioDiagnostic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenProfiles,
                        modifier = Modifier.testTag("external_choose_profile_button")
                    ) {
                        Text("Profile")
                    }
                }
            }
        }

        if (permissionDeniedNote) {
            item {
                GlassCard(accentColor = GoldAccent, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Microphone / Audio input permission was denied. Enable RECORD_AUDIO to analyze external detector audio adapters.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GoldAccent
                    )
                }
            }
        }

        item {
            val metricValue = processedSignal?.smoothedValue ?: 0f
            val unit = if (activeSource == SignalSourceType.AUDIO_INPUT || selectedMode == SignalSourceType.AUDIO_INPUT) "dB%" else "SIG"
            CircularMagneticGauge(
                currentValue = metricValue,
                peakValue = processedSignal?.sessionPeak ?: 0f,
                unitLabel = unit,
                peakLabel = stringResource(R.string.label_peak),
                statusLabel = if (isDetecting) stringResource(R.string.label_status_scanning)
                else stringResource(R.string.label_status_standby),
                normalizedIntensity = processedSignal?.normalizedIntensity ?: 0f,
                alertTier = processedSignal?.alertTier ?: AlertTier.NONE,
                isDetecting = isDetecting,
                gaugeSize = 220.dp
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isDetecting) {
                            onStop()
                        } else if (selectedMode == SignalSourceType.AUDIO_INPUT) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartAudio()
                            else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            onOpenConnections()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDetecting) AlertCrimson else ElectricCyan,
                        contentColor = if (isDetecting) TextPrimary else DeepBlack
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("external_start_stop_button")
                ) {
                    Text(
                        text = when {
                            isDetecting -> stringResource(R.string.action_stop)
                            selectedMode == SignalSourceType.AUDIO_INPUT -> stringResource(R.string.action_start)
                            else -> stringResource(R.string.screen_device_connection)
                        }
                    )
                }
                OutlinedButton(
                    onClick = onCalibrate,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("external_calibrate_button")
                ) {
                    Text(stringResource(R.string.action_calibrate))
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${stringResource(R.string.action_sensitivity)}: ${(calibration.sensitivity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge
                        )
                        processedSignal?.rawSignal?.frequency?.let { hz ->
                            Text(
                                text = "${hz.toInt()} Hz",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                        }
                    }
                    Slider(
                        value = calibration.sensitivity,
                        onValueChange = onSensitivityChange,
                        valueRange = 0.1f..1.0f
                    )
                    OutlinedButton(
                        onClick = onOpenAnalysis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("external_analysis_button")
                    ) {
                        Text(stringResource(R.string.screen_metal_analysis))
                    }
                }
            }
        }

        item {
            LiveWaveformChart(
                history = waveformHistory,
                title = stringResource(R.string.label_audio_waveform),
                showAxes = false
            )
        }
    }
}

@Composable
private fun TelemetryMetricsRow(
    baseline: Float,
    noiseFloor: Float,
    snrDb: Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassCard(modifier = Modifier.weight(1f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.label_baseline), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(String.format("%.1f", baseline), style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
            }
        }
        GlassCard(modifier = Modifier.weight(1f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.label_noise_floor), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(String.format("%.1f", noiseFloor), style = MaterialTheme.typography.titleLarge, color = GoldAccent)
            }
        }
        GlassCard(modifier = Modifier.weight(1f)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.label_snr), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("${snrDb.toInt()} dB", style = MaterialTheme.typography.titleLarge, color = NeonBlue)
            }
        }
    }
}
