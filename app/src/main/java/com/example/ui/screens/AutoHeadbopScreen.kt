package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.CompositionRenderer
import com.example.model.HeadbopCategory
import com.example.model.HeadbopClipMoment
import com.example.model.HeadbopConfig
import com.example.model.HeadbopGenerationReport
import com.example.model.HeadbopPreset
import com.example.model.MediaAsset
import com.example.model.MusicIntelReport
import com.example.model.StyleProfile
import com.example.model.VyraProject
import com.example.ui.components.CompositionViewport
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraMagenta
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet

@Composable
fun AutoHeadbopScreen(
    renderer: CompositionRenderer,
    clips: List<MediaAsset>,
    clipMoments: List<HeadbopClipMoment>,
    audioAsset: MediaAsset?,
    musicReport: MusicIntelReport?,
    allPresets: List<HeadbopPreset>,
    selectedCategory: HeadbopCategory?,
    selectedPreset: HeadbopPreset,
    referenceProfiles: List<StyleProfile>,
    selectedReferenceStyle: StyleProfile?,
    config: HeadbopConfig,
    report: HeadbopGenerationReport?,
    playheadMs: Long,
    isPlaying: Boolean,
    isBusy: Boolean,
    busyLabel: String,
    aiNote: String?,
    onPickClips: () -> Unit,
    onRemoveClip: (String) -> Unit,
    onPickMusic: () -> Unit,
    onSelectCategory: (HeadbopCategory?) -> Unit,
    onSelectPreset: (HeadbopPreset) -> Unit,
    onSelectReferenceStyle: (StyleProfile) -> Unit,
    onUpdateConfig: ((HeadbopConfig) -> HeadbopConfig) -> Unit,
    onGenerate: (Boolean) -> Unit,
    onRegenerate: () -> Unit,
    onMakeStronger: () -> Unit,
    onMakeSmoother: () -> Unit,
    onMoreMovement: () -> Unit,
    onLessMovement: () -> Unit,
    onToggleBassSync: () -> Unit,
    onCycleStyle: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onSaveCustomPreset: (String, HeadbopCategory) -> Unit,
    onSharePresetJson: () -> String,
    onApplyToTimeline: (VyraProject) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = remember(selectedPreset.accentHex) {
        runCatching { Color(android.graphics.Color.parseColor(selectedPreset.accentHex)) }.getOrDefault(VyraCyan)
    }
    var showRefDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showTunePanel by remember { mutableStateOf(false) }
    val filteredPresets = remember(allPresets, selectedCategory) {
        if (selectedCategory == null) allPresets else allPresets.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF131126), Color(0xFF0A1E2B), accent.copy(alpha = 0.22f))))
                    .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AUTO HEADBOP", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                            Text("One-click viral beat-sync & motion editor · 100% editable", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                        }
                        IconButton(onClick = { showSaveDialog = true }) {
                            Icon(Icons.Default.BookmarkAdd, contentDescription = "Save custom headbop pattern", tint = VyraCyan)
                        }
                        IconButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, onSharePresetJson())
                            }
                            context.startActivity(Intent.createChooser(send, "Share Headbop Pattern"))
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share pattern", tint = VyraTextSecondary)
                        }
                    }

                    // 4-Step Easy Action Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StepTile(
                            step = "1. Clips",
                            value = if (clips.isEmpty()) "Import" else "${clips.size} ready",
                            icon = Icons.Default.VideoLibrary,
                            done = clips.isNotEmpty(),
                            accent = VyraCyan,
                            modifier = Modifier.weight(1f),
                            onClick = onPickClips
                        )
                        StepTile(
                            step = "2. Music",
                            value = musicReport?.let { "${it.bpm} BPM" } ?: audioAsset?.name?.take(8) ?: "Import",
                            icon = Icons.Default.MusicNote,
                            done = musicReport != null,
                            accent = VyraEmerald,
                            modifier = Modifier.weight(1f),
                            onClick = onPickMusic
                        )
                        StepTile(
                            step = "3. Style",
                            value = selectedReferenceStyle?.name?.take(8) ?: selectedPreset.name.take(9),
                            icon = Icons.Default.ColorLens,
                            done = true,
                            accent = accent,
                            modifier = Modifier.weight(1f),
                            onClick = { showRefDialog = true }
                        )
                    }

                    // Primary One-Click Generate Button
                    Button(
                        onClick = { onGenerate(true) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF061016)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("generate_headbop_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(strokeWidth = 2.5.dp, color = Color(0xFF061016), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(busyLabel.ifBlank { "Generating…" }, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (report == null) "GENERATE HEADBOP" else "REGENERATE WITH AI",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }

        // AI Rationale Banner
        aiNote?.let { note ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VyraViolet.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().border(1.dp, VyraViolet.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VyraViolet, modifier = Modifier.size(18.dp))
                        Text(note, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextPrimary))
                    }
                }
            }
        }

        // Live Editable Preview Viewport
        report?.let { gen ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyraPanel),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Live Editable Preview", style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary, fontWeight = FontWeight.SemiBold))
                            Text("${gen.bpm} BPM · ${gen.clipsSequenced} cuts · ${gen.effectsScheduled} FX", style = MaterialTheme.typography.labelSmall.copy(color = accent))
                        }

                        CompositionViewport(
                            renderer = renderer,
                            composition = gen.project.activeComposition,
                            assets = gen.project.mediaAssets,
                            timeMs = playheadMs,
                            beatMarkersMs = gen.project.beatMarkersMs,
                            selectedLayerId = null,
                            showSafeArea = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(onClick = onTogglePlay) {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                                    tint = accent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Slider(
                                value = playheadMs.toFloat(),
                                onValueChange = { onSeek(it.toLong()) },
                                valueRange = 0f..gen.project.activeComposition.durationMs.coerceAtLeast(1000L).toFloat(),
                                modifier = Modifier.weight(1f)
                            )
                            Text("${playheadMs / 1000}s", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                        }

                        Button(
                            onClick = { onApplyToTimeline(gen.project) },
                            colors = ButtonDefaults.buttonColors(containerColor = VyraEmerald, contentColor = Color(0xFF001F14)),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("apply_headbop_to_timeline_btn")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Apply to Editable Timeline", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // One-Tap Controls Strip (exact requested controls)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Quick Controls", style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary))
                        TextButton(onClick = { showTunePanel = !showTunePanel }) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showTunePanel) "Hide Fine Tune" else "Fine Tune")
                        }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuickActionChip("Regenerate", Icons.Default.Refresh, accent) { onRegenerate() }
                        QuickActionChip("Make Stronger", Icons.Default.Bolt, Color(0xFFEF4444)) { onMakeStronger() }
                        QuickActionChip("Make Smoother", Icons.Default.GraphicEq, VyraCyan) { onMakeSmoother() }
                        QuickActionChip("More Movement", Icons.Default.Add, VyraAmber) { onMoreMovement() }
                        QuickActionChip("Less Movement", Icons.Default.Close, VyraTextSecondary) { onLessMovement() }
                        FilterChip(
                            selected = config.bassSyncOnly,
                            onClick = onToggleBassSync,
                            label = { Text("Sync to Bass") }
                        )
                        QuickActionChip("Change Style", Icons.Default.ColorLens, VyraViolet) { onCycleStyle() }
                        QuickActionChip("Use Reference", Icons.Default.AutoAwesome, VyraEmerald) { showRefDialog = true }
                    }

                    if (showTunePanel) {
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = config.typographyHook,
                            onValueChange = { txt -> onUpdateConfig { it.copy(typographyHook = txt) } },
                            label = { Text("Drop Title Hook Text") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        GradeSlider("Impact Intensity", config.intensity, 0.15f..1.5f) { v -> onUpdateConfig { it.copy(intensity = v) } }
                        GradeSlider("Motion Smoothness", config.smoothness, 0.1f..1.0f) { v -> onUpdateConfig { it.copy(smoothness = v) } }
                        GradeSlider("Movement Scale", config.movementScale, 0.15f..1.5f) { v -> onUpdateConfig { it.copy(movementScale = v) } }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Flash Hits on Drops", color = VyraTextPrimary, style = MaterialTheme.typography.bodySmall)
                            Switch(checked = config.flashOnDrops, onCheckedChange = { v -> onUpdateConfig { it.copy(flashOnDrops = v) } })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("RGB Split / Chromatic Hits", color = VyraTextPrimary, style = MaterialTheme.typography.bodySmall)
                            Switch(checked = config.rgbSplitOnHits, onCheckedChange = { v -> onUpdateConfig { it.copy(rgbSplitOnHits = v) } })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Velocity Speed Ramps", color = VyraTextPrimary, style = MaterialTheme.typography.bodySmall)
                            Switch(checked = config.velocityEnabled, onCheckedChange = { v -> onUpdateConfig { it.copy(velocityEnabled = v) } })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Dynamic Auto Transitions", color = VyraTextPrimary, style = MaterialTheme.typography.bodySmall)
                            Switch(checked = config.autoTransitions, onCheckedChange = { v -> onUpdateConfig { it.copy(autoTransitions = v) } })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Animated Drop Typography", color = VyraTextPrimary, style = MaterialTheme.typography.bodySmall)
                            Switch(checked = config.includeTypography, onCheckedChange = { v -> onUpdateConfig { it.copy(includeTypography = v) } })
                        }
                        OutlinedButton(onClick = onRegenerate, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Text("Apply Fine-Tune Settings")
                        }
                    }
                }
            }
        }

        // Music Analysis Visualizer
        musicReport?.let { mr ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyraPanel),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${mr.sourceName} · ${mr.bpm} BPM", style = MaterialTheme.typography.titleSmall.copy(color = VyraCyan))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BeatBadge("Beats", mr.beatsMs.size, VyraCyan)
                            BeatBadge("Kicks", mr.kicksMs.size, VyraAmber)
                            BeatBadge("Snares", mr.snaresMs.size, VyraMagenta)
                            BeatBadge("Drops", mr.dropsMs.size, VyraEmerald)
                            report?.let { BeatBadge("Patterns", it.repeatedPatternCount, VyraViolet) }
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(78.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF06070A))
                        ) {
                            val curve = mr.energyCurve
                            if (curve.size >= 2) {
                                val step = size.width / (curve.size - 1)
                                val p = Path().apply {
                                    curve.forEachIndexed { i, pt ->
                                        val y = size.height * (1f - pt.energy)
                                        if (i == 0) moveTo(0f, y) else lineTo(i * step, y)
                                    }
                                }
                                drawPath(p, VyraCyan, style = Stroke(2.2f))
                                val dur = mr.durationMs.coerceAtLeast(1L).toFloat()
                                mr.kicksMs.forEach { k ->
                                    val x = (k / dur).coerceIn(0f, 1f) * size.width
                                    drawLine(VyraAmber.copy(alpha = 0.55f), Offset(x, size.height * 0.6f), Offset(x, size.height), strokeWidth = 1.8f)
                                }
                                mr.dropsMs.forEach { d ->
                                    val x = (d / dur).coerceIn(0f, 1f) * size.width
                                    drawLine(VyraEmerald, Offset(x, 0f), Offset(x, size.height), strokeWidth = 3f)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Imported Clips & Motion Scores
        if (clips.isNotEmpty()) {
            item { Text("Selected Clips & Best Moments (${clips.size})", style = MaterialTheme.typography.titleMedium.copy(color = VyraTextPrimary)) }
            items(clips, key = { it.id }) { clip ->
                val moment = clipMoments.firstOrNull { it.assetId == clip.id }
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyraPanel),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(clip.name, color = VyraTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (moment != null) {
                                Text(
                                    "${moment.tag} · Score ${moment.visualScore}/100 · Best @ ${moment.bestStartMs}ms${if (moment.isDuplicate) " · DUP" else ""}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = if (moment.isDuplicate) VyraAmber else VyraEmerald)
                                )
                            }
                        }
                        IconButton(onClick = { onRemoveClip(clip.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove clip", tint = VyraTextSecondary)
                        }
                    }
                }
            }
        }

        // Expandable Headbop Presets Library (11 Categories)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Headbop Presets Library (${allPresets.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, color = VyraTextPrimary))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = selectedCategory == null, onClick = { onSelectCategory(null) }, label = { Text("All") })
                    HeadbopCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        }

        items(filteredPresets, key = { it.id }) { preset ->
            val pAccent = runCatching { Color(android.graphics.Color.parseColor(preset.accentHex)) }.getOrDefault(VyraCyan)
            val isSel = selectedPreset.id == preset.id
            Card(
                colors = CardDefaults.cardColors(containerColor = if (isSel) pAccent.copy(alpha = 0.14f) else VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(if (isSel) 1.5.dp else 1.dp, if (isSel) pAccent else VyraBorder, RoundedCornerShape(14.dp))
                    .clickable { onSelectPreset(preset) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(preset.name, style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary, fontWeight = FontWeight.Bold))
                        Text(
                            "${preset.category.label}${if (!preset.isBuiltIn) " · Custom" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(color = pAccent)
                        )
                    }
                    Text(preset.description, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    Text(
                        "${preset.zoomPattern.label} · Zoom +${(preset.zoomAmount * 100).toInt()}% · Tilt ${preset.rotationDeg}° · FX: ${(preset.primaryEffects + preset.dropEffects).distinct().take(4).joinToString()}",
                        style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary)
                    )
                }
            }
        }
    }

    // Reference Style Selector Dialog
    if (showRefDialog) {
        AlertDialog(
            onDismissRequest = { showRefDialog = false },
            title = { Text("Select Reference Style") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (referenceProfiles.isEmpty()) {
                        Text("Analyze a reference video in VYRA Style Lab to unlock custom Style DNA references.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        referenceProfiles.forEach { st ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = VyraPanelElevated),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectReferenceStyle(st)
                                        showRefDialog = false
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(st.name, color = VyraTextPrimary, fontWeight = FontWeight.SemiBold)
                                    Text("${st.category} · ${st.bpmTarget} BPM · ${st.transitionStyle}", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRefDialog = false }) { Text("Close") } }
        )
    }

    // Save Custom Headbop Pattern Dialog
    if (showSaveDialog) {
        var name by remember { mutableStateOf("${selectedPreset.name} Mix") }
        var cat by remember { mutableStateOf(selectedPreset.category) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Headbop Pattern") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Pattern Name") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeadbopCategory.entries.forEach { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.label) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onSaveCustomPreset(name, cat); showSaveDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StepTile(
    step: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    done: Boolean,
    accent: Color,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VyraPanelElevated,
        modifier = modifier
            .height(66.dp)
            .border(1.dp, if (done) accent.copy(alpha = 0.6f) else VyraBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, contentDescription = step, tint = accent, modifier = Modifier.size(14.dp))
                Text(step, style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
            }
            Text(value, style = MaterialTheme.typography.labelMedium.copy(color = VyraTextPrimary, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = VyraPanelElevated,
        modifier = Modifier
            .height(48.dp)
            .border(1.dp, VyraBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(color = VyraTextPrimary))
        }
    }
}

@Composable
private fun BeatBadge(label: String, count: Int, color: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(count.toString(), style = MaterialTheme.typography.titleSmall.copy(color = color, fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
    }
}
