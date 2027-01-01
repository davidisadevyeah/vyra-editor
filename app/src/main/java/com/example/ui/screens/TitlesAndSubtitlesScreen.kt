package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.engine.SubtitleAndSrtEngine
import com.example.model.SubtitleCue
import com.example.model.SubtitleTrack
import com.example.model.TextProperties
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet
import java.util.UUID

@Composable
fun TitleDesignerScreen(
    onAddTitleToTimeline: (TextProperties) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember { mutableStateOf("VYRA STUDIO") }
    var fontSize by remember { mutableFloatStateOf(44f) }
    var tracking by remember { mutableFloatStateOf(4f) }
    var extrude by remember { mutableFloatStateOf(6f) }
    var glow by remember { mutableFloatStateOf(0.6f) }
    var font by remember { mutableStateOf("Space Grotesk") }
    var anim by remember { mutableStateOf("CHAR_POP") }
    var startHex by remember { mutableStateOf("#FFFFFF") }
    var endHex by remember { mutableStateOf("#00E5FF") }

    val animPresets = listOf("NONE", "TYPEWRITER", "CHAR_POP", "WORD_SLIDE", "REVEAL_UP", "GLITCH_TEXT")
    val fonts = listOf("Space Grotesk", "Inter", "JetBrains Mono")
    val gradients = listOf(
        "#FFFFFF" to "#00E5FF",
        "#F59E0B" to "#EF4444",
        "#A78BFA" to "#EC4899",
        "#10B981" to "#00E5FF"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.TextFields, contentDescription = null, tint = VyraViolet)
                Column {
                    Text("Advanced Title Designer", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("2D/3D Extrusion · Gradients · Character Animation", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
            }
        }

        item {
            val c1 = runCatching { Color(android.graphics.Color.parseColor(startHex)) }.getOrDefault(Color.White)
            val c2 = runCatching { Color(android.graphics.Color.parseColor(endHex)) }.getOrDefault(VyraCyan)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF06070A))
                    .border(1.dp, VyraBorder, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = text.ifBlank { "TITLE" },
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = (fontSize * 0.72f).sp,
                        letterSpacing = tracking.sp,
                        fontWeight = FontWeight.Bold,
                        brush = Brush.linearGradient(listOf(c1, c2)),
                        shadow = Shadow(
                            color = c2.copy(alpha = glow.coerceIn(0f, 1f)),
                            blurRadius = (extrude * 2.5f + 6f)
                        )
                    )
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
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Title Text") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Font Family", style = MaterialTheme.typography.labelMedium.copy(color = VyraTextSecondary))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        fonts.forEach { f -> FilterChip(selected = font == f, onClick = { font = f }, label = { Text(f) }) }
                    }
                    Text("Gradient Material", style = MaterialTheme.typography.labelMedium.copy(color = VyraTextSecondary))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        gradients.forEach { (a, b) ->
                            val sel = startHex == a && endHex == b
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(listOf(Color(android.graphics.Color.parseColor(a)), Color(android.graphics.Color.parseColor(b)))))
                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else VyraBorder, RoundedCornerShape(10.dp))
                                    .padding(4.dp)
                            ) {
                                FilterChip(
                                    selected = sel,
                                    onClick = { startHex = a; endHex = b },
                                    label = { Text("") },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                    Text("Animator", style = MaterialTheme.typography.labelMedium.copy(color = VyraTextSecondary))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        animPresets.forEach { a -> FilterChip(selected = anim == a, onClick = { anim = a }, label = { Text(a) }) }
                    }
                    GradeSlider("Size", fontSize, 20f..92f) { fontSize = it }
                    GradeSlider("Tracking", tracking, -2f..18f) { tracking = it }
                    GradeSlider("3D Extrusion", extrude, 0f..24f) { extrude = it }
                    GradeSlider("Glow Intensity", glow, 0f..1.5f) { glow = it }
                    Button(
                        onClick = {
                            onAddTitleToTimeline(
                                TextProperties(
                                    text = text.ifBlank { "VYRA" },
                                    fontFamily = font,
                                    fontSizeSp = fontSize,
                                    letterSpacing = tracking,
                                    fillColorHex = startHex,
                                    gradientEndHex = endHex,
                                    useGradient = true,
                                    extrudeDepth = extrude,
                                    glowIntensity = glow,
                                    animatorType = anim
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = VyraViolet, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Title Layer to Timeline")
                    }
                }
            }
        }
    }
}

@Composable
fun SubtitleStudioScreen(
    track: SubtitleTrack,
    isTranslating: Boolean,
    onUpdateTrack: (SubtitleTrack) -> Unit,
    onImportSrt: () -> Unit,
    onExportSrt: (SubtitleTrack, Boolean) -> Unit,
    onTranslateCues: (String) -> Unit,
    onApplySubtitlesToTimeline: (SubtitleTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isListening by remember { mutableStateOf(false) }
    var newCueText by remember { mutableStateOf("") }
    var speechError by remember { mutableStateOf<String?>(null) }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(speechRecognizer) {
        onDispose { speechRecognizer?.destroy() }
    }

    val startDictation = {
        if (speechRecognizer == null) {
            speechError = "On-device SpeechRecognizer unavailable on this device."
        } else {
            speechRecognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { isListening = true; speechError = null }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { isListening = false }
                override fun onError(error: Int) { isListening = false; speechError = "Speech error code $error" }
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
                override fun onResults(results: Bundle?) {
                    isListening = false
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    if (spoken.isNotBlank()) {
                        val lastEnd = track.cues.maxOfOrNull { it.endMs } ?: 0L
                        val cue = SubtitleCue(
                            id = UUID.randomUUID().toString(),
                            index = track.cues.size + 1,
                            startMs = lastEnd + 200L,
                            endMs = lastEnd + 2700L,
                            text = spoken
                        )
                        onUpdateTrack(track.copy(cues = track.cues + cue))
                    }
                }
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (track.language == "ro") "ro-RO" else "en-US")
            }
            speechRecognizer.startListening(intent)
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startDictation() else speechError = "Microphone permission is required for dictation."
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("AI Subtitle Studio", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                Text("Speech-to-Text · SRT Import/Export · RO/EN AI Translation", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) startDictation() else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isListening) Color(0xFFEF4444) else VyraCyan, contentColor = if (isListening) Color.White else Color(0xFF001F26)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Mic, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (isListening) "Listening…" else "Dictate Cue")
                }
                OutlinedButton(onClick = onImportSrt, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Import SRT")
                }
            }
        }

        speechError?.let { err ->
            item { Text(err, style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFEF4444))) }
        }

        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onTranslateCues("ro") }, enabled = !isTranslating && track.cues.isNotEmpty(), modifier = Modifier.height(48.dp)) {
                    if (isTranslating) CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp)) else Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI → Romanian")
                }
                OutlinedButton(onClick = { onTranslateCues("en") }, enabled = !isTranslating && track.cues.isNotEmpty(), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI → English")
                }
                OutlinedButton(onClick = { onExportSrt(track, false) }, enabled = track.cues.isNotEmpty(), modifier = Modifier.height(48.dp)) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Export SRT")
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newCueText,
                    onValueChange = { newCueText = it },
                    placeholder = { Text("Add caption line…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newCueText.isNotBlank()) {
                            val lastEnd = track.cues.maxOfOrNull { it.endMs } ?: 0L
                            onUpdateTrack(
                                track.copy(
                                    cues = track.cues + SubtitleCue(
                                        index = track.cues.size + 1,
                                        startMs = lastEnd + 150L,
                                        endMs = lastEnd + 2400L,
                                        text = newCueText.trim()
                                    )
                                )
                            )
                            newCueText = ""
                        }
                    },
                    modifier = Modifier.height(52.dp)
                ) { Text("Add") }
            }
        }

        items(track.cues, key = { it.id }) { cue ->
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "#${cue.index} · ${SubtitleAndSrtEngine.formatSrtTime(cue.startMs)} → ${SubtitleAndSrtEngine.formatSrtTime(cue.endMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan)
                    )
                    Text(cue.text, style = MaterialTheme.typography.bodyMedium.copy(color = VyraTextPrimary))
                    if (!cue.translatedText.isNullOrBlank()) {
                        Text(cue.translatedText, style = MaterialTheme.typography.bodySmall.copy(color = VyraEmerald))
                    }
                }
            }
        }

        if (track.cues.isNotEmpty()) {
            item {
                Button(
                    onClick = { onApplySubtitlesToTimeline(track) },
                    colors = ButtonDefaults.buttonColors(containerColor = VyraEmerald, contentColor = Color(0xFF001F14)),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Sync Subtitles to Project Timeline") }
            }
        }
    }
}
