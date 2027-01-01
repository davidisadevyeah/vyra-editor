package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.AnimationEngine
import com.example.engine.CompositionRenderer
import com.example.model.AnimatedProperty
import com.example.model.EasingCurve
import com.example.model.Keyframe
import com.example.model.Layer
import com.example.model.VyraProject
import com.example.ui.components.CompositionViewport
import com.example.ui.components.MultiLayerTimeline
import com.example.ui.theme.MonoTimecodeStyle
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCanvasVoid
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextMuted
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary

@Composable
fun EditorScreen(
    project: VyraProject,
    renderer: CompositionRenderer,
    selectedLayerId: String?,
    playheadMs: Long,
    isPlaying: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    showSafeArea: Boolean,
    hasCopiedEffects: Boolean,
    hasCopiedKeyframe: Boolean,
    onBackToProjects: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onOpenExport: () -> Unit,
    onTogglePlay: () -> Unit,
    onStepFrame: (Int) -> Unit,
    onSeek: (Long) -> Unit,
    onToggleSafeArea: () -> Unit,
    onSelectLayer: (String) -> Unit,
    onOpenAddLayer: () -> Unit,
    onSplitLayer: () -> Unit,
    onDuplicateLayer: () -> Unit,
    onDeleteLayer: () -> Unit,
    onSyncBeats: () -> Unit,
    onUpdateLayer: (String, Boolean, (Layer) -> Layer) -> Unit,
    onAddKeyframe: (String, AnimatedProperty, Float, EasingCurve) -> Unit,
    onUpdateKeyframeEasing: (String, String, EasingCurve) -> Unit,
    onDeleteKeyframe: (String, String) -> Unit,
    onCopyKeyframe: (Keyframe) -> Unit,
    onPasteKeyframe: (String) -> Unit,
    onToggleEffect: (String, String) -> Unit,
    onRemoveEffect: (String, String) -> Unit,
    onUpdateEffectParam: (String, String, String, Float) -> Unit,
    onReorderEffect: (String, String, Int) -> Unit,
    onCopyEffects: (Layer) -> Unit,
    onPasteEffects: (String) -> Unit,
    onOpenEffectsBrowser: () -> Unit,
    onOpenShapePicker: () -> Unit,
    onSavePreset: (String, String) -> Unit,
    onMoveOrder: (String, Int) -> Unit,
    rippleEnabled: Boolean = false,
    onToggleRipple: () -> Unit = {},
    onOpenStudio: (com.example.ui.StudioDestination) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val comp = project.activeComposition
    val selectedLayer = comp.layers.firstOrNull { it.id == selectedLayerId } ?: comp.layers.lastOrNull()
    var showInspector by remember { mutableStateOf(false) }
    var timelineZoom by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian)
    ) {
        // Top Studio Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VyraPanel)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBackToProjects) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to projects")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(project.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${comp.width}×${comp.height} · ${comp.fps}fps", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = if (canUndo) VyraTextPrimary else VyraTextMuted)
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = if (canRedo) VyraTextPrimary else VyraTextMuted)
                }
                IconButton(onClick = onSave) {
                    Icon(Icons.Default.Save, contentDescription = "Save project", tint = VyraTextSecondary)
                }
                Button(
                    onClick = onOpenExport,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .testTag("export_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26))
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export")
                }
            }
        }

        // Live Composition Viewport
        CompositionViewport(
            renderer = renderer,
            composition = comp,
            assets = project.mediaAssets,
            timeMs = playheadMs,
            beatMarkersMs = project.beatMarkersMs,
            selectedLayerId = selectedLayer?.id,
            showSafeArea = showSafeArea,
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (showInspector) 0.36f else 0.48f)
        )

        // Transport Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VyraPanel)
                .border(0.5.dp, VyraBorder)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                AnimationEngine.formatTimecode(playheadMs, comp.fps),
                style = MonoTimecodeStyle
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onStepFrame(-1) }) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous frame")
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("play_pause_button")
                ) {
                    Icon(
                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = VyraCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = { onStepFrame(1) }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next frame")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleSafeArea) {
                    Icon(Icons.Default.GridOn, contentDescription = "Toggle safe area", tint = if (showSafeArea) VyraCyan else VyraTextSecondary)
                }
                IconButton(onClick = { showInspector = !showInspector }) {
                    Icon(Icons.Default.Tune, contentDescription = "Toggle inspector", tint = if (showInspector) VyraCyan else VyraTextSecondary)
                }
            }
        }

        // Pro Studios Quick-Launch Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VyraCanvasVoid)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "Headbop" to com.example.ui.StudioDestination.AUTO_HEADBOP,
                "Color" to com.example.ui.StudioDestination.COLOR_LAB,
                "Audio" to com.example.ui.StudioDestination.AUDIO_STUDIO,
                "Nodes" to com.example.ui.StudioDestination.NODE_COMPOSITOR,
                "Chroma" to com.example.ui.StudioDestination.GREEN_SCREEN,
                "Roto" to com.example.ui.StudioDestination.ROTO_STUDIO,
                "Track" to com.example.ui.StudioDestination.MOTION_TRACKER,
                "Velocity" to com.example.ui.StudioDestination.VELOCITY_STUDIO,
                "Titles" to com.example.ui.StudioDestination.TITLE_DESIGNER,
                "Subs" to com.example.ui.StudioDestination.SUBTITLE_STUDIO,
                "3D Hub" to com.example.ui.StudioDestination.PANZOID,
                "Render Q" to com.example.ui.StudioDestination.RENDER_MANAGER
            ).forEach { (label, dest) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(VyraPanelElevated)
                        .border(0.5.dp, VyraBorder, RoundedCornerShape(8.dp))
                        .clickable { onOpenStudio(dest) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                }
            }
        }

        // Toggleable Inspector OR Multi-Layer Timeline
        if (showInspector && selectedLayer != null) {
            EditorInspectorPanel(
                layer = selectedLayer,
                allLayers = comp.layers,
                playheadMs = playheadMs,
                hasCopiedEffects = hasCopiedEffects,
                hasCopiedKeyframe = hasCopiedKeyframe,
                onUpdateLayer = { rec, fn -> onUpdateLayer(selectedLayer.id, rec, fn) },
                onAddKeyframe = { prop, v, c -> onAddKeyframe(selectedLayer.id, prop, v, c) },
                onUpdateKeyframeEasing = { kfId, c -> onUpdateKeyframeEasing(selectedLayer.id, kfId, c) },
                onDeleteKeyframe = { kfId -> onDeleteKeyframe(selectedLayer.id, kfId) },
                onCopyKeyframe = onCopyKeyframe,
                onPasteKeyframe = { onPasteKeyframe(selectedLayer.id) },
                onToggleEffect = { fxId -> onToggleEffect(selectedLayer.id, fxId) },
                onRemoveEffect = { fxId -> onRemoveEffect(selectedLayer.id, fxId) },
                onUpdateEffectParam = { fxId, k, v -> onUpdateEffectParam(selectedLayer.id, fxId, k, v) },
                onReorderEffect = { fxId, d -> onReorderEffect(selectedLayer.id, fxId, d) },
                onCopyEffects = { onCopyEffects(selectedLayer) },
                onPasteEffects = { onPasteEffects(selectedLayer.id) },
                onOpenEffectsBrowser = onOpenEffectsBrowser,
                onOpenShapePicker = onOpenShapePicker,
                onSavePreset = onSavePreset,
                onMoveOrder = { d -> onMoveOrder(selectedLayer.id, d) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.64f)
            )
        } else {
            MultiLayerTimeline(
                comp = comp,
                selectedLayerId = selectedLayer?.id,
                playheadMs = playheadMs,
                beatMarkersMs = project.beatMarkersMs,
                zoom = timelineZoom,
                rippleEnabled = rippleEnabled,
                onZoomChange = { timelineZoom = it },
                onToggleRipple = onToggleRipple,
                onSeek = onSeek,
                onSelectLayer = onSelectLayer,
                onAddLayer = onOpenAddLayer,
                onSplit = onSplitLayer,
                onDuplicate = onDuplicateLayer,
                onDelete = onDeleteLayer,
                onSyncBeats = onSyncBeats,
                onUpdateLayer = onUpdateLayer,
                onAddKeyframeAtPlayhead = {
                    selectedLayer?.let { l ->
                        onAddKeyframe(l.id, AnimatedProperty.SCALE_X, l.transform.scaleX, EasingCurve())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.52f)
            )
        }
    }
}
