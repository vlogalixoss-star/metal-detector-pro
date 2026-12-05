package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DetectionHistoryEntity
import com.example.data.local.MeteoriteNoteEntity
import com.example.ui.components.BannerAdContainer
import com.example.ui.components.GlassCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import java.text.DateFormat
import java.util.Date

@Composable
fun MeteoriteGuideScreen(
    notes: List<MeteoriteNoteEntity>,
    onSaveNote: (String, String, String, String?) -> Unit,
    onDeleteNote: (Long) -> Unit
) {
    var showNoteDialog by remember { mutableStateOf(false) }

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
                    text = stringResource(R.string.nav_meteorites),
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldAccent
                )
                Button(
                    onClick = { showNoteDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = DeepBlack),
                    modifier = Modifier.testTag("add_meteorite_note_button")
                ) {
                    Text(stringResource(R.string.action_add_field_note))
                }
            }
        }

        // Scientific honesty warning
        item {
            GlassCard(accentColor = AlertCrimson.copy(alpha = 0.7f), modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = AlertCrimson)
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(
                        text = stringResource(R.string.meteorite_disclaimer),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Specimen 1: Iron Meteorites
        item {
            MeteoriteSpecimenCard(
                imageRes = R.drawable.img_meteorite_iron,
                title = stringResource(R.string.meteorite_iron_title),
                composition = "90–95% Iron, 5–10% Nickel (Kamacite & Taenite)",
                exterior = "Dark black-brown fusion crust, smooth thumbprint cavities (regmaglypts), no vesicles/gas bubbles.",
                magneticNote = "Strongly magnetic. High density (~7.8 g/cm³) — feels noticeably heavier than terrestrial basalt.",
                fieldCheck = "Streak test on unglazed porcelain: typically leaves NO streak or faint gray (unlike hematite's red-brown streak)."
            )
        }

        // Specimen 2: Stony Meteorites (Chondrites)
        item {
            MeteoriteSpecimenCard(
                imageRes = R.drawable.img_meteorite_stony,
                title = stringResource(R.string.meteorite_stony_title),
                composition = "Silicate matrix (olivine, pyroxene) with tiny chondrules & ~5–20% nickel-iron flecks",
                exterior = "Thin matte black fusion crust (1 mm) often showing contraction cracks; pale gray interior if chipped.",
                magneticNote = "Weakly to moderately magnetic due to disseminated Fe-Ni grains.",
                fieldCheck = "Look for tiny bright metallic speckles on a broken edge and rounded chondrules under a 10x loupe."
            )
        }

        // Specimen 3: Stony-Iron (Pallasites)
        item {
            MeteoriteSpecimenCard(
                imageRes = R.drawable.img_meteorite_pallasite,
                title = stringResource(R.string.meteorite_stony_iron_title),
                composition = "~50% Nickel-Iron metal matrix + ~50% translucent amber/green Olivine crystals",
                exterior = "Dark weathered iron crust when uncut; unmistakable metallic-silicate mosaic when sliced.",
                magneticNote = "Strongly magnetic across the metallic network.",
                fieldCheck = "Very rare (<1% of falls). Terrestrial basalt or slag bubbles are often mistaken for meteorites."
            )
        }

        // Identification Comparison Guide
        item {
            GlassCard(accentColor = ElectricCyan.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Science, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Meteorite vs. Terrestrial Rock (Meteorwrong)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "• Bubbles / Vesicles: Volcanic scoria & industrial slag have gas bubbles; true meteorites almost never do.\n" +
                            "• Streak Test: Magnetite leaves a dark gray/black streak; Hematite leaves rust-red; Iron meteorites leave no streak.\n" +
                            "• Nickel Test: Confirmed meteorites contain 5%+ nickel; requires dimethylglyoxime or lab XRF/EDS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        if (notes.isNotEmpty()) {
            item {
                Text("Saved Field Observations", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
            }
            items(notes, key = { it.id }) { note ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${note.meteoriteType} • ${DateFormat.getDateInstance().format(Date(note.createdAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldAccent
                                )
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete Note", tint = GoldAccent)
                            }
                        }
                        if (note.observationNote.isNotBlank()) {
                            Text(note.observationNote, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (!note.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = Uri.parse(note.photoUri),
                                contentDescription = note.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        AddMeteoriteNoteDialog(
            onDismiss = { showNoteDialog = false },
            onSave = { type, title, note, uri ->
                onSaveNote(type, title, note, uri)
                showNoteDialog = false
            }
        )
    }
}

@Composable
private fun MeteoriteSpecimenCard(
    imageRes: Int,
    title: String,
    composition: String,
    exterior: String,
    magneticNote: String,
    fieldCheck: String
) {
    GlassCard(accentColor = GoldAccent.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(title, style = MaterialTheme.typography.titleLarge, color = GoldAccent)
            Text("Composition: $composition", style = MaterialTheme.typography.bodyMedium)
            Text("Exterior & Crust: $exterior", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text("Magnetic Response: $magneticNote", style = MaterialTheme.typography.bodyMedium, color = ElectricCyan)
            Text("Preliminary Check: $fieldCheck", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun AddMeteoriteNoteDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Iron") }
    var pickedPhotoUri by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        pickedPhotoUri = uri?.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_add_field_note)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Iron", "Stony", "Stony-Iron").forEach { t ->
                        FilterChip(
                            selected = selectedType == t,
                            onClick = { selectedType = t },
                            label = { Text(t) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Specimen / Location Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Observations (crust, streak, density)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(if (pickedPhotoUri != null) "Photo Attached ✓" else stringResource(R.string.action_pick_photo))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(selectedType, title, note, pickedPhotoUri) }) {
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

@Composable
fun HistoryScreen(
    history: List<DetectionHistoryEntity>,
    canRequestAds: Boolean,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var sourceFilter by remember { mutableStateOf<String?>(null) }

    val filtered = remember(history, searchQuery, sourceFilter) {
        history.filter { item ->
            val matchesQuery = searchQuery.isBlank() ||
                item.deviceName.contains(searchQuery, ignoreCase = true) ||
                item.notes.contains(searchQuery, ignoreCase = true) ||
                item.sourceType.contains(searchQuery, ignoreCase = true)
            val matchesSource = sourceFilter == null || item.sourceType == sourceFilter
            matchesQuery && matchesSource
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.nav_history),
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricCyan
                )
                if (history.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("history_clear_all_button")
                    ) {
                        Text(stringResource(R.string.action_clear_all), color = AlertCrimson)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("Search sessions…") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = sourceFilter == null,
                    onClick = { sourceFilter = null },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = sourceFilter == "PHONE_MAGNETOMETER",
                    onClick = { sourceFilter = "PHONE_MAGNETOMETER" },
                    label = { Text("Phone") }
                )
                FilterChip(
                    selected = sourceFilter == "AUDIO_INPUT",
                    onClick = { sourceFilter = "AUDIO_INPUT" },
                    label = { Text("Audio") }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.empty_history),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextMuted
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                GlassCard(accentColor = NeonBlue.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(entry.deviceName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = DateFormat.getDateTimeInstance().format(Date(entry.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "Peak: ${String.format("%.1f", entry.peakValue)} • Avg: ${String.format("%.1f", entry.avgValue)} • " +
                                    "${entry.durationMs / 1000}s • Alert: ${entry.alertType}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ElectricCyan
                            )
                            if (entry.notes.isNotBlank()) {
                                Text(entry.notes, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        IconButton(
                            onClick = { onDeleteItem(entry.id) },
                            modifier = Modifier.testTag("delete_history_${entry.id}")
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = GoldAccent)
                        }
                    }
                }
            }
        }

        item {
            BannerAdContainer(canRequestAds = canRequestAds)
        }
    }
}
