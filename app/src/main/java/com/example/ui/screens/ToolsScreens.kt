package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.BatchTaskItem
import com.example.model.RenderJob
import com.example.model.RenderJobStatus
import com.example.model.ScreenRecordingItem
import com.example.studio.ScreenRecordingService
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary

@Composable
fun ScreenRecorderScreen(
    recordings: List<ScreenRecordingItem>,
    onImportToTimeline: (ScreenRecordingItem) -> Unit,
    onDeleteRecording: (ScreenRecordingItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isRecording by ScreenRecordingService.isRecording.collectAsStateWithLifecycle()
    val serviceError by ScreenRecordingService.statusError.collectAsStateWithLifecycle()
    var recordAudio by remember { mutableStateOf(false) }
    var targetFps by remember { mutableIntStateOf(30) }
    var resolution by remember { mutableStateOf("720x1280") }

    val projLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK && res.data != null) {
            val dims = resolution.split("x")
            val intent = Intent(context, ScreenRecordingService::class.java).apply {
                action = ScreenRecordingService.ACTION_START
                putExtra(ScreenRecordingService.EXTRA_RESULT_CODE, res.resultCode)
                putExtra(ScreenRecordingService.EXTRA_RESULT_DATA, res.data)
                putExtra(ScreenRecordingService.EXTRA_WIDTH, dims[0].toInt())
                putExtra(ScreenRecordingService.EXTRA_HEIGHT, dims[1].toInt())
                putExtra(ScreenRecordingService.EXTRA_FPS, targetFps)
                putExtra(ScreenRecordingService.EXTRA_AUDIO, recordAudio)
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projLauncher.launch(mpm.createScreenCaptureIntent())
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.RadioButtonChecked, contentDescription = null, tint = Color(0xFFEF4444))
                Column {
                    Text("Screen Recording Studio", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Play-compliant MediaProjection Foreground Service", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("720x1280", "1080x1920").forEach { r -> FilterChip(selected = resolution == r, onClick = { resolution = r }, label = { Text(r) }) }
                        listOf(30, 60).forEach { f -> FilterChip(selected = targetFps == f, onClick = { targetFps = f }, label = { Text("${f}fps") }) }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Capture Microphone Audio", color = VyraTextPrimary)
                        Switch(checked = recordAudio, onCheckedChange = { recordAudio = it })
                    }
                    serviceError?.let { Text(it, style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFEF4444))) }
                    Button(
                        onClick = {
                            if (isRecording) {
                                context.startService(Intent(context, ScreenRecordingService::class.java).apply { action = ScreenRecordingService.ACTION_STOP })
                            } else if (recordAudio && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                                ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) {
                                micLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                            } else {
                                val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                projLauncher.launch(mpm.createScreenCaptureIntent())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (isRecording) Color(0xFFEF4444) else VyraCyan, contentColor = if (isRecording) Color.White else Color(0xFF001F26)),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(if (isRecording) Icons.Default.Stop else Icons.Default.RadioButtonChecked, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isRecording) "Stop & Save Recording" else "Start Screen Recording")
                    }
                }
            }
        }

        item { Text("Recording Library (${recordings.size})", style = MaterialTheme.typography.titleMedium.copy(color = VyraTextPrimary)) }
        if (recordings.isEmpty()) {
            item { Text("No recordings captured yet.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)) }
        }
        items(recordings, key = { it.id }) { rec ->
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rec.fileName, color = VyraTextPrimary, style = MaterialTheme.typography.titleSmall)
                        Text("${rec.width}×${rec.height} · ${rec.fps}fps · ${rec.durationMs / 1000}s · ${rec.sizeBytes / 1024} KB", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    }
                    OutlinedButton(onClick = { onImportToTimeline(rec) }, modifier = Modifier.height(48.dp)) { Text("Timeline") }
                    IconButton(onClick = { onDeleteRecording(rec) }) { Icon(Icons.Default.Delete, contentDescription = "Delete recording", tint = Color(0xFFEF4444)) }
                }
            }
        }
    }
}

@Composable
fun BatchProcessorScreen(
    items: List<BatchTaskItem>,
    isRunning: Boolean,
    onPickBatchImages: (String, String) -> Unit,
    onRunBatch: () -> Unit,
    onClearBatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var op by remember { mutableStateOf("RESIZE") }
    var targetValue by remember { mutableStateOf("1080x1920") }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("Batch Processing Queue", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                Text("Real batch resize, rename, and PNG/JPEG/WEBP conversion", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("RESIZE", "CONVERT", "RENAME").forEach { m ->
                            FilterChip(
                                selected = op == m,
                                onClick = {
                                    op = m
                                    targetValue = when (m) {
                                        "RESIZE" -> "1080x1920"
                                        "CONVERT" -> "WEBP"
                                        else -> "vyra_batch_asset"
                                    }
                                },
                                label = { Text(m) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val opts = when (op) {
                            "RESIZE" -> listOf("1080x1920", "1920x1080", "1080x1080")
                            "CONVERT" -> listOf("PNG", "JPEG", "WEBP")
                            else -> listOf("vyra_export", "social_cover")
                        }
                        opts.forEach { v -> FilterChip(selected = targetValue == v, onClick = { targetValue = v }, label = { Text(v) }) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onPickBatchImages(op, targetValue) }, modifier = Modifier.weight(1f).height(48.dp)) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add Images")
                        }
                        Button(
                            onClick = onRunBatch,
                            enabled = !isRunning && items.any { it.status == "READY" },
                            colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26)),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isRunning) "Running…" else "Run Queue")
                        }
                    }
                    if (items.isNotEmpty()) {
                        OutlinedButton(onClick = onClearBatch, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Clear Queue") }
                    }
                }
            }
        }

        items(items, key = { it.id }) { task ->
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.fileName, color = VyraTextPrimary)
                        Text("${task.operation} → ${task.targetValue}", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    }
                    Text(task.status, style = MaterialTheme.typography.labelSmall.copy(color = if (task.status == "DONE") VyraEmerald else VyraAmber))
                }
            }
        }
    }
}

@Composable
fun RenderManagerScreen(
    jobs: List<RenderJob>,
    onEnqueuePreset: (String, Int, Int, Int, Int, Boolean) -> Unit,
    onStartQueue: () -> Unit,
    onRetryJob: (RenderJob) -> Unit,
    onDeleteJob: (RenderJob) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = listOf(
        Triple("Social 1080p Vertical", 1080 to 1920, 60 to 12),
        Triple("YouTube 1080p", 1920 to 1080, 60 to 16),
        Triple("Draft Fast Preview", 720 to 1280, 30 to 6),
        Triple("Square Master", 1080 to 1080, 30 to 10)
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.MovieCreation, contentDescription = null, tint = VyraAmber)
                Column {
                    Text("Advanced Render Manager", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Multi-job MediaCodec MP4 Queue · Retry · History", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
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
                    Text("Add Active Project to Render Queue", style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary))
                    presets.forEach { (label, res, spec) ->
                        OutlinedButton(
                            onClick = { onEnqueuePreset(label, res.first, res.second, spec.first, spec.second, false) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("$label · ${res.first}×${res.second} · ${spec.first}fps · ${spec.second}Mbps")
                        }
                    }
                    Button(
                        onClick = onStartQueue,
                        enabled = jobs.any { it.status == RenderJobStatus.QUEUED },
                        colors = ButtonDefaults.buttonColors(containerColor = VyraAmber, contentColor = Color(0xFF261700)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Process Queued Jobs") }
                }
            }
        }

        items(jobs, key = { it.id }) { job ->
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${job.projectName} · ${job.presetName}", color = VyraTextPrimary, style = MaterialTheme.typography.titleSmall)
                            Text("${job.width}×${job.height} @ ${job.fps}fps · ${job.codec} · ${job.bitrateMbps}Mbps", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                        }
                        Text(
                            job.status.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = when (job.status) {
                                    RenderJobStatus.COMPLETED -> VyraEmerald
                                    RenderJobStatus.FAILED -> Color(0xFFEF4444)
                                    RenderJobStatus.RENDERING -> VyraCyan
                                    else -> VyraAmber
                                }
                            )
                        )
                    }
                    if (job.status == RenderJobStatus.RENDERING) {
                        LinearProgressIndicator(progress = { job.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    }
                    job.outputPath?.let { Text("Saved: $it", style = MaterialTheme.typography.labelSmall.copy(color = VyraEmerald)) }
                    job.errorMessage?.let { Text(it, style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFEF4444))) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (job.status == RenderJobStatus.FAILED) {
                            OutlinedButton(onClick = { onRetryJob(job) }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Default.Refresh, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Retry")
                            }
                        }
                        IconButton(onClick = { onDeleteJob(job) }) { Icon(Icons.Default.Delete, contentDescription = "Remove job", tint = VyraTextSecondary) }
                    }
                }
            }
        }
    }
}
