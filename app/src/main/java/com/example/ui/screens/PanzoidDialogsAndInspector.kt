package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PanzoidCameraPreset
import com.example.model.PanzoidExportFormat
import com.example.model.PanzoidImportReport
import com.example.model.PanzoidMaterialType
import com.example.model.PanzoidProject
import com.example.panzoid.PanzoidExportEngine
import com.example.panzoid.PanzoidExportResult
import com.example.ui.theme.MonoTimecodeStyle
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextMuted
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary

private val SWATCH_HEXES = listOf(
    "#00E5FF", "#3B82F6", "#8B5CF6", "#EC4899",
    "#EF4444", "#F59E0B", "#10B981", "#FFFFFF", "#E2E8F0"
)

private val FONT_OPTIONS = listOf("Space Grotesk", "Inter", "JetBrains Mono")
private val PARTICLE_STYLES = listOf("SPARKS", "EMBERS", "STARS", "BOKEH")

@Composable
fun PanzoidInspectorTabs(
    project: PanzoidProject,
    onMutate: (Boolean, (PanzoidProject) -> PanzoidProject) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Text & Font", "Materials", "Camera & Light", "Anim & Particles", "BG & FX")
    val obj = project.objects.firstOrNull()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = tab == idx,
                    onClick = { tab = idx },
                    label = { Text(label, maxLines = 1) }
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (obj == null) {
                Text("No 3D objects in this scene.", color = VyraTextSecondary)
                return@Column
            }

            when (tab) {
                0 -> {
                    OutlinedTextField(
                        value = obj.text,
                        onValueChange = { txt ->
                            onMutate(false) { p ->
                                p.copy(objects = p.objects.mapIndexed { i, o -> if (i == 0) o.copy(text = txt) else o })
                            }
                        },
                        label = { Text("3D Text / Watermark Content") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("panzoid_text_input")
                    )
                    Text("Font Family", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FONT_OPTIONS.forEach { font ->
                            FilterChip(
                                selected = obj.fontFamily.equals(font, true),
                                onClick = {
                                    onMutate(true) { p ->
                                        p.copy(objects = p.objects.mapIndexed { i, o -> if (i == 0) o.copy(fontFamily = font) else o })
                                    }
                                },
                                label = { Text(font, maxLines = 1) }
                            )
                        }
                    }
                    InspectorSlider("Font Size", obj.fontSize, 24f..110f, "${obj.fontSize.toInt()}px") { v ->
                        onMutate(false) { p -> p.copy(objects = p.objects.mapIndexed { i, o -> if (i == 0) o.copy(fontSize = v) else o }) }
                    }
                    InspectorSlider("3D Extrusion Depth", obj.extrudeDepth, 0f..32f, "${obj.extrudeDepth.toInt()} layers") { v ->
                        onMutate(false) { p -> p.copy(objects = p.objects.mapIndexed { i, o -> if (i == 0) o.copy(extrudeDepth = v) else o }) }
                    }
                    InspectorSlider("Letter Spacing", obj.letterSpacing, 0f..18f, "${"%.1f".format(obj.letterSpacing)}") { v ->
                        onMutate(false) { p -> p.copy(objects = p.objects.mapIndexed { i, o -> if (i == 0) o.copy(letterSpacing = v) else o }) }
                    }
                }

                1 -> {
                    Text("Material Shader", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PanzoidMaterialType.entries.forEach { mt ->
                            FilterChip(
                                selected = obj.material.type == mt,
                                onClick = {
                                    onMutate(true) { p ->
                                        p.copy(objects = p.objects.mapIndexed { i, o ->
                                            if (i == 0) o.copy(material = o.material.copy(type = mt)) else o
                                        })
                                    }
                                },
                                label = { Text(mt.label, maxLines = 1) }
                            )
                        }
                    }
                    Text("Primary Color", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                    ColorSwatchRow(selectedHex = obj.material.primaryColorHex) { hex ->
                        onMutate(true) { p ->
                            p.copy(objects = p.objects.mapIndexed { i, o ->
                                if (i == 0) o.copy(material = o.material.copy(primaryColorHex = hex)) else o
                            })
                        }
                    }
                    Text("Accent / Rim Glow Color", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                    ColorSwatchRow(selectedHex = obj.material.secondaryColorHex) { hex ->
                        onMutate(true) { p ->
                            p.copy(
                                objects = p.objects.mapIndexed { i, o ->
                                    if (i == 0) o.copy(material = o.material.copy(secondaryColorHex = hex)) else o
                                },
                                lighting = p.lighting.copy(rimLightColorHex = hex)
                            )
                        }
                    }
                    InspectorSlider("Glow Intensity", obj.material.glowIntensity, 0f..1.5f, "${"%.2f".format(obj.material.glowIntensity)}") { v ->
                        onMutate(false) { p ->
                            p.copy(objects = p.objects.mapIndexed { i, o ->
                                if (i == 0) o.copy(material = o.material.copy(glowIntensity = v)) else o
                            })
                        }
                    }
                    InspectorSlider("Reflections", obj.material.reflectionStrength, 0f..1f, "${(obj.material.reflectionStrength * 100).toInt()}%") { v ->
                        onMutate(false) { p ->
                            p.copy(objects = p.objects.mapIndexed { i, o ->
                                if (i == 0) o.copy(material = o.material.copy(reflectionStrength = v)) else o
                            })
                        }
                    }
                    SwitchRow("Specular Bevel Highlight", obj.material.bevelEnabled) { checked ->
                        onMutate(true) { p ->
                            p.copy(objects = p.objects.mapIndexed { i, o ->
                                if (i == 0) o.copy(material = o.material.copy(bevelEnabled = checked)) else o
                            })
                        }
                    }
                }

                2 -> {
                    Text("Camera Animation Preset", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PanzoidCameraPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = project.camera.preset == preset,
                                onClick = {
                                    onMutate(true) { p -> p.copy(camera = p.camera.copy(preset = preset)) }
                                },
                                label = { Text(preset.label, maxLines = 1) }
                            )
                        }
                    }
                    InspectorSlider("Camera Motion Intensity", project.camera.motionIntensity, 0f..1.5f, "${"%.2f".format(project.camera.motionIntensity)}") { v ->
                        onMutate(false) { p -> p.copy(camera = p.camera.copy(motionIntensity = v)) }
                    }
                    InspectorSlider("Camera Distance (Z)", project.camera.posZ, 2.0f..7.5f, "${"%.1f".format(project.camera.posZ)}") { v ->
                        onMutate(false) { p -> p.copy(camera = p.camera.copy(posZ = v)) }
                    }
                    InspectorSlider("Key Light Intensity", project.lighting.keyLightIntensity, 0.2f..2.0f, "${"%.2f".format(project.lighting.keyLightIntensity)}") { v ->
                        onMutate(false) { p -> p.copy(lighting = p.lighting.copy(keyLightIntensity = v)) }
                    }
                    InspectorSlider("Floor Reflection", project.lighting.floorReflection, 0f..1f, "${(project.lighting.floorReflection * 100).toInt()}%") { v ->
                        onMutate(false) { p -> p.copy(lighting = p.lighting.copy(floorReflection = v)) }
                    }
                }

                3 -> {
                    InspectorSlider("Auto Spin Speed (Y)", obj.spinSpeedY, -120f..120f, "${obj.spinSpeedY.toInt()}°/s") { v ->
                        onMutate(false) { p -> p.copy(objects = p.objects.mapIndexed { i, o -> if (i == 0) o.copy(spinSpeedY = v) else o }) }
                    }
                    InspectorSlider("Object Scale", obj.scale, 0.4f..2.0f, "${"%.2f".format(obj.scale)}×") { v ->
                        onMutate(false) { p -> p.copy(objects = p.objects.mapIndexed { i, o -> if (i == 0) o.copy(scale = v) else o }) }
                    }
                    InspectorSlider("Tilt (Rot X)", obj.rotX, -45f..45f, "${obj.rotX.toInt()}°") { v ->
                        onMutate(false) { p -> p.copy(objects = p.objects.mapIndexed { i, o -> if (i == 0) o.copy(rotX = v) else o }) }
                    }
                    InspectorSlider("Duration", project.durationMs / 1000f, 2f..12f, "${"%.1f".format(project.durationMs / 1000f)}s") { v ->
                        onMutate(true) { p -> p.copy(durationMs = (v * 1000f).toLong()) }
                    }
                    SwitchRow("3D Particles System", project.particles.enabled) { checked ->
                        onMutate(true) { p -> p.copy(particles = p.particles.copy(enabled = checked)) }
                    }
                    if (project.particles.enabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PARTICLE_STYLES.forEach { st ->
                                FilterChip(
                                    selected = project.particles.style == st,
                                    onClick = { onMutate(true) { p -> p.copy(particles = p.particles.copy(style = st)) } },
                                    label = { Text(st, maxLines = 1) }
                                )
                            }
                        }
                        InspectorSlider("Particle Count", project.particles.count.toFloat(), 10f..85f, "${project.particles.count}") { v ->
                            onMutate(false) { p -> p.copy(particles = p.particles.copy(count = v.toInt())) }
                        }
                    }
                }

                4 -> {
                    SwitchRow("Transparent Background (Alpha)", project.background.transparent) { checked ->
                        onMutate(true) { p ->
                            p.copy(
                                background = p.background.copy(
                                    transparent = checked,
                                    vignetteAmount = if (checked) 0f else 0.45f,
                                    lensFlareIntensity = if (checked) 0f else 0.35f
                                )
                            )
                        }
                    }
                    if (!project.background.transparent) {
                        Text("Backdrop Color", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                        ColorSwatchRow(selectedHex = project.background.colorHex) { hex ->
                            onMutate(true) { p -> p.copy(background = p.background.copy(colorHex = hex)) }
                        }
                        InspectorSlider("Lens Flare", project.background.lensFlareIntensity, 0f..1f, "${(project.background.lensFlareIntensity * 100).toInt()}%") { v ->
                            onMutate(false) { p -> p.copy(background = p.background.copy(lensFlareIntensity = v)) }
                        }
                        InspectorSlider("Vignette", project.background.vignetteAmount, 0f..1f, "${(project.background.vignetteAmount * 100).toInt()}%") { v ->
                            onMutate(false) { p -> p.copy(background = p.background.copy(vignetteAmount = v)) }
                        }
                    }
                    InspectorSlider("Chromatic Aberration", project.background.chromaticAberration, 0f..1f, "${(project.background.chromaticAberration * 100).toInt()}%") { v ->
                        onMutate(false) { p -> p.copy(background = p.background.copy(chromaticAberration = v)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, readout: String, onValueChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
            Text(readout, style = MonoTimecodeStyle.copy(fontSize = 11.sp, color = VyraCyan))
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextPrimary))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ColorSwatchRow(selectedHex: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SWATCH_HEXES.forEach { hex ->
            val col = remember(hex) { runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(VyraCyan) }
            val selected = hex.equals(selectedHex, true)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(col)
                    .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else VyraBorder, CircleShape)
                    .clickable { onSelect(hex) }
            )
        }
    }
}

@Composable
fun PanzoidExportDialog(
    project: PanzoidProject,
    isExporting: Boolean,
    progress: Pair<Float, String>?,
    result: PanzoidExportResult?,
    onStartExport: (PanzoidExportFormat, Float) -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedFormat by remember { mutableStateOf(PanzoidExportFormat.TRANSPARENT_PNG) }
    var scale by remember { mutableFloatStateOf(1.0f) }
    val supportsWebm = remember { PanzoidExportEngine.supportsWebmEncoder() }

    AlertDialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        containerColor = VyraPanelElevated,
        title = { Text("Export 3D Panzoid Render") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isExporting && progress != null) {
                    Text(progress.second, style = MaterialTheme.typography.bodySmall.copy(color = VyraCyan))
                    LinearProgressIndicator(progress = { progress.first.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Text("${(progress.first * 100).toInt()}%", style = MonoTimecodeStyle)
                } else if (result != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (result.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (result.success) VyraEmerald else Color(0xFFEF4444)
                        )
                        Text(
                            if (result.success) "Export Complete" else "Export Failed",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Text(result.message, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    if (result.fileSizeBytes > 0L) {
                        Text(
                            "Output size: ${"%.2f".format(result.fileSizeBytes / (1024f * 1024f))} MB",
                            style = MonoTimecodeStyle.copy(fontSize = 11.sp)
                        )
                    }
                } else {
                    Text("Format", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                    PanzoidExportFormat.entries.forEach { fmt ->
                        val selected = fmt == selectedFormat
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) VyraCyan.copy(alpha = 0.14f) else VyraPanel)
                                .border(1.dp, if (selected) VyraCyan else VyraBorder, RoundedCornerShape(10.dp))
                                .clickable { selectedFormat = fmt }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fmt.label, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextPrimary, fontWeight = FontWeight.Medium))
                                Text(
                                    when (fmt) {
                                        PanzoidExportFormat.TRANSPARENT_PNG -> "Single crisp watermark frame with true alpha."
                                        PanzoidExportFormat.PNG_SEQUENCE -> "ZIP archive of transparent PNG frames (best for alpha video)."
                                        PanzoidExportFormat.MP4_VIDEO -> "Hardware H.264 video render (no alpha channel)."
                                        PanzoidExportFormat.WEBM_ALPHA -> if (supportsWebm) "VP8 WebM encode (Android codecs typically drop alpha)." else "Unavailable on device — will export MP4 fallback."
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(color = VyraTextMuted)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(15.dp), tint = VyraAmber)
                        Text(
                            "For 100% lossless alpha transparency in edits, export Transparent PNG or PNG Sequence.",
                            style = MaterialTheme.typography.labelSmall.copy(color = VyraAmber)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text("Resolution Scale", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1.0f to "1× Base", 1.5f to "1.5× HQ", 2.0f to "2× Ultra").forEach { (sc, lbl) ->
                            FilterChip(
                                selected = scale == sc,
                                onClick = { scale = sc },
                                label = { Text(lbl, maxLines = 1) }
                            )
                        }
                    }
                    Text(
                        "Output: ${(project.width * scale).toInt()}×${(project.height * scale).toInt()} · ${project.fps}fps",
                        style = MonoTimecodeStyle.copy(fontSize = 11.sp, color = VyraTextSecondary)
                    )
                }
            }
        },
        confirmButton = {
            if (isExporting) {
                TextButton(onClick = onCancel) { Text("Cancel Export") }
            } else if (result != null) {
                Button(onClick = onDismiss) { Text("Done") }
            } else {
                Button(
                    onClick = { onStartExport(selectedFormat, scale) },
                    colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26))
                ) { Text("Render & Export") }
            }
        },
        dismissButton = {
            if (!isExporting && result == null) {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
fun PanzoidImportReportDialog(
    report: PanzoidImportReport,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VyraPanelElevated,
        title = { Text("Panzoid Import Report") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(report.fileName, style = MaterialTheme.typography.titleSmall.copy(color = VyraCyan))
                Text("Detected: ${report.formatDetected}", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                Text(
                    "Reconstructed ${report.parsedObjects} object(s) · ${report.parsedKeyframes} keyframe(s)",
                    style = MonoTimecodeStyle.copy(fontSize = 11.sp)
                )
                if (report.preservedStructure.isNotEmpty()) {
                    Text("Preserved Structure", style = MaterialTheme.typography.labelSmall.copy(color = VyraEmerald))
                    report.preservedStructure.forEach {
                        Text("• $it", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextPrimary))
                    }
                }
                if (report.warnings.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, modifier = Modifier.size(16.dp), tint = VyraAmber)
                        Spacer(Modifier.width(4.dp))
                        Text("Compatibility Notes", style = MaterialTheme.typography.labelSmall.copy(color = VyraAmber))
                    }
                    report.warnings.forEach {
                        Text("• $it", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Edit in 3D Studio") }
        }
    )
}
