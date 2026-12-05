package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.detection.ConnectionDiagnosticReport
import com.example.core.detection.ConnectionStatus
import com.example.core.detection.DeviceProfile
import com.example.core.detection.ExternalHardwareDevice
import com.example.core.detection.SignalSourceType
import com.example.core.detection.VerificationStatus
import com.example.ui.components.GlassCard
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldSignal
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.PurpleGlow
import com.example.ui.theme.TextSecondary

@Composable
fun DeviceConnectionScreen(
    audioDevices: List<ExternalHardwareDevice>,
    usbDevices: List<ExternalHardwareDevice>,
    btDevices: List<ExternalHardwareDevice>,
    audioStatus: ConnectionStatus,
    usbStatus: ConnectionStatus,
    btStatus: ConnectionStatus,
    audioNote: String,
    usbNote: String,
    btNote: String,
    diagnostics: Map<SignalSourceType, ConnectionDiagnosticReport>,
    onRefreshDiscovery: () -> Unit,
    onStartBluetoothScan: () -> Unit,
    onConnectUsb: (String) -> Unit,
    onConnectBluetooth: (String) -> Unit,
    onReconnectBluetooth: () -> Unit,
    onDisconnectAll: () -> Unit
) {
    val context = LocalContext.current
    val btPerms = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }
    var btPermDenied by remember { mutableStateOf(false) }

    val btLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.all { it }) {
            btPermDenied = false
            onStartBluetoothScan()
        } else {
            btPermDenied = true
        }
    }

    LaunchedEffect(Unit) {
        onRefreshDiscovery()
    }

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
                Text(
                    text = stringResource(R.string.screen_device_connection),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricCyan
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onRefreshDiscovery,
                        modifier = Modifier.testTag("connection_refresh_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.action_scan), tint = ElectricCyan)
                    }
                    TextButton(
                        onClick = onDisconnectAll,
                        modifier = Modifier.testTag("connection_disconnect_all_button")
                    ) {
                        Text(stringResource(R.string.action_disconnect))
                    }
                }
            }
        }

        // Section A: Audio Input
        item {
            GlassCard(accentColor = ElectricCyan.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.conn_audio_title), style = MaterialTheme.typography.titleMedium)
                    }
                    Text("${audioStatus.name} • $audioNote", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    audioDevices.forEach { dev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dev.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (dev.supportsAudioInput) EmeraldSignal else GoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (dev.isOutputOnlyWarning) {
                            Text(
                                text = stringResource(R.string.warning_output_only_jack),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldAccent
                            )
                        }
                    }
                }
            }
        }

        // Section B: USB Host
        item {
            GlassCard(accentColor = NeonBlue.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Usb, contentDescription = null, tint = NeonBlue)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(stringResource(R.string.conn_usb_title), style = MaterialTheme.typography.titleMedium)
                    }
                    Text("${usbStatus.name} • $usbNote", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    usbDevices.forEach { dev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = if (dev.supportsAudioInput) "USB Audio Class detected • input route must be verified"
                                    else "VID:${dev.vendorId} PID:${dev.productId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Button(
                                onClick = { onConnectUsb(dev.id) },
                                modifier = Modifier.testTag("usb_connect_${dev.id}")
                            ) {
                                Text(stringResource(R.string.action_connect))
                            }
                        }
                    }
                }
            }
        }

        // Section C: Bluetooth Classic & BLE
        item {
            GlassCard(accentColor = PurpleGlow.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = PurpleGlow)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(stringResource(R.string.conn_bt_title), style = MaterialTheme.typography.titleMedium)
                        }
                        Button(
                            onClick = {
                                val hasPerms = btPerms.all {
                                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                                }
                                if (hasPerms) onStartBluetoothScan() else btLauncher.launch(btPerms)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepBlack),
                            modifier = Modifier.testTag("bt_scan_button")
                        ) {
                            Text(stringResource(R.string.action_scan))
                        }
                    }
                    Text("${btStatus.name} • $btNote", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    if (btPermDenied) {
                        Text(
                            text = "Bluetooth permissions were denied; cannot discover wireless devices.",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldAccent
                        )
                    }
                    btDevices.forEach { dev ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "${dev.addressOrPath}${dev.rssiDbm?.let { " • $it dBm" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = { onConnectBluetooth(dev.addressOrPath) },
                                modifier = Modifier.testTag("bt_connect_${dev.addressOrPath}")
                            ) {
                                Text(stringResource(R.string.action_connect))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onReconnectBluetooth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bt_reconnect_button")
                    ) {
                        Text(stringResource(R.string.action_reconnect))
                    }
                }
            }
        }

        // Connection Diagnostics Summary
        if (diagnostics.isNotEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Connection Diagnostics", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        diagnostics.values.forEach { rep ->
                            Text(
                                text = "[${rep.sourceType.name}] ${rep.status.name}: ${rep.detailMessage}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (rep.errorDetail != null) GoldAccent else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DeviceProfilesScreen(
    profiles: List<DeviceProfile>,
    selectedProfile: DeviceProfile?,
    onSelectProfile: (DeviceProfile) -> Unit,
    onAddCustomProfile: (String, String, SignalSourceType, String, Boolean, Boolean) -> Unit,
    onDeleteCustomProfile: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = ElectricCyan,
                contentColor = DeepBlack,
                modifier = Modifier.testTag("add_profile_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add_profile))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.screen_device_profiles),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricCyan
                )
            }
            items(profiles, key = { it.id }) { profile ->
                val isSelected = selectedProfile?.id == profile.id
                GlassCard(
                    accentColor = if (isSelected) ElectricCyan else NeonBlue.copy(alpha = 0.35f),
                    elevated = isSelected,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${profile.manufacturer} — ${profile.modelName}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                val badgeText = when (profile.verificationStatus) {
                                    VerificationStatus.TESTED_AUDIO_ADAPTER -> stringResource(R.string.badge_tested_audio)
                                    VerificationStatus.USB_AUDIO_CLASS_SUPPORTED -> "USB Audio Class"
                                    VerificationStatus.AWAITING_HARDWARE_VERIFICATION -> stringResource(R.string.badge_awaiting_hw)
                                    VerificationStatus.VERIFIED_DEVICE_DECODER -> stringResource(R.string.badge_verified_decoder)
                                    VerificationStatus.USER_CUSTOM_PROFILE -> stringResource(R.string.badge_custom)
                                }
                                val decoderVerified = profile.verificationStatus == VerificationStatus.VERIFIED_DEVICE_DECODER
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (decoderVerified) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                                        contentDescription = null,
                                        tint = if (decoderVerified) EmeraldSignal else GoldAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "$badgeText • ${profile.connectionMethod.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (decoderVerified) EmeraldSignal else GoldAccent
                                    )
                                }
                            }
                            if (profile.isCustom) {
                                IconButton(
                                    onClick = { onDeleteCustomProfile(profile.id) },
                                    modifier = Modifier.testTag("delete_profile_${profile.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = GoldAccent)
                                }
                            }
                        }
                        Text(profile.protocolNotes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Button(
                            onClick = { onSelectProfile(profile) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) EmeraldSignal else ElectricCyan,
                                contentColor = DeepBlack
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("select_profile_${profile.id}")
                        ) {
                            Text(if (isSelected) "Active Profile" else "Use Profile")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomProfileDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { mfg, mdl, method, notes, freq, tid ->
                onAddCustomProfile(mfg, mdl, method, notes, freq, tid)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddCustomProfileDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, SignalSourceType, String, Boolean, Boolean) -> Unit
) {
    var manufacturer by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(SignalSourceType.AUDIO_INPUT) }
    var supportsFreq by remember { mutableStateOf(true) }
    var supportsTid by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_add_profile)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = manufacturer,
                    onValueChange = { manufacturer = it },
                    label = { Text("Manufacturer") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        SignalSourceType.AUDIO_INPUT to "Audio",
                        SignalSourceType.USB_HOST to "USB",
                        SignalSourceType.BLUETOOTH_LE to "BLE",
                        SignalSourceType.BLUETOOTH_CLASSIC to "BT Classic"
                    ).forEach { (src, lbl) ->
                        FilterChip(
                            selected = method == src,
                            onClick = { method = src },
                            label = { Text(lbl) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Protocol / Adapter Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = supportsFreq, onCheckedChange = { supportsFreq = it })
                    Text("Frequency Telemetry", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = supportsTid, onCheckedChange = { supportsTid = it })
                    Text("Target ID Telemetry", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(manufacturer, model, method, notes, supportsFreq, supportsTid) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
