package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.core.BackupEntity
import com.example.engine.ExportEngine
import com.example.model.VyraExtension
import com.example.model.VyraPreset
import com.example.ui.StudioSettings
import com.example.ui.components.StatusBadge
import com.example.ui.components.parseHexColor
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCrimson
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet

@Composable
fun PresetsScreen(
    presets: List<VyraPreset>,
    onToggleFavorite: (VyraPreset) -> Unit,
    onApplyPreset: (VyraPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val categories = listOf("All", "Effect", "Animation", "Transition", "Text", "Template")
    val filtered = remember(presets, query, category) {
        presets.filter { p ->
            (category == "All" || p.category.equals(category, true)) &&
                (query.isBlank() || p.name.contains(query, true) || p.description.contains(query, true))
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("Presets & Community", style = MaterialTheme.typography.headlineMedium)
            Text("Apply curated motion graphics stacks, text animators & templates.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Search presets...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
        }
        items(filtered, key = { it.id }) { preset ->
            val accent = parseHexColor(preset.accentHex, VyraCyan)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(preset.category.uppercase(), accent)
                        if (preset.isCommunity) StatusBadge("COMMUNITY", VyraViolet)
                    }
                    IconButton(onClick = { onToggleFavorite(preset) }) {
                        Icon(
                            if (preset.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite preset",
                            tint = if (preset.isFavorite) VyraCrimson else VyraTextSecondary
                        )
                    }
                }
                Text(preset.name, style = MaterialTheme.typography.titleMedium)
                Text(preset.description, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${preset.effectIds.size} effect(s) · ${preset.author}", style = MaterialTheme.typography.labelSmall.copy(color = accent))
                    Button(onClick = { onApplyPreset(preset) }) { Text("Apply") }
                }
            }
        }
    }
}

@Composable
fun ExtensionsScreen(
    extensions: List<VyraExtension>,
    onToggleExtension: (VyraExtension) -> Unit,
    onRemoveExtension: (VyraExtension) -> Unit,
    onImportExtension: () -> Unit,
    onOpenAeBridge: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Extensions & Plugins", style = MaterialTheme.typography.headlineMedium)
                    Text("Sandboxed JSON scripts, shaders & preset packs.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                OutlinedButton(onClick = onImportExtension) {
                    Icon(Icons.Default.FileOpen, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Install")
                }
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VyraAmber.copy(alpha = 0.1f))
                    .border(1.dp, VyraAmber.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text("Compatibility Policy", style = MaterialTheme.typography.titleSmall.copy(color = VyraAmber))
                Text(
                    "Proprietary desktop binary plugins (.aex / .ofx) cannot execute natively on Android. VYRA supports data-only shader configs, preset packs, Alight Motion XML, and After Effects ExtendScript (.jsx) companion bridges.",
                    style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                )
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = onOpenAeBridge) { Text("View AE Bridge (.jsx)") }
            }
        }
        items(extensions, key = { it.id }) { ext ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, if (ext.enabled) VyraCyan.copy(alpha = 0.4f) else VyraBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Extension, null, tint = if (ext.enabled) VyraCyan else VyraTextSecondary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("${ext.name} v${ext.version}", style = MaterialTheme.typography.titleSmall)
                            Text("${ext.type.label} · ${ext.author}", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                        }
                    }
                    Switch(checked = ext.enabled, onCheckedChange = { onToggleExtension(ext) })
                }
                Spacer(Modifier.height(6.dp))
                Text(ext.description, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(ext.compatibilityNote.substringBefore("·").trim(), VyraEmerald)
                    IconButton(onClick = { onRemoveExtension(ext) }) {
                        Icon(Icons.Default.DeleteOutline, "Remove extension", tint = VyraCrimson)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    backups: List<BackupEntity>,
    onUpdateSettings: ((StudioSettings) -> StudioSettings) -> Unit,
    onRestoreBackup: (BackupEntity) -> Unit,
    onClearCaches: () -> Unit,
    modifier: Modifier = Modifier
) {
    val encoders = remember { ExportEngine.availableEncodersSummary() }
    val supportsHevc = remember { ExportEngine.supportsHevcEncoder() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Studio Settings", style = MaterialTheme.typography.headlineMedium)
            Text("Performance, preview resolution, autosave & hardware encoders.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Adaptive Preview Quality", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Full" to 1.0f, "High" to 0.75f, "Half" to 0.5f, "Draft" to 0.25f).forEach { (label, valF) ->
                        FilterChip(
                            selected = settings.previewScale == valF,
                            onClick = { onUpdateSettings { it.copy(previewScale = valF) } },
                            label = { Text(label) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Autosave Projects", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.autosaveEnabled, onCheckedChange = { en -> onUpdateSettings { it.copy(autosaveEnabled = en) } })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Safe Area Guides", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = settings.showSafeArea, onCheckedChange = { en -> onUpdateSettings { it.copy(showSafeArea = en) } })
                }
                OutlinedButton(onClick = onClearCaches) { Text("Clear Frame & Thumbnail Cache") }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Memory, null, tint = VyraCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Device Hardware Encoders", style = MaterialTheme.typography.titleSmall)
                }
                StatusBadge(if (supportsHevc) "H.264 & H.265 (HEVC) Ready" else "H.264 (AVC) Ready", VyraEmerald)
                encoders.forEach { enc ->
                    Text("• $enc", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                }
            }
        }

        item {
            Text("Project Backups (${backups.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(backups.take(6), key = { it.id }) { b ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VyraPanel)
                    .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
                    .clickable { onRestoreBackup(b) }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(b.projectName, style = MaterialTheme.typography.titleSmall)
                    Text(b.reason, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                Icon(Icons.Default.Restore, contentDescription = "Restore backup", tint = VyraCyan)
            }
        }
    }
}
