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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.detection.AlertPattern
import com.example.data.preferences.UserPreferences
import com.example.ui.components.GlassCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    privacyOptionsRequired: Boolean,
    onSoundToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onPatternChange: (AlertPattern) -> Unit,
    onPreviewPattern: (AlertPattern) -> Unit,
    onLanguageChange: (String) -> Unit,
    onOpenPrivacyOptions: () -> Unit,
    onWatchRewardedAd: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.screen_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = ElectricCyan
            )
        }

        // Audio & Haptics
        item {
            GlassCard(accentColor = ElectricCyan.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.setting_sound), style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = preferences.soundEnabled,
                            onCheckedChange = onSoundToggle,
                            modifier = Modifier.testTag("settings_sound_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.setting_vibration), style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = preferences.vibrationEnabled,
                            onCheckedChange = onVibrationToggle,
                            modifier = Modifier.testTag("settings_vibration_switch")
                        )
                    }
                    Text("${stringResource(R.string.setting_volume)}: ${(preferences.alertVolume * 100).toInt()}%")
                    Slider(
                        value = preferences.alertVolume,
                        onValueChange = onVolumeChange,
                        valueRange = 0f..1f,
                        modifier = Modifier.testTag("settings_volume_slider")
                    )
                    Text(stringResource(R.string.setting_pattern), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AlertPattern.entries.forEach { pat ->
                            FilterChip(
                                selected = preferences.alertPattern == pat,
                                onClick = { onPatternChange(pat) },
                                label = { Text(pat.name.replace('_', ' ')) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onPreviewPattern(preferences.alertPattern) },
                        enabled = preferences.soundEnabled && preferences.alertVolume > 0f,
                        modifier = Modifier.fillMaxWidth().testTag("settings_preview_sound_button")
                    ) {
                        Text(stringResource(R.string.action_preview_alert))
                    }
                }
            }
        }

        // Language (EN / AR RTL / FR)
        item {
            GlassCard(accentColor = NeonBlue.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.setting_language), style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to "English", "ar" to "العربية", "fr" to "Français").forEach { (code, label) ->
                            FilterChip(
                                selected = preferences.languageCode == code,
                                onClick = { onLanguageChange(code) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("lang_chip_$code")
                            )
                        }
                    }
                }
            }
        }

        // Optional Rewarded Ad & UMP Privacy
        item {
            GlassCard(accentColor = GoldAccent.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!preferences.extendedSpectrumUnlocked) {
                        Button(
                            onClick = onWatchRewardedAd,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = DeepBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_rewarded_button")
                        ) {
                            Text(stringResource(R.string.setting_rewarded_unlock))
                        }
                    } else {
                        Text(
                            text = "Extended Spectrum Telemetry Unlocked ✓",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldSignal
                        )
                    }
                    if (privacyOptionsRequired) {
                        OutlinedButton(
                            onClick = onOpenPrivacyOptions,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.setting_ads_consent))
                        }
                    }
                }
            }
        }

        // Account, About, Privacy Links
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenAuth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_account_button")
                    ) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.screen_auth))
                    }
                    OutlinedButton(
                        onClick = onOpenAbout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_about_button")
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.screen_about))
                    }
                    OutlinedButton(
                        onClick = onOpenPrivacyPolicy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_privacy_button")
                    ) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.screen_privacy))
                    }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    activeUsername: String?,
    authMessageKey: String?,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String) -> Unit,
    onLogout: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isRegisterMode by remember { mutableStateOf(false) }

    val messageText = when (authMessageKey) {
        "auth_error_username_short" -> "Username must be at least 3 characters."
        "auth_error_password_short" -> "Password must be at least 6 characters."
        "auth_error_user_exists" -> "This local username already exists."
        "auth_error_empty_fields" -> "Enter both username and password."
        "auth_error_invalid_credentials" -> "Invalid local username or password."
        "auth_success_registered" -> "Local account created and signed in."
        "auth_success_logged_in" -> "Signed in locally."
        else -> null
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.screen_auth),
                style = MaterialTheme.typography.headlineMedium,
                color = ElectricCyan
            )
        }

        item {
            GlassCard(accentColor = GoldAccent.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.auth_local_notice), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.auth_guest_note), style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
                }
            }
        }

        if (activeUsername != null) {
            item {
                GlassCard(accentColor = EmeraldSignal, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Active Local Profile: $activeUsername", style = MaterialTheme.typography.titleLarge, color = EmeraldSignal)
                        Button(
                            onClick = onLogout,
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auth_logout_button")
                        ) {
                            Text(stringResource(R.string.action_logout))
                        }
                    }
                }
            }
        } else {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_username_input")
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )
                        if (messageText != null) {
                            Text(
                                text = messageText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (authMessageKey?.startsWith("auth_success") == true) EmeraldSignal else AlertCrimson
                            )
                        }
                        Button(
                            onClick = {
                                if (isRegisterMode) onRegister(username, password)
                                else onLogin(username, password)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepBlack),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("auth_submit_button")
                        ) {
                            Text(
                                if (isRegisterMode) stringResource(R.string.action_register)
                                else stringResource(R.string.action_login)
                            )
                        }
                        TextButton(
                            onClick = { isRegisterMode = !isRegisterMode },
                            modifier = Modifier.testTag("auth_toggle_mode_button")
                        ) {
                            Text(
                                if (isRegisterMode) "Already have a local account? Sign In"
                                else "Need a local profile? Create Local Account"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutScreen() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.screen_about), style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Metal Detector Pro v1.0.0", style = MaterialTheme.typography.titleLarge, color = GoldAccent)
                    Text(
                        text = "Built with a modular detection architecture separating PhoneSensorProvider, AudioInputProvider, UsbSensorProvider, BluetoothSensorProvider, SignalProcessor, and DeviceProfileManager.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    Text("Hardware Compatibility Documentation", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                    Text(
                        text = "• Phone Magnetometer: Uses real Android SensorManager (TYPE_MAGNETIC_FIELD) in µT. Detects magnetic anomalies only.\n" +
                            "• External Audio Input: Uses Android AudioRecord with compatible TRRS/USB-C audio adapters.\n" +
                            "• USB Host & Bluetooth: Discovers connected USB/BLE/Classic hardware and reports verified open telemetry; proprietary manufacturer wireless links are never fabricated and require physical hardware validation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen() {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.screen_privacy), style = MaterialTheme.typography.headlineMedium, color = ElectricCyan)
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data & Permission Transparency", style = MaterialTheme.typography.titleLarge, color = EmeraldSignal)
                    Text(
                        text = "1. Local Storage Only: Detection history, calibration baselines, meteorite observation notes, and optional local user accounts (PBKDF2-SHA256 salted hashes) are stored strictly on your device using Room & DataStore.\n\n" +
                            "2. Least-Privilege Permissions:\n" +
                            "• RECORD_AUDIO is requested only when you start External Audio Input analysis.\n" +
                            "• BLUETOOTH_SCAN (with neverForLocation) and BLUETOOTH_CONNECT are requested only when scanning/connecting external Bluetooth detectors.\n" +
                            "• Location, Camera, and broad Storage permissions are NOT requested. Meteorite observation photos use the zero-permission Android Photo Picker.\n\n" +
                            "3. Advertising & Consent: Google Mobile Ads SDK and User Messaging Platform (UMP) handle ad consent where required. Advertising never interrupts active scanning.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
