package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioProperties
import com.example.model.Composition
import com.example.model.Layer
import com.example.model.LayerType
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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val HEADER_WIDTH = 152.dp
private val TRACK_HEIGHT = 56.dp

/**
 * Professional multi-layer non-linear timeline supporting video, audio (with mini waveform bars),
 * text, shapes, solids, adjustment, null, group, 3D model, and camera tracks.
 * Includes synced zoom/scroll, beat markers, keyframe diamonds, draggable playhead needle,
 * left/right trim handles, clip drag-to-move, ripple toggle, and visibility/lock/mute/solo controls.
 */
@Composable
fun MultiLayerTimeline(
    comp: Composition,
    selectedLayerId: String?,
    playheadMs: Long,
    beatMarkersMs: List<Long>,
    zoom: Float,
    rippleEnabled: Boolean,
    onZoomChange: (Float) -> Unit,
    onToggleRipple: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectLayer: (String) -> Unit,
    onAddLayer: () -> Unit,
    onSplit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onSyncBeats: () -> Unit,
    onUpdateLayer: (String, Boolean, (Layer) -> Layer) -> Unit,
    onAddKeyframeAtPlayhead: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hScroll = rememberScrollState()
    val density = LocalDensity.current
    val safeDurationMs = comp.durationMs.coerceAtLeast(1000L)
    val pxPerSecDp = 64f * zoom.coerceIn(0.4f, 4.0f)
    val totalWidthDp = ((safeDurationMs / 1000f) * pxPerSecDp).coerceAtLeast(420f)
    val totalWidthPx = with(density) { totalWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val pxPerMs = totalWidthPx / safeDurationMs.toFloat()

    val sortedLayers = remember(comp.layers) {
        comp.layers.sortedByDescending { it.zOrder }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(VyraCanvasVoid)
    ) {
        // Timeline Pro Action Toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VyraPanelElevated)
                .border(0.5.dp, VyraBorder)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onAddLayer,
                modifier = Modifier.testTag("timeline_add_layer_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add layer", tint = VyraCyan)
            }
            IconButton(
                onClick = onSplit,
                modifier = Modifier.testTag("timeline_split_button")
            ) {
                Icon(Icons.Default.ContentCut, contentDescription = "Split clip at playhead")
            }
            IconButton(
                onClick = onDuplicate,
                modifier = Modifier.testTag("timeline_duplicate_button")
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate clip")
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("timeline_delete_button")
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete clip")
            }
            IconButton(
                onClick = onAddKeyframeAtPlayhead,
                enabled = selectedLayerId != null,
                modifier = Modifier.testTag("timeline_add_keyframe_button")
            ) {
                Icon(
                    Icons.Default.Diamond,
                    contentDescription = "Add keyframe at playhead",
                    tint = if (selectedLayerId != null) VyraAmber else VyraTextMuted
                )
            }
            IconButton(
                onClick = onSyncBeats,
                modifier = Modifier.testTag("timeline_sync_beats_button")
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = "Sync beat markers", tint = VyraAmber)
            }
            IconButton(
                onClick = onToggleRipple,
                modifier = Modifier.testTag("timeline_ripple_button")
            ) {
                Icon(
                    Icons.Default.SwapHoriz,
                    contentDescription = if (rippleEnabled) "Disable ripple edit" else "Enable ripple edit",
                    tint = if (rippleEnabled) VyraEmerald else VyraTextSecondary
                )
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = { onZoomChange((zoom - 0.35f).coerceIn(0.4f, 4.0f)) }) {
                Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out timeline", tint = VyraTextSecondary)
            }
            Slider(
                value = zoom,
                onValueChange = { onZoomChange(it.coerceIn(0.4f, 4.0f)) },
                valueRange = 0.4f..4.0f,
                modifier = Modifier
                    .width(92.dp)
                    .testTag("timeline_zoom_slider")
            )
            IconButton(onClick = { onZoomChange((zoom + 0.35f).coerceIn(0.4f, 4.0f)) }) {
                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in timeline", tint = VyraTextSecondary)
            }
        }

        // Ruler Row (Fixed corner readout + synced scrollable tick ruler & draggable playhead cap)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .background(VyraPanel)
                .border(0.5.dp, VyraBorder),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(HEADER_WIDTH)
                    .fillMaxHeight()
                    .background(VyraPanel)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    "${sortedLayers.size} TRK · ${"%.1f".format(zoom)}×",
                    style = MonoTimecodeStyle.copy(fontSize = 10.sp, color = VyraTextSecondary),
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(hScroll)
            ) {
                Canvas(
                    modifier = Modifier
                        .width(totalWidthDp.dp)
                        .fillMaxHeight()
                        .pointerInput(safeDurationMs, totalWidthPx) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSeek((frac * safeDurationMs).toLong())
                            }
                        }
                        .pointerInput(safeDurationMs, totalWidthPx) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onSeek((frac * safeDurationMs).toLong())
                            }
                        }
                ) {
                    val h = size.height
                    val pxMs = size.width / safeDurationMs.toFloat()
                    val secCount = (safeDurationMs / 1000L).toInt().coerceAtLeast(1)
                    val subSteps = if (zoom >= 1.8f) 4 else if (zoom >= 1.0f) 2 else 1

                    for (s in 0..secCount) {
                        val majorX = s * 1000f * pxMs
                        drawLine(VyraTextSecondary.copy(alpha = 0.7f), Offset(majorX, h * 0.35f), Offset(majorX, h), 1.5f)
                        if (s < secCount) {
                            for (sub in 1 until subSteps) {
                                val subX = (s * 1000f + (1000f / subSteps) * sub) * pxMs
                                drawLine(VyraTextMuted.copy(alpha = 0.5f), Offset(subX, h * 0.65f), Offset(subX, h), 1f)
                            }
                        }
                    }

                    // Beat Markers (amber diamonds)
                    beatMarkersMs.forEach { bm ->
                        if (bm in 0..safeDurationMs) {
                            val bx = bm * pxMs
                            drawDiamond(Offset(bx, 9f), 4.5f, VyraAmber)
                        }
                    }

                    // Playhead cap + stem
                    val phX = (playheadMs.coerceIn(0L, safeDurationMs)) * pxMs
                    val cap = Path().apply {
                        moveTo(phX - 7f, 0f)
                        lineTo(phX + 7f, 0f)
                        lineTo(phX + 7f, 10f)
                        lineTo(phX, 18f)
                        lineTo(phX - 7f, 10f)
                        close()
                    }
                    drawPath(cap, color = VyraCyan)
                    drawLine(VyraCyan, Offset(phX, 16f), Offset(phX, h), 2.5f)
                }

                // Crisp second labels along ruler
                val secCount = (safeDurationMs / 1000L).toInt().coerceAtLeast(1)
                val stepSec = if (zoom < 0.7f) 2 else 1
                for (s in 0..secCount step stepSec) {
                    val xDp = (s * pxPerSecDp).dp
                    Text(
                        text = "${s}s",
                        style = MonoTimecodeStyle.copy(fontSize = 9.sp, color = VyraTextMuted),
                        modifier = Modifier.padding(start = xDp + 3.dp, top = 11.dp)
                    )
                }
            }
        }

        // Scrollable Multi-Layer Track Rows
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("timeline_tracks_list")
        ) {
            items(sortedLayers, key = { it.id }) { layer ->
                val isSelected = layer.id == selectedLayerId
                val trackColor = layerTrackColor(layer.type)
                val isAudioCapable = layer.type == LayerType.AUDIO || layer.type == LayerType.VIDEO
                val isMuted = layer.audio?.muted == true

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TRACK_HEIGHT)
                        .background(if (isSelected) VyraPanelElevated else VyraObsidian)
                        .border(
                            width = if (isSelected) 1.dp else 0.5.dp,
                            color = if (isSelected) VyraCyan.copy(alpha = 0.7f) else VyraBorder.copy(alpha = 0.55f)
                        )
                        .clickable { onSelectLayer(layer.id) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Fixed Track Header
                    Row(
                        modifier = Modifier
                            .width(HEADER_WIDTH)
                            .fillMaxHeight()
                            .background(VyraPanel)
                            .padding(start = 4.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(36.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (layer.visible) trackColor else VyraTextMuted)
                        )
                        Spacer(Modifier.width(5.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                layer.name,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isSelected) VyraTextPrimary else VyraTextSecondary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    layer.type.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        color = trackColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                // Compact interactive badges with accessible 48dp touch area via minimumInteractiveComponentSize
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (layer.solo) VyraAmber.copy(alpha = 0.25f) else Color.Transparent)
                                        .clickable { onUpdateLayer(layer.id, true) { it.copy(solo = !it.solo) } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "S",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            color = if (layer.solo) VyraAmber else VyraTextMuted,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                                if (isAudioCapable) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable {
                                                onUpdateLayer(layer.id, true) { l ->
                                                    val cur = l.audio ?: AudioProperties()
                                                    l.copy(audio = cur.copy(muted = !cur.muted))
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = if (isMuted) "Unmute layer" else "Mute layer",
                                            modifier = Modifier.size(13.dp),
                                            tint = if (isMuted) VyraAmber else VyraTextMuted
                                        )
                                    }
                                }
                            }
                        }
                        // Visibility & Lock controls
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(24.dp)
                                    .clickable { onUpdateLayer(layer.id, true) { it.copy(visible = !it.visible) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (layer.visible) "Hide layer" else "Show layer",
                                    modifier = Modifier.size(15.dp),
                                    tint = if (layer.visible) VyraTextSecondary else VyraTextMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(24.dp)
                                    .clickable { onUpdateLayer(layer.id, true) { it.copy(locked = !it.locked) } },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    if (layer.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                                    contentDescription = if (layer.locked) "Unlock layer" else "Lock layer",
                                    modifier = Modifier.size(13.dp),
                                    tint = if (layer.locked) VyraAmber else VyraTextMuted
                                )
                            }
                        }
                    }

                    // Scrollable Clip Lane
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(hScroll)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(totalWidthDp.dp)
                                .fillMaxHeight()
                        ) {
                            // Subtle vertical beat marker guides across tracks
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val pxMs = size.width / safeDurationMs.toFloat()
                                beatMarkersMs.forEach { bm ->
                                    if (bm in 0..safeDurationMs) {
                                        val bx = bm * pxMs
                                        drawLine(
                                            VyraAmber.copy(alpha = 0.14f),
                                            Offset(bx, 0f),
                                            Offset(bx, size.height),
                                            1f
                                        )
                                    }
                                }
                            }

                            val startFrac = (layer.startMs.toFloat() / safeDurationMs).coerceIn(0f, 1f)
                            val endFrac = (layer.endMs.toFloat() / safeDurationMs).coerceIn(startFrac, 1f)
                            val leftDp = (totalWidthDp * startFrac).dp
                            val clipWidthDp = (totalWidthDp * (endFrac - startFrac)).coerceAtLeast(36f).dp
                            val clipWidthPx = with(density) { clipWidthDp.toPx() }.coerceAtLeast(1f)

                            // Interactive Clip Bar with Left/Right Trim Handles, Audio Waveforms, and Keyframe Diamonds
                            Box(
                                modifier = Modifier
                                    .padding(start = leftDp, top = 7.dp, bottom = 7.dp)
                                    .width(clipWidthDp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(trackColor.copy(alpha = if (!layer.visible) 0.16f else if (isSelected) 0.56f else 0.34f))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) VyraCyan else trackColor.copy(alpha = 0.9f),
                                        shape = RoundedCornerShape(7.dp)
                                    )
                                    .pointerInput(layer.id, layer.locked, safeDurationMs, pxPerMs, rippleEnabled) {
                                        detectDragGestures(
                                            onDragStart = { onSelectLayer(layer.id) },
                                            onDrag = { change, drag ->
                                                if (layer.locked) return@detectDragGestures
                                                change.consume()
                                                val rawDeltaMs = (drag.x / pxPerMs).toLong()
                                                val snappedDeltaMs = snapIfNearBeat(layer.startMs + rawDeltaMs, beatMarkersMs) - layer.startMs
                                                onUpdateLayer(layer.id, false) { l ->
                                                    val maxStart = (safeDurationMs - l.durationMs).coerceAtLeast(0L)
                                                    l.copy(startMs = (l.startMs + snappedDeltaMs).coerceIn(0L, maxStart))
                                                }
                                            }
                                        )
                                    }
                            ) {
                                // Audio mini waveform bars inside Audio/Video tracks
                                if (layer.type == LayerType.AUDIO || layer.type == LayerType.VIDEO) {
                                    val samples = layer.audio?.waveformSamples.orEmpty()
                                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
                                        val barCount = (size.width / 5f).toInt().coerceIn(8, 180)
                                        val stepX = size.width / barCount
                                        val midY = size.height / 2f
                                        for (i in 0 until barCount) {
                                            val amp = if (samples.isNotEmpty()) {
                                                val idx = ((i.toFloat() / barCount) * samples.size).toInt().coerceIn(0, samples.lastIndex)
                                                samples[idx].coerceIn(0.08f, 1f)
                                            } else {
                                                (0.2f + 0.65f * abs(sin(i * 0.45f + layer.trackIndex))).coerceIn(0.1f, 0.95f)
                                            }
                                            val barH = amp * size.height * 0.85f
                                            val col = if (isMuted) VyraTextMuted.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.42f)
                                            drawLine(col, Offset(i * stepX, midY - barH / 2f), Offset(i * stepX, midY + barH / 2f), 2f)
                                        }
                                    }
                                }

                                // Clip Label
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${layer.name} · ${layer.effects.size}FX",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = Color.White,
                                            fontSize = 10.sp
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (layer.keyframes.isNotEmpty()) {
                                        Text(
                                            "${layer.keyframes.size}KF",
                                            style = MonoTimecodeStyle.copy(fontSize = 9.sp, color = VyraAmber),
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                }

                                // Keyframe Diamond Markers plotted at exact kf.timeMs
                                if (layer.keyframes.isNotEmpty()) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        layer.keyframes.forEach { kf ->
                                            val relMs = (kf.timeMs - layer.startMs).coerceIn(0L, layer.durationMs.coerceAtLeast(1L))
                                            val relFrac = relMs.toFloat() / layer.durationMs.coerceAtLeast(1L).toFloat()
                                            val kx = (relFrac * size.width).coerceIn(8f, (size.width - 8f).coerceAtLeast(8f))
                                            val isAtPlayhead = abs(kf.timeMs - playheadMs) < 60L
                                            drawDiamond(
                                                center = Offset(kx, size.height - 9f),
                                                radius = if (isAtPlayhead) 5.5f else 4.2f,
                                                fillColor = if (isAtPlayhead) VyraCyan else VyraAmber,
                                                strokeColor = Color.Black.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                }

                                // Left Trim Handle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .width(12.dp)
                                        .fillMaxHeight()
                                        .background(if (isSelected) VyraCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f))
                                        .pointerInput(layer.id, layer.locked, pxPerMs) {
                                            detectDragGestures { change, drag ->
                                                if (layer.locked) return@detectDragGestures
                                                change.consume()
                                                val deltaMs = (drag.x / pxPerMs).toLong()
                                                onUpdateLayer(layer.id, false) { l ->
                                                    val newStart = (l.startMs + deltaMs).coerceIn(0L, (l.endMs - 300L).coerceAtLeast(0L))
                                                    val shift = newStart - l.startMs
                                                    l.copy(
                                                        startMs = newStart,
                                                        durationMs = (l.durationMs - shift).coerceAtLeast(300L),
                                                        sourceStartMs = (l.sourceStartMs + shift).coerceAtLeast(0L)
                                                    )
                                                }
                                            }
                                        }
                                )

                                // Right Trim Handle
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(12.dp)
                                        .fillMaxHeight()
                                        .background(if (isSelected) VyraCyan.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f))
                                        .pointerInput(layer.id, layer.locked, safeDurationMs, pxPerMs) {
                                            detectDragGestures { change, drag ->
                                                if (layer.locked) return@detectDragGestures
                                                change.consume()
                                                val deltaMs = (drag.x / pxPerMs).toLong()
                                                onUpdateLayer(layer.id, false) { l ->
                                                    val maxDur = (safeDurationMs - l.startMs).coerceAtLeast(300L)
                                                    l.copy(durationMs = (l.durationMs + deltaMs).coerceIn(300L, maxDur))
                                                }
                                            }
                                        }
                                )
                            }

                            // Vertical Playhead Needle continuous across every row
                            val phOffsetPx = ((playheadMs.coerceIn(0L, safeDurationMs)) * pxPerMs).roundToInt()
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(phOffsetPx, 0) }
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(VyraCyan.copy(alpha = 0.9f))
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDiamond(
    center: Offset,
    radius: Float,
    fillColor: Color,
    strokeColor: Color? = null
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path, color = fillColor)
    if (strokeColor != null) {
        drawPath(path, color = strokeColor, style = Stroke(width = 1.2f))
    }
}

private fun snapIfNearBeat(targetMs: Long, beats: List<Long>, thresholdMs: Long = 80L): Long {
    val closest = beats.minByOrNull { abs(it - targetMs) } ?: return targetMs
    return if (abs(closest - targetMs) <= thresholdMs) closest else targetMs
}
