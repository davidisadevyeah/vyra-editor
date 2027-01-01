package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AudioMixSettings
import com.example.model.MusicIntelReport
import com.example.model.VelocityKeyframe
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraMagenta
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet

@Composable
fun AudioStudioScreen(
    musicReport: MusicIntelReport?,
    isAnalyzingAudio: Boolean,
    onAnalyzeAudioFile: () -> Unit,
    onSyncBeatsToTimeline: (MusicIntelReport) -> Unit,
    onApplyMix: (AudioMixSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var mix by remember { mutableStateOf(AudioMixSettings()) }
    val sfxPresets = listOf("Clean", "Cinema Boom", "Studio Vocal", "Lo-Fi Radio", "Bass Drop", "Hall Echo")

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Audio Studio", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Multitrack Mix · 5-Band EQ · Music Intelligence", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                OutlinedButton(onClick = onAnalyzeAudioFile, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Default.AudioFile, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Analyze")
                }
            }
        }

        // Music Intelligence Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = VyraCyan)
                        Text("AI Music Intelligence", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, color = VyraTextPrimary))
                        if (isAnalyzingAudio) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(18.dp).width(18.dp))
                    }
                    if (musicReport == null) {
                        Text(
                            "Select a real audio track to decode PCM waveforms and detect BPM, kicks, snares, drops, build-ups, pauses, and vocal segments on-device.",
                            style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                        )
                    } else {
                        Text("${musicReport.sourceName} · ${musicReport.bpm} BPM (${(musicReport.confidence * 100).toInt()}% conf)", style = MaterialTheme.typography.titleSmall.copy(color = VyraCyan))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatPill("Beats", musicReport.beatsMs.size.toString(), VyraCyan)
                            StatPill("Kicks", musicReport.kicksMs.size.toString(), VyraAmber)
                            StatPill("Snares", musicReport.snaresMs.size.toString(), VyraMagenta)
                            StatPill("Drops", musicReport.dropsMs.size.toString(), VyraEmerald)
                            StatPill("Build-Ups", musicReport.buildUpsMs.size.toString(), VyraViolet)
                            StatPill("Vocals", musicReport.vocalSegmentsMs.size.toString(), Color(0xFF3B82F6))
                        }
                        // Energy curve canvas
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(95.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF06070A))
                        ) {
                            val pts = musicReport.energyCurve
                            if (pts.size >= 2) {
                                val step = size.width / (pts.size - 1)
                                val energyPath = Path().apply {
                                    moveTo(0f, size.height)
                                    pts.forEachIndexed { idx, p -> lineTo(idx * step, size.height * (1f - p.energy)) }
                                    lineTo(size.width, size.height)
                                }
                                drawPath(energyPath, VyraCyan.copy(alpha = 0.25f))
                                val bassPath = Path().apply {
                                    pts.forEachIndexed { idx, p ->
                                        val y = size.height * (1f - p.bass)
                                        if (idx == 0) moveTo(0f, y) else lineTo(idx * step, y)
                                    }
                                }
                                drawPath(bassPath, VyraAmber, style = Stroke(2.2f))
                                val dur = musicReport.durationMs.coerceAtLeast(1L).toFloat()
                                musicReport.dropsMs.forEach { d ->
                                    val x = (d / dur).coerceIn(0f, 1f) * size.width
                                    drawLine(VyraEmerald, Offset(x, 0f), Offset(x, size.height), strokeWidth = 3f)
                                }
                            }
                        }
                        Button(
                            onClick = { onSyncBeatsToTimeline(musicReport) },
                            colors = ButtonDefaults.buttonColors(containerColor = VyraEmerald, contentColor = Color(0xFF001F14)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.Sync, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sync ${musicReport.beatsMs.size} Beats & Drops to Timeline")
                        }
                    }
                }
            }
        }

        // SFX Presets
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sfxPresets.forEach { p ->
                    FilterChip(
                        selected = mix.sfxPreset == p,
                        onClick = {
                            mix = when (p) {
                                "Cinema Boom" -> mix.copy(sfxPreset = p, eqLowDb = 6f, reverbWet = 0.35f, compressorEnabled = true)
                                "Studio Vocal" -> mix.copy(sfxPreset = p, eqMidDb = 3f, eqHighDb = 2.5f, noiseReduction = 0.5f, compressorEnabled = true)
                                "Lo-Fi Radio" -> mix.copy(sfxPreset = p, eqLowDb = -5f, eqHighDb = -6f, stereoWidth = 0.6f)
                                "Bass Drop" -> mix.copy(sfxPreset = p, eqLowDb = 8f, eqLowMidDb = 2f, duckingAmount = 0.45f)
                                "Hall Echo" -> mix.copy(sfxPreset = p, reverbWet = 0.65f, delayWet = 0.32f)
                                else -> AudioMixSettings(sfxPreset = p)
                            }
                        },
                        label = { Text(p) }
                    )
                }
            }
        }

        // 5-Band EQ & Dynamics
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("5-Band Equalizer & Dynamics", style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary))
                    MixSlider("Master Gain (dB)", mix.masterGainDb, -18f..12f) { mix = mix.copy(masterGainDb = it) }
                    MixSlider("60Hz Low", mix.eqLowDb, -12f..12f) { mix = mix.copy(eqLowDb = it) }
                    MixSlider("250Hz Low-Mid", mix.eqLowMidDb, -12f..12f) { mix = mix.copy(eqLowMidDb = it) }
                    MixSlider("1kHz Mid", mix.eqMidDb, -12f..12f) { mix = mix.copy(eqMidDb = it) }
                    MixSlider("4kHz High-Mid", mix.eqHighMidDb, -12f..12f) { mix = mix.copy(eqHighMidDb = it) }
                    MixSlider("12kHz Air", mix.eqHighDb, -12f..12f) { mix = mix.copy(eqHighDb = it) }
                    MixSlider("Reverb Wet", mix.reverbWet, 0f..1f) { mix = mix.copy(reverbWet = it) }
                    MixSlider("Delay Wet", mix.delayWet, 0f..1f) { mix = mix.copy(delayWet = it) }
                    MixSlider("Stereo Width", mix.stereoWidth, 0f..2f) { mix = mix.copy(stereoWidth = it) }
                    MixSlider("Noise Reduction", mix.noiseReduction, 0f..1f) { mix = mix.copy(noiseReduction = it) }
                    MixSlider("Auto Ducking", mix.duckingAmount, 0f..1f) { mix = mix.copy(duckingAmount = it) }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Compressor (-18dB · 3:1)", color = VyraTextPrimary)
                        Switch(checked = mix.compressorEnabled, onCheckedChange = { mix = mix.copy(compressorEnabled = it) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Loudness Normalization (-14 LUFS)", color = VyraTextPrimary)
                        Switch(checked = mix.normalized, onCheckedChange = { mix = mix.copy(normalized = it) })
                    }
                    Button(
                        onClick = { onApplyMix(mix) },
                        colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Apply Mix to Selected Audio Layer") }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = color))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
    }
}

@Composable
private fun MixSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
            Text("%.1f".format(value), style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun VelocityStudioScreen(
    onApplyVelocityCurve: (List<VelocityKeyframe>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var preset by remember { mutableStateOf("Hero Ramp") }
    var points by remember {
        mutableStateOf(
            listOf(
                VelocityKeyframe(position = 0f, speed = 1f),
                VelocityKeyframe(position = 0.25f, speed = 3.2f),
                VelocityKeyframe(position = 0.52f, speed = 0.35f),
                VelocityKeyframe(position = 0.78f, speed = 2.8f),
                VelocityKeyframe(position = 1f, speed = 1f)
            )
        )
    }

    val presets = listOf(
        "Hero Ramp" to listOf(VelocityKeyframe(position = 0f, speed = 1f), VelocityKeyframe(position = 0.25f, speed = 3.2f), VelocityKeyframe(position = 0.52f, speed = 0.35f), VelocityKeyframe(position = 0.78f, speed = 2.8f), VelocityKeyframe(position = 1f, speed = 1f)),
        "Smooth Slow-Mo" to listOf(VelocityKeyframe(position = 0f, speed = 1.5f), VelocityKeyframe(position = 0.4f, speed = 0.25f), VelocityKeyframe(position = 0.7f, speed = 0.25f), VelocityKeyframe(position = 1f, speed = 1.5f)),
        "Reverse Punch" to listOf(VelocityKeyframe(position = 0f, speed = 2f), VelocityKeyframe(position = 0.45f, speed = -1.2f), VelocityKeyframe(position = 0.8f, speed = 3f), VelocityKeyframe(position = 1f, speed = 1f)),
        "Freeze Hit" to listOf(VelocityKeyframe(position = 0f, speed = 2f), VelocityKeyframe(position = 0.4f, speed = 0f, isFreeze = true), VelocityKeyframe(position = 0.65f, speed = 0f, isFreeze = true), VelocityKeyframe(position = 1f, speed = 2.2f))
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Speed, contentDescription = null, tint = VyraCyan)
                Column {
                    Text("Velocity & Time Remapping", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Custom Speed Ramps · Reverse · Freeze Frames", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
            }
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { (name, list) ->
                    FilterChip(selected = preset == name, onClick = { preset = name; points = list }, label = { Text(name) })
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF06070A))
                    ) {
                        val minS = -2f
                        val maxS = 5f
                        fun sy(speed: Float): Float = size.height * (1f - ((speed - minS) / (maxS - minS)).coerceIn(0f, 1f))
                        val zeroY = sy(0f)
                        val oneY = sy(1f)
                        drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, oneY), Offset(size.width, oneY), strokeWidth = 1.5f)
                        drawLine(VyraMagenta.copy(alpha = 0.25f), Offset(0f, zeroY), Offset(size.width, zeroY), strokeWidth = 1.5f)

                        val path = Path()
                        points.sortedBy { it.position }.forEachIndexed { idx, kf ->
                            val x = kf.position * size.width
                            val y = sy(kf.speed)
                            if (idx == 0) path.moveTo(x, y) else {
                                val prev = points[idx - 1]
                                val px = prev.position * size.width
                                val py = sy(prev.speed)
                                path.cubicTo((px + x) / 2f, py, (px + x) / 2f, y, x, y)
                            }
                        }
                        drawPath(path, VyraCyan, style = Stroke(4f))
                        points.forEach { kf ->
                            drawCircle(if (kf.isFreeze) VyraAmber else VyraCyan, 8f, Offset(kf.position * size.width, sy(kf.speed)))
                        }
                    }

                    points.forEachIndexed { idx, kf ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("KF ${idx + 1}", style = MaterialTheme.typography.labelMedium.copy(color = VyraCyan), modifier = Modifier.width(42.dp))
                            Slider(
                                value = kf.speed,
                                onValueChange = { nv ->
                                    points = points.toMutableList().also { it[idx] = kf.copy(speed = nv, isFreeze = kotlin.math.abs(nv) < 0.05f) }
                                },
                                valueRange = -2f..5f,
                                modifier = Modifier.weight(1f)
                            )
                            Text(if (kf.isFreeze) "FRZ" else "%.1fx".format(kf.speed), style = MaterialTheme.typography.labelSmall.copy(color = VyraTextPrimary), modifier = Modifier.width(44.dp))
                        }
                    }

                    Button(
                        onClick = { onApplyVelocityCurve(points, preset) },
                        colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Bake Velocity Keyframes to Selected Layer") }
                }
            }
        }
    }
}
