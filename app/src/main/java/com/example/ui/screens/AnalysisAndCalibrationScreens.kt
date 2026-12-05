package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.detection.CalibrationState
import com.example.core.detection.MetalCategory
import com.example.core.detection.ProcessedSignal
import com.example.core.detection.SignalSourceType
import com.example.ui.components.GlassCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.TextSecondary
import java.text.DateFormat
import java.util.Date

@Composable
fun MetalAnalysisScreen(
    processedSignal: ProcessedSignal?,
    activeSource: SignalSourceType,
    extendedSpectrumUnlocked: Boolean
) {
    val analysis = processedSignal?.metalAnalysis
    val category = analysis?.category ?: MetalCategory.UNKNOWN_TARGET
    val confidence = analysis?.confidence ?: 0f

    val categoryLabel = when (category) {
        MetalCategory.GOLD -> stringResource(R.string.metal_gold)
        MetalCategory.SILVER -> stringResource(R.string.metal_silver)
        MetalCategory.COPPER -> stringResource(R.string.metal_copper)
        MetalCategory.IRON -> stringResource(R.string.metal_iron)
        MetalCategory.STEEL -> stringResource(R.string.metal_steel)
        MetalCategory.OTHER_METAL -> stringResource(R.string.metal_other)
        MetalCategory.UNKNOWN_TARGET -> stringResource(R.string.metal_unknown)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.screen_metal_analysis),
                style = MaterialTheme.typography.headlineMedium,
                color = ElectricCyan
            )
        }

        item {
            GlassCard(
                accentColor = if (category == MetalCategory.UNKNOWN_TARGET) GoldAccent else ElectricCyan,
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = GoldAccent)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    Text(
                        text = "Source: ${activeSource.name}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                    Text(
                        text = "Probabilistic Confidence: ${(confidence * 100).toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    LinearProgressIndicator(
                        progress = { confidence.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = ElectricCyan
                    )
                    if (analysis != null && analysis.telemetryUsed.isNotEmpty()) {
                        Text(
                            text = "Telemetry Used: ${analysis.telemetryUsed.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSignal
                        )
                    }
                }
            }
        }

        item {
            GlassCard(accentColor = GoldAccent.copy(alpha = 0.5f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = GoldAccent)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Classification Boundaries", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = if (activeSource == SignalSourceType.PHONE_MAGNETOMETER)
                            stringResource(R.string.analysis_phone_limitation)
                        else
                            stringResource(R.string.analysis_external_disclaimer),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // Metal Category Reference Cards (Honest telemetry requirements per metal)
        val referenceMetals = listOf(
            Triple(R.string.metal_iron, "Ferrous response may be reported by compatible external devices; it does not confirm iron.", AlertCrimson),
            Triple(R.string.metal_steel, "Steel and iron cannot be reliably separated without a verified device-specific decoder.", NeonBlue),
            Triple(R.string.metal_gold, "No universal phone or detector Target ID range confirms gold.", GoldAccent),
            Triple(R.string.metal_copper, "Conductivity scales and Target IDs are manufacturer- and model-specific.", ElectricCyan),
            Triple(R.string.metal_silver, "A high Target ID does not prove silver; verify with the detector manufacturer guidance.", EmeraldSignal),
            Triple(R.string.metal_other, "Mixed alloys / aluminum / bronze • Variable conductivity", PurpleGlow)
        )

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Target Telemetry Matrix", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    referenceMetals.forEach { (titleRes, desc, accent) ->
                        Column {
                            Text(stringResource(titleRes), style = MaterialTheme.typography.labelLarge, color = accent)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    if (extendedSpectrumUnlocked && processedSignal != null) {
                        Text(
                            text = "Extended Telemetry — Delta: ${String.format("%.2f", processedSignal.deltaFromBaseline)}, " +
                                "SNR: ${String.format("%.1f", processedSignal.snrDb)} dB, " +
                                "Freq: ${processedSignal.rawSignal.frequency?.let { "${it.toInt()} Hz" } ?: "N/A"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalibrationScreen(
    calibrations: Map<SignalSourceType, CalibrationState>,
    isCalibrating: Boolean,
    onCalibrateSource: (SignalSourceType) -> Unit,
    onSensitivityChange: (SignalSourceType, Float) -> Unit
) {
    var selectedSource by remember { mutableStateOf(SignalSourceType.PHONE_MAGNETOMETER) }
    val current = calibrations[selectedSource] ?: CalibrationState(sourceType = selectedSource)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.screen_calibration),
                style = MaterialTheme.typography.headlineMedium,
                color = ElectricCyan
            )
            Text(
                text = "Each source maintains its own isolated baseline, noise floor, and sensitivity.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    SignalSourceType.PHONE_MAGNETOMETER to "Phone",
                    SignalSourceType.AUDIO_INPUT to "Audio",
                    SignalSourceType.BLUETOOTH_LE to "External BT/USB"
                ).forEach { (src, lbl) ->
                    FilterChip(
                        selected = selectedSource == src,
                        onClick = { selectedSource = src },
                        label = { Text(lbl) },
                        modifier = Modifier.testTag("calibration_tab_${src.name.lowercase()}")
                    )
                }
            }
        }

        item {
            GlassCard(
                accentColor = if (current.interferenceDetected) AlertCrimson else ElectricCyan.copy(alpha = 0.55f),
                elevated = true,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (current.interferenceDetected) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (current.interferenceDetected) AlertCrimson else EmeraldSignal
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (current.isCalibrated) "Calibrated" else "Default Baseline",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Text("Baseline: ${String.format("%.2f", current.baseline)}", style = MaterialTheme.typography.bodyLarge)
                    Text("Noise Floor: ${String.format("%.2f", current.noiseFloor)}", style = MaterialTheme.typography.bodyLarge)
                    Text("Signal Quality: ${(current.signalQuality * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge)
                    if (current.calibratedAt > 0L) {
                        Text(
                            text = "Last Calibrated: ${DateFormat.getDateTimeInstance().format(Date(current.calibratedAt))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    if (current.interferenceDetected) {
                        Text(
                            text = stringResource(R.string.label_magnetic_interference),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AlertCrimson
                        )
                    }

                    Text(
                        text = "${stringResource(R.string.action_sensitivity)}: ${(current.sensitivity * 100).toInt()}%",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = current.sensitivity,
                        onValueChange = { onSensitivityChange(selectedSource, it) },
                        valueRange = 0.1f..1.0f,
                        modifier = Modifier.testTag("calibration_sensitivity_slider")
                    )

                    Button(
                        onClick = { onCalibrateSource(selectedSource) },
                        enabled = !isCalibrating,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("calibration_run_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            if (isCalibrating) stringResource(R.string.label_status_calibrating)
                            else stringResource(R.string.action_calibrate)
                        )
                    }
                }
            }
        }
    }
}
