package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddToQueue
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PanzoidCategory
import com.example.model.PanzoidExportFormat
import com.example.model.PanzoidProject
import com.example.panzoid.Panzoid3DRenderer
import com.example.panzoid.PanzoidExportResult
import com.example.panzoid.PanzoidProjectParser
import com.example.ui.AiUiState
import com.example.ui.theme.MonoTimecodeStyle
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCanvasVoid
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextMuted
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet

private val QUICK_AI_PROMPTS = listOf(
    "Change the text to DAVIDESCU.",
    "Make the text chrome.",
    "Change the color to blue.",
    "Make the logo rotate faster.",
    "Add a cinematic camera movement.",
    "Make the background transparent."
)

@Composable
fun PanzoidScreen(
    renderer: Panzoid3DRenderer,
    activeProject: PanzoidProject?,
    savedProjects: List<PanzoidProject>,
    playheadMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    aiState: AiUiState,
    isExporting: Boolean,
    exportProgress: Pair<Float, String>?,
    exportResult: PanzoidExportResult?,
    onImportFile: () -> Unit,
    onOpenProject: (PanzoidProject, Boolean) -> Unit,
    onMutate: (Boolean, (PanzoidProject) -> PanzoidProject) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSaveVersion: () -> Unit,
    onDuplicateProject: (PanzoidProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onRunAiPrompt: (String) -> Unit,
    onStartExport: (PanzoidExportFormat, Float) -> Unit,
    onCancelExport: () -> Unit,
    onClearExportResult: () -> Unit,
    onSendToTimeline: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Browse, 1=3D Studio, 2=Library
    var showExportDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian)
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VyraPanel)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Panzoid 3D Hub", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(
                    "Import, customize & export editable 3D text, logos & watermarks",
                    style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onImportFile,
                modifier = Modifier.testTag("panzoid_import_button"),
                colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26))
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import .pz")
            }
        }

        // Top Segmented Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VyraPanel)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Browse", "3D Studio", "Library (${savedProjects.size})").forEachIndexed { idx, label ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("panzoid_tab_$idx")
                )
            }
        }

        when (activeTab) {
            0 -> PanzoidBrowseTab(
                renderer = renderer,
                onImportFile = onImportFile,
                onOpenTemplate = { tpl ->
                    onOpenProject(tpl, true)
                    activeTab = 1
                },
                modifier = Modifier.weight(1f)
            )
            1 -> if (activeProject != null) {
                PanzoidStudioTab(
                    renderer = renderer,
                    project = activeProject,
                    playheadMs = playheadMs,
                    isPlaying = isPlaying,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    aiState = aiState,
                    onMutate = onMutate,
                    onUndo = onUndo,
                    onRedo = onRedo,
                    onSaveVersion = onSaveVersion,
                    onTogglePlay = onTogglePlay,
                    onSeek = onSeek,
                    onRunAiPrompt = onRunAiPrompt,
                    onOpenExport = { showExportDialog = true },
                    onSendToTimeline = onSendToTimeline,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("Pick a template in Browse or import a .pz / .json file.", color = VyraTextSecondary)
                }
            }
            2 -> PanzoidLibraryTab(
                renderer = renderer,
                projects = savedProjects,
                onOpen = { proj ->
                    onOpenProject(proj, proj.isOriginal)
                    activeTab = 1
                },
                onDuplicate = onDuplicateProject,
                onDelete = onDeleteProject,
                modifier = Modifier.weight(1f)
            )
        }
    }

    if (showExportDialog && activeProject != null) {
        PanzoidExportDialog(
            project = activeProject,
            isExporting = isExporting,
            progress = exportProgress,
            result = exportResult,
            onStartExport = onStartExport,
            onCancel = onCancelExport,
            onDismiss = {
                onClearExportResult()
                showExportDialog = false
            }
        )
    }
}

@Composable
private fun PanzoidBrowseTab(
    renderer: Panzoid3DRenderer,
    onImportFile: () -> Unit,
    onOpenTemplate: (PanzoidProject) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf(PanzoidCategory.ALL) }

    val filtered = remember(query, selectedCat) {
        PanzoidProjectParser.builtInTemplates.filter { tpl ->
            (selectedCat == PanzoidCategory.ALL || tpl.category == selectedCat) &&
                (query.isBlank() || tpl.name.contains(query, true) || tpl.category.label.contains(query, true))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Honest API / Connection Status Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(18.dp), tint = VyraAmber)
                    Text("Official Panzoid Connection Status", style = MaterialTheme.typography.titleSmall.copy(color = VyraAmber))
                }
                Text(
                    "Panzoid does not publish an official public REST API or binary .pz specification. Discover creations officially below, download your authorized .pz / JSON export, and import it straight into VYRA's editable 3D Studio.",
                    style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PanzoidProjectParser.PANZOID_CREATIONS_URL)))
                    }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Panzoid Creations")
                    }
                    OutlinedButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PanzoidProjectParser.PANZOID_CLIPMAKER_URL)))
                    }) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Clipmaker Tool")
                    }
                    Button(
                        onClick = onImportFile,
                        colors = ButtonDefaults.buttonColors(containerColor = VyraViolet)
                    ) {
                        Text("Import .pz / .json")
                    }
                }
            }
        }

        // Search + Category Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search templates") },
                    placeholder = { Text("Search 3D text, watermarks, logos, gaming...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("panzoid_search_input")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PanzoidCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCat == cat,
                            onClick = { selectedCat = cat },
                            label = { Text(cat.label, maxLines = 1) }
                        )
                    }
                }
                Text(
                    "Built-in VYRA Panzoid-Compatible Templates (${filtered.size})",
                    style = MaterialTheme.typography.labelSmall.copy(color = VyraTextMuted)
                )
            }
        }

        items(filtered, key = { it.id }) { tpl ->
            PanzoidTemplateCard(renderer = renderer, project = tpl, onOpen = { onOpenTemplate(tpl) })
        }
    }
}

@Composable
private fun PanzoidTemplateCard(
    renderer: Panzoid3DRenderer,
    project: PanzoidProject,
    onOpen: () -> Unit
) {
    val thumbBmp = remember(project.id) {
        Bitmap.createBitmap(480, 270, Bitmap.Config.ARGB_8888).also { bmp ->
            val c = android.graphics.Canvas(bmp)
            renderer.render(c, 480, 270, project, timeMs = 700L, showCheckerboardForAlpha = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(VyraPanelElevated)
            .border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            .clickable { onOpen() }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .background(VyraCanvasVoid)
        ) {
            drawImage(
                image = thumbBmp.asImageBitmap(),
                dstSize = IntSize(size.width.toInt(), size.height.toInt())
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(project.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                Text(
                    "${project.category.label} · ${project.width}×${project.height} · ${if (project.background.transparent) "Alpha Ready" else "Scene BG"}",
                    style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan)
                )
            }
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26))
            ) {
                Text("Customize")
            }
        }
    }
}

@Composable
private fun PanzoidStudioTab(
    renderer: Panzoid3DRenderer,
    project: PanzoidProject,
    playheadMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    aiState: AiUiState,
    onMutate: (Boolean, (PanzoidProject) -> PanzoidProject) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSaveVersion: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onRunAiPrompt: (String) -> Unit,
    onOpenExport: () -> Unit,
    onSendToTimeline: () -> Unit,
    modifier: Modifier = Modifier
) {
    var orbitYaw by remember { mutableFloatStateOf(0f) }
    var orbitPitch by remember { mutableFloatStateOf(0f) }
    var aiPrompt by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp)
    ) {
        // Interactive Orbitable 3D Preview Viewport
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(248.dp)
                .background(VyraCanvasVoid)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        orbitYaw = (orbitYaw + drag.x * 0.35f).coerceIn(-120f, 120f)
                        orbitPitch = (orbitPitch + drag.y * 0.25f).coerceIn(-60f, 60f)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                renderer.render(
                    canvas = drawContext.canvas.nativeCanvas,
                    width = size.width.toInt().coerceAtLeast(1),
                    height = size.height.toInt().coerceAtLeast(1),
                    project = project,
                    timeMs = playheadMs,
                    showCheckerboardForAlpha = true,
                    userOrbitYawOffset = orbitYaw,
                    userOrbitPitchOffset = orbitPitch
                )
            }
            // Subtle status pill overlay
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Drag to Orbit 3D", style = MonoTimecodeStyle.copy(fontSize = 10.sp, color = VyraCyan))
                Text("v${project.version}", style = MonoTimecodeStyle.copy(fontSize = 10.sp, color = VyraAmber))
            }
        }

        // Playback & Action Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VyraPanel)
                .border(0.5.dp, VyraBorder)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onTogglePlay, modifier = Modifier.testTag("panzoid_play_button")) {
                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play", tint = VyraCyan)
            }
            Slider(
                value = (playheadMs.toFloat() / project.durationMs.coerceAtLeast(1000L)).coerceIn(0f, 1f),
                onValueChange = { onSeek((it * project.durationMs).toLong()) },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { orbitYaw = 0f; orbitPitch = 0f }) {
                Icon(Icons.Default.Refresh, contentDescription = "Reset orbit", tint = VyraTextSecondary)
            }
            IconButton(onClick = onUndo, enabled = canUndo) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (canUndo) VyraTextPrimary else VyraTextMuted)
            }
            IconButton(onClick = onRedo, enabled = canRedo) {
                Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (canRedo) VyraTextPrimary else VyraTextMuted)
            }
        }

        // Export / Save / Send-to-Timeline Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSendToTimeline,
                modifier = Modifier.testTag("panzoid_send_timeline_button"),
                colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26))
            ) {
                Icon(Icons.Default.AddToQueue, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Send to Timeline")
            }
            OutlinedButton(onClick = onSaveVersion, modifier = Modifier.testTag("panzoid_save_version_button")) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Save Copy")
            }
            OutlinedButton(onClick = onOpenExport, modifier = Modifier.testTag("panzoid_export_button")) {
                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Export")
            }
        }

        // VYRA AI Panzoid Editor Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(VyraPanelElevated)
                .border(1.dp, VyraViolet.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp), tint = VyraViolet)
                Text("VYRA AI · Edit 3D Scene Live", style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = aiPrompt,
                    onValueChange = { aiPrompt = it },
                    placeholder = { Text("e.g. \"Change the text to DAVIDESCU\"") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("panzoid_ai_prompt_input")
                )
                IconButton(
                    onClick = {
                        if (aiPrompt.isNotBlank() && !aiState.isLoading) {
                            onRunAiPrompt(aiPrompt)
                            aiPrompt = ""
                        }
                    },
                    enabled = aiPrompt.isNotBlank() && !aiState.isLoading,
                    modifier = Modifier.testTag("panzoid_ai_send_button")
                ) {
                    if (aiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = VyraCyan)
                    } else {
                        Icon(Icons.Default.Send, contentDescription = "Apply AI edit", tint = VyraCyan)
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QUICK_AI_PROMPTS.forEach { sample ->
                    FilterChip(
                        selected = false,
                        enabled = !aiState.isLoading,
                        onClick = { onRunAiPrompt(sample) },
                        label = { Text(sample, maxLines = 1, fontSize = 11.sp) }
                    )
                }
            }
            if (aiState.isLoading && aiState.statusText.isNotBlank()) {
                Text(aiState.statusText, style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
            }
            aiState.lastSummary?.let { sum ->
                Text("Applied: $sum", style = MaterialTheme.typography.labelSmall.copy(color = VyraEmerald))
            }
            aiState.errorMessage?.let { err ->
                Text(err, style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFEF4444)))
            }
        }

        Spacer(Modifier.height(6.dp))

        // Full 3D Scene Property Inspector Tabs
        PanzoidInspectorTabs(project = project, onMutate = onMutate)
    }
}

@Composable
private fun PanzoidLibraryTab(
    renderer: Panzoid3DRenderer,
    projects: List<PanzoidProject>,
    onOpen: (PanzoidProject) -> Unit,
    onDuplicate: (PanzoidProject) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (projects.isEmpty()) {
        Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text("No saved Panzoid projects yet. Import a .pz file or customize a template.", color = VyraTextSecondary)
        }
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(projects, key = { it.id }) { proj ->
            val badgeColor = if (proj.isOriginal) VyraEmerald else VyraCyan
            val badgeLabel = if (proj.isOriginal) "ORIGINAL" else "v${proj.version} EDIT"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
                    .clickable { onOpen(proj) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val thumb = remember(proj.id, proj.updatedAtMs) {
                    Bitmap.createBitmap(160, 96, Bitmap.Config.ARGB_8888).also { bmp ->
                        val c = android.graphics.Canvas(bmp)
                        renderer.render(c, 160, 96, proj, 650L, showCheckerboardForAlpha = true)
                    }
                }
                Canvas(
                    modifier = Modifier
                        .width(96.dp)
                        .height(58.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(VyraCanvasVoid)
                ) {
                    drawImage(thumb.asImageBitmap(), dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(proj.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            badgeLabel,
                            style = MonoTimecodeStyle.copy(fontSize = 10.sp, color = badgeColor, fontWeight = FontWeight.Bold)
                        )
                        if (proj.exportedWatermarkPath != null) {
                            Text(
                                "EXPORTED WM",
                                style = MonoTimecodeStyle.copy(fontSize = 9.sp, color = VyraAmber)
                            )
                        }
                    }
                    Text(
                        "${proj.objects.size} obj · ${proj.sourceFormat}",
                        style = MaterialTheme.typography.labelSmall.copy(color = VyraTextMuted),
                        maxLines = 1
                    )
                }
                IconButton(onClick = { onDuplicate(proj) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate project", tint = VyraTextSecondary)
                }
                IconButton(onClick = { onDelete(proj.id) }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete project", tint = VyraTextMuted)
                }
            }
        }
    }
}
