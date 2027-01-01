package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.EffectCategory
import com.example.model.EffectsCatalog
import com.example.model.LayerType
import com.example.model.MediaAsset
import com.example.ui.components.StatusBadge
import com.example.ui.components.layerTrackColor
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCrimson
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextSecondary

@Composable
fun MediaScreen(
    assets: List<MediaAsset>,
    onPickVisualMedia: () -> Unit,
    onPickAudio: () -> Unit,
    onPick3DModel: () -> Unit,
    onRelinkAsset: (String) -> Unit,
    onAddAssetToTimeline: (MediaAsset) -> Unit,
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
            Text("Media Browser", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            Text("Zero-permission Android Photo Picker & SAF document import.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPickVisualMedia,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26))
                ) {
                    Icon(Icons.Default.VideoFile, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Video / Image")
                }
                OutlinedButton(onClick = onPickAudio, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AudioFile, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Audio")
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onPick3DModel, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.ViewInAr, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import 3D Model (.glb / .gltf)")
            }
        }

        if (assets.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(VyraPanel)
                        .border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Image, null, tint = VyraTextSecondary, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Project media bin is empty", style = MaterialTheme.typography.titleMedium)
                    Text("Import clips, images, audio tracks, or 3D models to place them on your timeline.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
            }
        } else {
            items(assets, key = { it.id }) { asset ->
                val accent = layerTrackColor(asset.assetType)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VyraPanelElevated)
                        .border(1.dp, if (asset.isMissing) VyraCrimson.copy(alpha = 0.6f) else VyraBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(asset.assetType.badge, accent)
                            if (asset.isMissing) StatusBadge("MISSING", VyraCrimson)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(asset.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text("${asset.durationMs / 1000}s · ${asset.mimeType}", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    }
                    if (asset.isMissing) {
                        OutlinedButton(onClick = { onRelinkAsset(asset.id) }) {
                            Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Relink")
                        }
                    } else {
                        Button(onClick = { onAddAssetToTimeline(asset) }) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EffectsScreen(
    selectedLayerName: String?,
    onApplyEffect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf<EffectCategory?>(null) }
    val filtered = remember(query, activeCategory) {
        EffectsCatalog.byCategory(activeCategory).filter {
            query.isBlank() || it.name.contains(query, true) || it.description.contains(query, true)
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("VYRA Effects Engine", style = MaterialTheme.typography.headlineMedium)
                    Text("Target layer: ${selectedLayerName ?: "Top Layer"} · ${EffectsCatalog.allEffects.size} GPU effects", style = MaterialTheme.typography.bodySmall.copy(color = VyraCyan))
                }
                StatusBadge("GPU", VyraAmber)
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Search blur, glow, RGB split, shake, VHS...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = activeCategory == null,
                    onClick = { activeCategory = null },
                    label = { Text("All (${EffectsCatalog.allEffects.size})") }
                )
                EffectCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = activeCategory == cat,
                        onClick = { activeCategory = cat },
                        label = { Text(cat.label) }
                    )
                }
            }
        }
        items(filtered, key = { it.id }) { fx ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
                    .clickable { onApplyEffect(fx.id) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(fx.name, style = MaterialTheme.typography.titleSmall)
                        StatusBadge(fx.category.label.substringBefore(" "), VyraCyan)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(fx.description, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    Text("${fx.params.size} keyframable params", style = MaterialTheme.typography.labelSmall.copy(color = VyraAmber))
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VyraCyan.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = "Apply ${fx.name}", tint = VyraCyan)
                }
            }
        }
    }
}
