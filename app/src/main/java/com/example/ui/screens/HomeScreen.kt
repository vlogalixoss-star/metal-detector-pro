package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Cable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.detection.DeviceProfile
import com.example.ui.components.BannerAdContainer
import com.example.ui.components.GlassCard
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    magnetometerAvailable: Boolean,
    sensorName: String,
    activeProfile: DeviceProfile?,
    activeUsername: String?,
    canRequestAds: Boolean,
    onOpenPhoneDetection: () -> Unit,
    onOpenExternalDetection: () -> Unit,
    onOpenConnection: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenAnalysis: () -> Unit,
    onOpenMeteorites: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = activeUsername?.let { "Local Profile: $it" }
                            ?: stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Row {
                    IconButton(
                        onClick = onOpenAuth,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_auth_button")
                    ) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = stringResource(R.string.screen_auth), tint = ElectricCyan)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.screen_settings), tint = TextSecondary)
                    }
                }
            }
        }

        // Primary Mode 1: Phone Detection Engine
        item {
            GlassCard(
                accentColor = if (magnetometerAvailable) ElectricCyan.copy(alpha = 0.6f) else GoldAccent.copy(alpha = 0.6f),
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPhoneDetection)
                    .testTag("home_phone_mode_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Radar,
                        contentDescription = stringResource(R.string.nav_phone_detect),
                        tint = ElectricCyan,
                        modifier = Modifier.size(44.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_phone_detect),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (magnetometerAvailable) "Magnetometer Ready • $sensorName"
                            else stringResource(R.string.label_magnetometer_unavailable),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (magnetometerAvailable) EmeraldSignal else GoldAccent
                        )
                    }
                }
            }
        }

        // Primary Mode 2: External Detector Mode
        item {
            GlassCard(
                accentColor = NeonBlue.copy(alpha = 0.6f),
                elevated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenExternalDetection)
                    .testTag("home_external_mode_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cable,
                        contentDescription = stringResource(R.string.nav_external_detect),
                        tint = NeonBlue,
                        modifier = Modifier.size(44.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.nav_external_detect),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = activeProfile?.let { "${it.manufacturer} ${it.modelName}" }
                                ?: "Audio Input • USB Host • Bluetooth LE",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Quick Action Grid (2 columns)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeModuleTile(
                    title = stringResource(R.string.screen_device_connection),
                    icon = Icons.Filled.Sensors,
                    accent = ElectricCyan,
                    tag = "home_connection_tile",
                    onClick = onOpenConnection,
                    modifier = Modifier.weight(1f)
                )
                HomeModuleTile(
                    title = stringResource(R.string.screen_device_profiles),
                    icon = Icons.Filled.Memory,
                    accent = PurpleGlow,
                    tag = "home_profiles_tile",
                    onClick = onOpenProfiles,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeModuleTile(
                    title = stringResource(R.string.screen_metal_analysis),
                    icon = Icons.Filled.Analytics,
                    accent = GoldAccent,
                    tag = "home_analysis_tile",
                    onClick = onOpenAnalysis,
                    modifier = Modifier.weight(1f)
                )
                HomeModuleTile(
                    title = stringResource(R.string.screen_calibration),
                    icon = Icons.Filled.Tune,
                    accent = EmeraldSignal,
                    tag = "home_calibration_tile",
                    onClick = onOpenCalibration,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeModuleTile(
                    title = stringResource(R.string.nav_meteorites),
                    icon = Icons.Filled.Science,
                    accent = GoldAccent,
                    tag = "home_meteorites_tile",
                    onClick = onOpenMeteorites,
                    modifier = Modifier.weight(1f)
                )
                HomeModuleTile(
                    title = stringResource(R.string.nav_history),
                    icon = Icons.Filled.History,
                    accent = NeonBlue,
                    tag = "home_history_tile",
                    onClick = onOpenHistory,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HomeModuleTile(
                    title = stringResource(R.string.screen_about),
                    icon = Icons.Filled.Info,
                    accent = TextSecondary,
                    tag = "home_about_tile",
                    onClick = onOpenAbout,
                    modifier = Modifier.weight(1f)
                )
                HomeModuleTile(
                    title = stringResource(R.string.screen_privacy),
                    icon = Icons.Filled.PrivacyTip,
                    accent = TextSecondary,
                    tag = "home_privacy_tile",
                    onClick = onOpenPrivacy,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            BannerAdContainer(canRequestAds = canRequestAds)
        }
    }
}

@Composable
private fun HomeModuleTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        accentColor = accent.copy(alpha = 0.38f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(28.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2
            )
        }
    }
}
