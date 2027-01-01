package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.engine.ExportConfig
import com.example.engine.ExportEngine
import com.example.engine.ExportProgress
import com.example.engine.ExportResult
import com.example.importers.AfterEffectsAepImporter
import com.example.model.ImportCompatibilityReport
import com.example.model.LayerType
import com.example.model.ShapeLibrary
import com.example.ui.components.StatusBadge
import com.example.ui.components.layerTrackColor
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCanvasVoid
import com.example.ui.theme.VyraCrimson
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary

@Composable
fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Int, Int, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf("VYRA Edit") }
    var resPreset by remember { mutableStateOf("9:16 1080p") }
    var fps by remember { mutableIntStateOf(60) }
    var durationSec by remember { mutableIntStateOf(12) }

    val (w, h) = when (resPreset) {
        "16:9 1080p" -> 1920 to 1080
        "1:1 1080" -> 1080 to 1080
        "9:16 4K" -> 2160 to 3840
        else -> 1080 to 1920
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project Name") }, singleLine = true)
                Text("Resolution", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("9:16 1080p", "16:9 1080p", "1:1 1080", "9:16 4K").forEach { r ->
                        FilterChip(selected = resPreset == r, onClick = { resPreset = r }, label = { Text(r, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                Text("Frame Rate", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(24, 30, 60).forEach { f ->
                        FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text("${f} FPS") })
                    }
                }
                Text("Duration: ${durationSec}s", style = MaterialTheme.typography.labelMedium)
                Slider(value = durationSec.toFloat(), onValueChange = { durationSec = it.toInt() }, valueRange = 4f..60f)
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name, w, h, fps, durationSec); onDismiss() }) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddLayerDialog(
    onDismiss: () -> Unit,
    onSelectType: (LayerType) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Layer to Timeline") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LayerType.entries.forEach { t ->
                    val accent = layerTrackColor(t)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(VyraPanelElevated)
                            .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable { onSelectType(t); onDismiss() }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(t.label, style = MaterialTheme.typography.titleSmall)
                        StatusBadge(t.badge, accent)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ShapePickerDialog(
    onDismiss: () -> Unit,
    onSelectShape: (String, String) -> Unit
) {
    var category by remember { mutableStateOf("All") }
    val items = remember(category) { ShapeLibrary.byCategory(category) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Shape Library (${ShapeLibrary.allShapes.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = category == "All", onClick = { category = "All" }, label = { Text("All") })
                    ShapeLibrary.categories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.height(280.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(items, key = { it.id }) { s ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(VyraPanelElevated)
                                .border(1.dp, VyraBorder, RoundedCornerShape(8.dp))
                                .clickable { onSelectShape(s.id, s.category); onDismiss() }
                                .padding(10.dp)
                        ) {
                            Text(s.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            Text(s.category, style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ExportDialog(
    isExporting: Boolean,
    progress: ExportProgress?,
    result: ExportResult?,
    onStartExport: (ExportConfig) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hevcSupported = remember { ExportEngine.supportsHevcEncoder() }
    var resolution by remember { mutableStateOf("1080p") }
    var fps by remember { mutableIntStateOf(30) }
    var codec by remember { mutableStateOf("H.264") }
    var bitrateMbps by remember { mutableIntStateOf(12) }

    val (w, h) = when (resolution) {
        "720p" -> 720 to 1280
        "1440p" -> 1440 to 2560
        "4K" -> 2160 to 3840
        else -> 1080 to 1920
    }

    AlertDialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        title = { Text("Export MP4 Video") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isExporting && progress != null) {
                    Text(progress.statusText, style = MaterialTheme.typography.bodySmall.copy(color = VyraCyan))
                    LinearProgressIndicator(progress = { progress.progress }, modifier = Modifier.fillMaxWidth())
                    Text("${(progress.progress * 100).toInt()}% · Frame ${progress.currentFrame}/${progress.totalFrames}", style = MaterialTheme.typography.labelSmall)
                } else if (result != null) {
                    if (result.success) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint = VyraEmerald)
                            Spacer(Modifier.width(8.dp))
                            Text("Export saved to Movies/VYRA Studio", style = MaterialTheme.typography.titleSmall)
                        }
                        Text("Size: ${result.fileSizeBytes / 1024} KB", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                        result.outputUri?.let { uri ->
                            OutlinedButton(onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(Intent.createChooser(send, "Share MP4")) }
                            }) {
                                Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Export")
                            }
                        }
                    } else {
                        Text(result.errorMessage ?: "Export failed.", style = MaterialTheme.typography.bodySmall.copy(color = VyraCrimson))
                    }
                } else {
                    Text("Resolution", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("720p", "1080p", "1440p", "4K").forEach { r ->
                            FilterChip(selected = resolution == r, onClick = { resolution = r }, label = { Text(r, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Text("Frame Rate", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(24, 30, 60).forEach { f ->
                            FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text("$f FPS") })
                        }
                    }
                    Text("Codec", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = codec == "H.264", onClick = { codec = "H.264" }, label = { Text("H.264 (AVC)") })
                        FilterChip(selected = codec == "H.265", enabled = hevcSupported, onClick = { codec = "H.265" }, label = { Text(if (hevcSupported) "H.265 (HEVC)" else "H.265 N/A") })
                    }
                    Text("Bitrate: $bitrateMbps Mbps", style = MaterialTheme.typography.labelMedium)
                    Slider(value = bitrateMbps.toFloat(), onValueChange = { bitrateMbps = it.toInt() }, valueRange = 4f..40f)
                }
            }
        },
        confirmButton = {
            if (isExporting) {
                Button(onClick = onCancel, colors = ButtonDefaults.buttonColors(containerColor = VyraCrimson)) { Text("Cancel Export") }
            } else if (result != null) {
                Button(onClick = onDismiss) { Text("Done") }
            } else {
                Button(onClick = { onStartExport(ExportConfig(resolution, w, h, fps, codec, bitrateMbps)) }) { Text("Render MP4") }
            }
        },
        dismissButton = {
            if (!isExporting && result == null) TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun ImportReportDialog(
    report: ImportCompatibilityReport,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compatibility Report") },
        text = {
            Column(modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusBadge("${report.sourceFormat} · ${report.fileName}", VyraCyan)
                Text("Imported ${report.importedLayersCount} layer(s), ${report.importedKeyframesCount} keyframe(s), ${report.importedEffectsCount} effect(s).", style = MaterialTheme.typography.bodySmall)
                if (report.importedFeatures.isNotEmpty()) {
                    Text("Reconstructed Features", style = MaterialTheme.typography.titleSmall.copy(color = VyraEmerald))
                    report.importedFeatures.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)) }
                }
                if (report.unsupportedEffects.isNotEmpty()) {
                    Text("Unsupported Items", style = MaterialTheme.typography.titleSmall.copy(color = VyraCrimson))
                    report.unsupportedEffects.forEach { u ->
                        val alt = report.alternatives[u]
                        Text("• $u" + if (alt != null) " → Try: $alt" else "", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    }
                }
                if (report.missingMedia.isNotEmpty()) {
                    Text("Missing Media (Relink in Media tab)", style = MaterialTheme.typography.titleSmall.copy(color = VyraAmber))
                    report.missingMedia.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)) }
                }
                if (report.warnings.isNotEmpty()) {
                    Text("Notes & Warnings", style = MaterialTheme.typography.titleSmall.copy(color = VyraAmber))
                    report.warnings.forEach { w ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.WarningAmber, null, tint = VyraAmber, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(w, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Open in Editor") } }
    )
}

@Composable
fun AeCompanionScriptDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val script = AfterEffectsAepImporter.companionExtendScriptJsx
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("After Effects Bridge (.jsx)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Run this ExtendScript inside Adobe After Effects (File > Scripts > Run Script File) to export compositions, layers, transforms, text, and effects into VYRA Interchange JSON.",
                    style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(VyraCanvasVoid)
                        .border(1.dp, VyraBorder, RoundedCornerShape(8.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    Text(script, style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("VYRA AE Bridge JSX", script))
                onDismiss()
            }) {
                Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Script")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
