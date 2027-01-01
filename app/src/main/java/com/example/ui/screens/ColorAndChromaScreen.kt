package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ColorAndChromaEngine
import com.example.engine.ScopesData
import com.example.model.ChromaKeySettings
import com.example.model.ColorGradeSettings
import com.example.model.CustomLut
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary

@Composable
fun ColorLabScreen(
    sourceBitmap: Bitmap?,
    customLuts: List<CustomLut>,
    onPickImage: () -> Unit,
    onImportLut: () -> Unit,
    onApplyToProject: (ColorGradeSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var grade by remember { mutableStateOf(ColorGradeSettings()) }
    var activeScope by remember { mutableStateOf("HISTOGRAM") }
    var activeTab by remember { mutableStateOf("BASIC") }

    val baseFrame = remember(sourceBitmap) {
        sourceBitmap ?: ColorAndChromaEngine.createSampleFrame(greenScreen = false)
    }
    val activeLut = remember(grade.activeLutId, customLuts) {
        customLuts.firstOrNull { it.id == grade.activeLutId }
    }
    val gradedFrame = remember(baseFrame, grade, activeLut) {
        if (grade.compareBeforeAfter) baseFrame else ColorAndChromaEngine.applyColorGrade(baseFrame, grade, activeLut)
    }
    val scopes = remember(gradedFrame) {
        ColorAndChromaEngine.computeScopes(gradedFrame)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Color Lab", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Real ColorMatrix · .cube LUTs · Live Video Scopes", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onPickImage, modifier = Modifier.height(48.dp)) {
                        Icon(Icons.Default.Image, contentDescription = "Pick Frame", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Frame")
                    }
                    Button(
                        onClick = { onApplyToProject(grade) },
                        colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26)),
                        modifier = Modifier.height(48.dp).testTag("color_apply_btn")
                    ) { Text("Apply") }
                }
            }
        }

        // Preview Monitor
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
            ) {
                Image(
                    bitmap = gradedFrame.asImageBitmap(),
                    contentDescription = "Color Lab Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = grade.compareBeforeAfter,
                        onClick = { grade = grade.copy(compareBeforeAfter = !grade.compareBeforeAfter) },
                        label = { Text(if (grade.compareBeforeAfter) "Before" else "After") },
                        leadingIcon = { Icon(Icons.Default.Compare, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { grade = ColorGradeSettings() },
                        label = { Text("Reset") },
                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        // Live Video Scopes
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("HISTOGRAM", "WAVEFORM", "VECTORSCOPE").forEach { s ->
                            FilterChip(selected = activeScope == s, onClick = { activeScope = s }, label = { Text(s) })
                        }
                    }
                    ScopeCanvas(scopes = scopes, mode = activeScope, modifier = Modifier.fillMaxWidth().height(110.dp))
                }
            }
        }

        // Tool tabs
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("BASIC", "WHEELS", "CURVES", "HSL", "LUT").forEach { t ->
                    FilterChip(selected = activeTab == t, onClick = { activeTab = t }, label = { Text(t) })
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
                    when (activeTab) {
                        "BASIC" -> {
                            GradeSlider("Exposure", grade.exposure, -2f..2f) { grade = grade.copy(exposure = it) }
                            GradeSlider("Contrast", grade.contrast, 0.2f..2.2f) { grade = grade.copy(contrast = it) }
                            GradeSlider("Saturation", grade.saturation, 0f..2.5f) { grade = grade.copy(saturation = it) }
                            GradeSlider("Temperature", grade.temperature, -1f..1f) { grade = grade.copy(temperature = it) }
                            GradeSlider("Tint", grade.tint, -1f..1f) { grade = grade.copy(tint = it) }
                            GradeSlider("Highlights", grade.highlights, -1f..1f) { grade = grade.copy(highlights = it) }
                            GradeSlider("Shadows", grade.shadows, -1f..1f) { grade = grade.copy(shadows = it) }
                        }
                        "WHEELS" -> {
                            Text("Lift (Shadows)", style = MaterialTheme.typography.labelLarge.copy(color = VyraCyan))
                            GradeSlider("Lift R", grade.liftR, -1f..1f) { grade = grade.copy(liftR = it) }
                            GradeSlider("Lift G", grade.liftG, -1f..1f) { grade = grade.copy(liftG = it) }
                            GradeSlider("Lift B", grade.liftB, -1f..1f) { grade = grade.copy(liftB = it) }
                            Text("Gamma (Midtones)", style = MaterialTheme.typography.labelLarge.copy(color = VyraAmber))
                            GradeSlider("Gamma R", grade.gammaR, -1f..1f) { grade = grade.copy(gammaR = it) }
                            GradeSlider("Gamma G", grade.gammaG, -1f..1f) { grade = grade.copy(gammaG = it) }
                            GradeSlider("Gamma B", grade.gammaB, -1f..1f) { grade = grade.copy(gammaB = it) }
                            Text("Gain (Highlights)", style = MaterialTheme.typography.labelLarge.copy(color = VyraEmerald))
                            GradeSlider("Gain R", grade.gainR, -1f..1f) { grade = grade.copy(gainR = it) }
                            GradeSlider("Gain G", grade.gainG, -1f..1f) { grade = grade.copy(gainG = it) }
                            GradeSlider("Gain B", grade.gainB, -1f..1f) { grade = grade.copy(gainB = it) }
                        }
                        "CURVES" -> {
                            CurvePreview(grade, Modifier.fillMaxWidth().height(120.dp))
                            GradeSlider("Master Mid", grade.curveMidMaster, 0.1f..0.9f) { grade = grade.copy(curveMidMaster = it) }
                            GradeSlider("Red Mid", grade.curveMidRed, 0.1f..0.9f) { grade = grade.copy(curveMidRed = it) }
                            GradeSlider("Green Mid", grade.curveMidGreen, 0.1f..0.9f) { grade = grade.copy(curveMidGreen = it) }
                            GradeSlider("Blue Mid", grade.curveMidBlue, 0.1f..0.9f) { grade = grade.copy(curveMidBlue = it) }
                        }
                        "HSL" -> {
                            GradeSlider("Saturation Scale", grade.hslSatScale, 0f..2f) { grade = grade.copy(hslSatScale = it) }
                            GradeSlider("Luminance Shift", grade.hslLumShift, -0.5f..0.5f) { grade = grade.copy(hslLumShift = it) }
                        }
                        "LUT" -> {
                            OutlinedButton(onClick = onImportLut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Icon(Icons.Default.FileOpen, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Import Adobe .cube LUT File")
                            }
                            if (customLuts.isEmpty()) {
                                Text("No custom .cube LUTs imported yet.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                            } else {
                                customLuts.forEach { lut ->
                                    val sel = grade.activeLutId == lut.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) VyraCyan.copy(alpha = 0.14f) else VyraPanelElevated)
                                            .clickable { grade = grade.copy(activeLutId = if (sel) null else lut.id) }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${lut.name} (${lut.size}³)", color = VyraTextPrimary)
                                        Text(if (sel) "ACTIVE" else "Tap to Apply", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                                    }
                                }
                                GradeSlider("LUT Intensity", grade.lutIntensity, 0f..1f) { grade = grade.copy(lutIntensity = it) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScopeCanvas(scopes: ScopesData, mode: String, modifier: Modifier) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF06070A))) {
        when (mode) {
            "HISTOGRAM" -> {
                val bins = scopes.histR.size
                val step = size.width / bins.coerceAtLeast(1)
                fun drawCurve(arr: FloatArray, color: Color) {
                    val path = Path().apply {
                        moveTo(0f, size.height)
                        for (i in arr.indices) lineTo(i * step, size.height * (1f - arr[i]))
                        lineTo(size.width, size.height)
                    }
                    drawPath(path, color = color.copy(alpha = 0.7f), style = Stroke(width = 2.2f))
                }
                drawCurve(scopes.histR, Color(0xFFEF4444))
                drawCurve(scopes.histG, Color(0xFF10B981))
                drawCurve(scopes.histB, Color(0xFF3B82F6))
                drawCurve(scopes.histLuma, Color.White.copy(alpha = 0.55f))
            }
            "WAVEFORM" -> {
                val cols = scopes.waveformColumns.size
                val cw = size.width / cols
                scopes.waveformColumns.forEachIndexed { xIdx, col ->
                    val bh = size.height / col.size
                    col.forEachIndexed { yIdx, v ->
                        if (v > 0.04f) {
                            drawCircle(
                                color = VyraCyan.copy(alpha = v.coerceIn(0.15f, 0.95f)),
                                radius = (cw * 0.25f).coerceAtLeast(1.8f),
                                center = Offset(xIdx * cw + cw / 2f, size.height - yIdx * bh - bh / 2f)
                            )
                        }
                    }
                }
            }
            else -> {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = minOf(cx, cy) * 0.85f
                drawCircle(Color.White.copy(alpha = 0.2f), radius, Offset(cx, cy), style = Stroke(1.5f))
                drawCircle(Color.White.copy(alpha = 0.12f), radius * 0.5f, Offset(cx, cy), style = Stroke(1f))
                drawLine(Color.White.copy(alpha = 0.12f), Offset(cx - radius, cy), Offset(cx + radius, cy))
                drawLine(Color.White.copy(alpha = 0.12f), Offset(cx, cy - radius), Offset(cx, cy + radius))
                scopes.vectorscopePoints.forEach { (cb, cr) ->
                    drawCircle(VyraEmerald.copy(alpha = 0.75f), 2.5f, Offset(cx + cb * radius, cy - cr * radius))
                }
            }
        }
    }
}

@Composable
private fun CurvePreview(grade: ColorGradeSettings, modifier: Modifier) {
    Canvas(modifier = modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF06070A))) {
        fun drawChannel(mid: Float, color: Color) {
            val path = Path().apply {
                moveTo(0f, size.height)
                quadraticTo(size.width * 0.5f, size.height * (1f - mid), size.width, 0f)
            }
            drawPath(path, color = color, style = Stroke(3f))
        }
        drawChannel(grade.curveMidRed, Color(0xFFEF4444))
        drawChannel(grade.curveMidGreen, Color(0xFF10B981))
        drawChannel(grade.curveMidBlue, Color(0xFF3B82F6))
        drawChannel(grade.curveMidMaster, Color.White)
    }
}

@Composable
internal fun GradeSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
            Text("%.2f".format(value), style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun GreenScreenStudioScreen(
    sourceBitmap: Bitmap?,
    onPickImage: () -> Unit,
    onApplyChroma: (ChromaKeySettings) -> Unit,
    modifier: Modifier = Modifier
) {
    var settings by remember { mutableStateOf(ChromaKeySettings()) }
    val baseFrame = remember(sourceBitmap) {
        sourceBitmap ?: ColorAndChromaEngine.createSampleFrame(greenScreen = true)
    }
    val keyed = remember(baseFrame, settings) {
        ColorAndChromaEngine.applyChromaKey(baseFrame, settings)
    }
    val keyPresets = listOf("#00FF00" to "Green", "#08D64A" to "Studio G", "#0066FF" to "Blue", "#FF00AA" to "Magenta")

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Green Screen Studio", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Real Cb/Cr Chroma Keyer · Spill Suppression · Matte", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                OutlinedButton(onClick = onPickImage, modifier = Modifier.height(48.dp)) {
                    Text("Load Clip")
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
            ) {
                Image(
                    bitmap = keyed.asImageBitmap(),
                    contentDescription = "Chroma Key Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Chroma Key Enabled", color = VyraTextPrimary)
                        Switch(checked = settings.enabled, onCheckedChange = { settings = settings.copy(enabled = it) })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Matte Preview (Alpha)", color = VyraTextPrimary)
                        Switch(checked = settings.mattePreview, onCheckedChange = { settings = settings.copy(mattePreview = it) })
                    }
                    Text("Key Color", style = MaterialTheme.typography.labelMedium.copy(color = VyraTextSecondary))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        keyPresets.forEach { (hex, label) ->
                            val c = Color(android.graphics.Color.parseColor(hex))
                            val sel = settings.keyColorHex.equals(hex, true)
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) VyraCyan.copy(alpha = 0.16f) else VyraPanelElevated)
                                    .border(1.dp, if (sel) VyraCyan else VyraBorder, RoundedCornerShape(10.dp))
                                    .clickable { settings = settings.copy(keyColorHex = hex) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(c))
                                Spacer(Modifier.width(6.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall.copy(color = VyraTextPrimary))
                            }
                        }
                    }
                    GradeSlider("Similarity", settings.similarity, 0.05f..0.85f) { settings = settings.copy(similarity = it) }
                    GradeSlider("Edge Smoothness", settings.smoothness, 0.02f..0.45f) { settings = settings.copy(smoothness = it) }
                    GradeSlider("Spill Suppression", settings.spillSuppression, 0f..1f) { settings = settings.copy(spillSuppression = it) }
                    Button(
                        onClick = { onApplyChroma(settings) },
                        colors = ButtonDefaults.buttonColors(containerColor = VyraEmerald, contentColor = Color(0xFF001F14)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Apply Chroma Key to Selected Layer") }
                }
            }
        }
    }
}
