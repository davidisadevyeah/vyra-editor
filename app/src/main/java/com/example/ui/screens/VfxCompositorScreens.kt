package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.engine.NodeCompositorEngine
import com.example.model.MotionTrackData
import com.example.model.NodeConnection
import com.example.model.NodeGraph
import com.example.model.NodeType
import com.example.model.RotoMaskData
import com.example.model.RotoVertex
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
import kotlin.math.roundToInt

@Composable
fun NodeCompositorScreen(
    graph: NodeGraph,
    onUpdateGraph: (NodeGraph) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedNodeId by remember(graph.id) { mutableStateOf(graph.nodes.firstOrNull()?.id) }
    var connectFromId by remember { mutableStateOf<String?>(null) }

    val previewBitmap = remember(graph) {
        NodeCompositorEngine.evaluateGraph(graph, 420, 236, System.currentTimeMillis() % 4000L)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Node-Based Compositor", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                Text("Live DAG Pipeline · ${graph.nodes.size} nodes · ${graph.connections.size} links", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
            }
        }

        // Live rendered output from the DAG
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Node Compositor Output",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    "LIVE DAG OUTPUT",
                    style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Add Node Strip
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NodeType.entries.filter { it != NodeType.OUTPUT }.forEach { nt ->
                    FilterChip(
                        selected = false,
                        onClick = { onUpdateGraph(NodeCompositorEngine.addNode(graph, nt)) },
                        label = { Text("+ ${nt.badge}") }
                    )
                }
            }
        }

        // Interactive Graph Canvas
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF07090E))
                    .border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val map = graph.nodes.associateBy { it.id }
                    graph.connections.forEach { conn ->
                        val a = map[conn.fromNodeId] ?: return@forEach
                        val b = map[conn.toNodeId] ?: return@forEach
                        val start = Offset(a.x * size.width, a.y * size.height)
                        val end = Offset(b.x * size.width, b.y * size.height)
                        val p = Path().apply {
                            moveTo(start.x, start.y)
                            cubicTo((start.x + end.x) / 2f, start.y, (start.x + end.x) / 2f, end.y, end.x, end.y)
                        }
                        drawPath(p, VyraCyan.copy(alpha = 0.7f), style = Stroke(3.5f))
                    }
                }
                graph.nodes.forEach { node ->
                    val accent = runCatching { Color(android.graphics.Color.parseColor(node.type.accentHex)) }.getOrDefault(VyraCyan)
                    val isSel = node.id == selectedNodeId
                    val isConnectSrc = node.id == connectFromId
                    Column(
                        modifier = Modifier
                            .offset { IntOffset((node.x * 260).roundToInt().dp.roundToPx() - 28.dp.roundToPx(), (node.y * 195).roundToInt().dp.roundToPx()) }
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) VyraPanelElevated else VyraPanel)
                            .border(
                                width = if (isSel || isConnectSrc) 2.dp else 1.dp,
                                color = if (isConnectSrc) VyraAmber else if (isSel) VyraCyan else accent.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                val src = connectFromId
                                if (src != null && src != node.id) {
                                    val newConn = NodeConnection(fromNodeId = src, toNodeId = node.id)
                                    onUpdateGraph(graph.copy(connections = graph.connections + newConn))
                                    connectFromId = null
                                } else {
                                    selectedNodeId = node.id
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(node.type.badge, style = MaterialTheme.typography.labelSmall.copy(color = accent, fontWeight = FontWeight.Bold))
                        Text(node.label.take(10), style = MaterialTheme.typography.labelSmall.copy(color = VyraTextPrimary))
                    }
                }
            }
        }

        // Selected Node Inspector
        item {
            val node = graph.nodes.firstOrNull { it.id == selectedNodeId }
            if (node != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyraPanel),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${node.label} (${node.type.label})", style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary))
                            Switch(
                                checked = node.enabled,
                                onCheckedChange = { en ->
                                    onUpdateGraph(graph.copy(nodes = graph.nodes.map { if (it.id == node.id) it.copy(enabled = en) else it }))
                                }
                            )
                        }
                        Slider(
                            value = node.paramA,
                            onValueChange = { v -> onUpdateGraph(graph.copy(nodes = graph.nodes.map { if (it.id == node.id) it.copy(paramA = v) else it })) },
                            valueRange = 0.1f..2.2f
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { connectFromId = if (connectFromId == node.id) null else node.id },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (connectFromId == node.id) "Tap Target…" else "Link Out")
                            }
                            if (node.type != NodeType.OUTPUT) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateGraph(
                                            graph.copy(
                                                nodes = graph.nodes.filterNot { it.id == node.id },
                                                connections = graph.connections.filterNot { it.fromNodeId == node.id || it.toNodeId == node.id }
                                            )
                                        )
                                        selectedNodeId = graph.nodes.firstOrNull { it.id != node.id }?.id
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Remove") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MotionTrackerScreen(
    trackData: MotionTrackData?,
    isTracking: Boolean,
    onRunTrackOnVideo: (Float, Float) -> Unit,
    onSmoothTrack: (Float) -> Unit,
    onAttachToLayer: (MotionTrackData) -> Unit,
    modifier: Modifier = Modifier
) {
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var targetY by remember { mutableFloatStateOf(0.45f) }
    var smoothing by remember { mutableFloatStateOf(0.35f) }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.TrackChanges, contentDescription = null, tint = VyraMagenta)
                Column {
                    Text("Advanced Motion Tracking", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Real SAD Block-Matching · Stabilization · Layer Attach", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF070A10))
                    .border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            targetX = (offset.x / size.width).coerceIn(0.05f, 0.95f)
                            targetY = (offset.y / size.height).coerceIn(0.05f, 0.95f)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Grid
                    for (i in 1..3) {
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(size.width * i / 4f, 0f), Offset(size.width * i / 4f, size.height))
                        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, size.height * i / 4f), Offset(size.width, size.height * i / 4f))
                    }
                    // Motion path
                    trackData?.points?.let { pts ->
                        if (pts.size >= 2) {
                            val path = Path().apply {
                                pts.forEachIndexed { idx, p ->
                                    val px = p.x * size.width
                                    val py = p.y * size.height
                                    if (idx == 0) moveTo(px, py) else lineTo(px, py)
                                }
                            }
                            drawPath(path, VyraEmerald, style = Stroke(3.5f))
                            pts.forEach { p ->
                                drawCircle(VyraCyan, 4.5f, Offset(p.x * size.width, p.y * size.height))
                            }
                        }
                    }
                    // Crosshair target
                    val tx = targetX * size.width
                    val ty = targetY * size.height
                    drawCircle(VyraMagenta, 24f, Offset(tx, ty), style = Stroke(2.5f))
                    drawLine(VyraMagenta, Offset(tx - 32f, ty), Offset(tx + 32f, ty), strokeWidth = 2f)
                    drawLine(VyraMagenta, Offset(tx, ty - 32f), Offset(tx, ty + 32f), strokeWidth = 2f)
                }
                Text(
                    "Tap to place tracker anchor (${(targetX * 100).toInt()}%, ${(targetY * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp)
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onRunTrackOnVideo(targetX, targetY) },
                        enabled = !isTracking,
                        colors = ButtonDefaults.buttonColors(containerColor = VyraMagenta, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        if (isTracking) CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
                        else Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isTracking) "Tracking Frames…" else "Pick Video & Track Point")
                    }
                    Text("Stabilization / Smoothing (${(smoothing * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    Slider(value = smoothing, onValueChange = { smoothing = it; onSmoothTrack(it) }, valueRange = 0f..0.9f)
                    if (trackData != null) {
                        Text("Solved ${trackData.points.size} keyframes · avg conf ${(trackData.points.map { it.confidence }.average() * 100).toInt()}%", style = MaterialTheme.typography.labelMedium.copy(color = VyraEmerald))
                        OutlinedButton(
                            onClick = { onAttachToLayer(trackData) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.AttachFile, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Attach Motion Path to Selected Layer")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RotoStudioScreen(
    onApplyMask: (RotoMaskData) -> Unit,
    modifier: Modifier = Modifier
) {
    var mask by remember { mutableStateOf(RotoMaskData()) }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Rotoscoping & Mask Studio", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                Text("Tap canvas to add bezier contour vertices · Feather & Refine", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0D14))
                    .border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
                    .pointerInput(mask.vertices) {
                        detectTapGestures { offset ->
                            val v = RotoVertex((offset.x / size.width).coerceIn(0.03f, 0.97f), (offset.y / size.height).coerceIn(0.03f, 0.97f))
                            mask = mask.copy(vertices = (mask.vertices + v).takeLast(12))
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val pts = mask.vertices
                    if (pts.size >= 3) {
                        val path = Path().apply {
                            pts.forEachIndexed { idx, v ->
                                val x = v.x * size.width
                                val y = v.y * size.height
                                if (idx == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        drawPath(path, if (mask.inverted) VyraMagenta.copy(alpha = 0.25f) else VyraCyan.copy(alpha = 0.28f))
                        drawPath(path, VyraCyan, style = Stroke(3f))
                    }
                    pts.forEach { v ->
                        drawCircle(VyraAmber, 9f, Offset(v.x * size.width, v.y * size.height))
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ADD", "SUBTRACT", "INTERSECT").forEach { m ->
                            FilterChip(selected = mask.mode == m, onClick = { mask = mask.copy(mode = m) }, label = { Text(m) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Invert Mask", color = VyraTextPrimary)
                        Switch(checked = mask.inverted, onCheckedChange = { mask = mask.copy(inverted = it) })
                    }
                    GradeSlider("Feather", mask.feather, 0f..1f) { mask = mask.copy(feather = it) }
                    GradeSlider("Expansion", mask.expansion, -0.5f..0.5f) { mask = mask.copy(expansion = it) }
                    GradeSlider("Edge Refinement", mask.edgeRefinement, 0f..1f) { mask = mask.copy(edgeRefinement = it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { mask = RotoMaskData() }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Reset Points") }
                        Button(
                            onClick = { onApplyMask(mask) },
                            colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Apply Mask") }
                    }
                }
            }
        }
    }
}
