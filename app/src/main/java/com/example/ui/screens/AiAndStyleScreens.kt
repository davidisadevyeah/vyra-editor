package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AiActivityItem
import com.example.model.ReferenceAnalysisStatus
import com.example.model.StyleProfile
import com.example.ui.AiUiState
import com.example.ui.StyleLabUiState
import com.example.ui.components.StatusBadge
import com.example.ui.components.parseHexColor
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCrimson
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet

@Composable
fun VyraAiScreen(
    projectName: String,
    aiState: AiUiState,
    activityHistory: List<AiActivityItem>,
    onSendPrompt: (String) -> Unit,
    onAttachImage: () -> Unit,
    onAcceptActivity: (AiActivityItem) -> Unit,
    onRejectActivity: (AiActivityItem) -> Unit,
    onOpenEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    var prompt by remember { mutableStateOf("") }
    val quickPrompts = listOf(
        "Make an edit in Montagem Guerreiro style",
        "Add smooth velocity and motion blur",
        "Synchronize the entire edit with the music",
        "Make this edit more aggressive with RGB split",
        "Create an animated glowing intro title",
        "Make the clip look more cinematic"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("VYRA AI", style = MaterialTheme.typography.headlineMedium)
                    Text("Live timeline director · Editing \"$projectName\"", style = MaterialTheme.typography.bodySmall.copy(color = VyraViolet))
                }
                StatusBadge("LIVE ENGINE", VyraViolet)
            }
        }

        // Prompt Input Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraViolet.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    placeholder = { Text("Tell VYRA AI how to edit your actual timeline...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_prompt_input")
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onAttachImage) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ref Image")
                    }
                    Button(
                        onClick = {
                            if (prompt.isNotBlank()) {
                                onSendPrompt(prompt)
                                prompt = ""
                            }
                        },
                        enabled = !aiState.isLoading && prompt.isNotBlank(),
                        modifier = Modifier.testTag("ai_send_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = VyraViolet, contentColor = Color.White)
                    ) {
                        if (aiState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Default.Send, null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (aiState.isLoading) "Editing..." else "Execute")
                    }
                }
                if (aiState.statusText.isNotBlank() && aiState.isLoading) {
                    Spacer(Modifier.height(8.dp))
                    Text(aiState.statusText, style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                }
                aiState.errorMessage?.let { err ->
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(VyraCrimson.copy(alpha = 0.14f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.WarningAmber, null, tint = VyraCrimson, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextPrimary))
                    }
                }
                aiState.lastSummary?.let { sum ->
                    Spacer(Modifier.height(8.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(VyraEmerald.copy(alpha = 0.12f))
                            .border(1.dp, VyraEmerald.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(sum, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextPrimary))
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = onOpenEditor) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Preview on Timeline")
                        }
                    }
                }
            }
        }

        // Quick Action Prompts
        item {
            Text("One-Tap Directing Commands", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                quickPrompts.forEach { qp ->
                    FilterChip(
                        selected = false,
                        onClick = { prompt = qp },
                        label = { Text(qp, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        // Activity History with Accept / Reject (Revert)
        item {
            Text("AI Activity History", style = MaterialTheme.typography.titleMedium)
        }
        if (activityHistory.isEmpty()) {
            item {
                Text(
                    "Every AI edit creates an undoable timeline snapshot here so you can accept, reject, or revise changes.",
                    style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                )
            }
        } else {
            items(activityHistory, key = { it.id }) { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VyraPanel)
                        .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge("${item.commandCount} CMD · ${item.status}", when (item.status) {
                            "ACCEPTED" -> VyraEmerald
                            "REJECTED" -> VyraCrimson
                            else -> VyraCyan
                        })
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("\"${item.prompt}\"", style = MaterialTheme.typography.labelMedium.copy(color = VyraViolet))
                    Spacer(Modifier.height(2.dp))
                    Text(item.summary, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    if (item.status == "APPLIED") {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onAcceptActivity(item) }, colors = ButtonDefaults.buttonColors(containerColor = VyraEmerald, contentColor = Color(0xFF002418))) {
                                Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Accept")
                            }
                            OutlinedButton(onClick = { onRejectActivity(item) }) {
                                Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reject & Revert")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StyleLabScreen(
    state: StyleLabUiState,
    onFieldsChange: (String?, String?, String?) -> Unit,
    onCheckUrl: () -> Unit,
    onUploadVideo: () -> Unit,
    onUploadImages: () -> Unit,
    onRunAnalysis: () -> Unit,
    onApplyGenerated: (StyleProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("VYRA Style Lab", style = MaterialTheme.typography.headlineMedium)
                    Text("Analyze real reference frames & blend styles.", style = MaterialTheme.typography.bodySmall.copy(color = VyraCyan))
                }
                StatusBadge("MULTIMODAL", VyraViolet)
            }
        }

        // URL Input with Honest Capability Check
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1. Reference Video URL (Optional)", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = state.referenceUrl,
                    onValueChange = { onFieldsChange(it, null, null) },
                    placeholder = { Text("https://youtube.com/shorts/...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = onCheckUrl) {
                    Text("Check URL Availability")
                }
                state.urlNotice?.let { notice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(VyraAmber.copy(alpha = 0.14f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.WarningAmber, null, tint = VyraAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(notice, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextPrimary))
                    }
                }
            }
        }

        // Real Video / Image Upload & Frame Extraction
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("2. Upload Local Reference Media", style = MaterialTheme.typography.titleSmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onUploadVideo,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26))
                    ) {
                        Icon(Icons.Default.VideoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Video File")
                    }
                    OutlinedButton(onClick = onUploadImages, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Screenshots")
                    }
                }

                if (state.isExtracting) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = VyraCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(state.statusText, style = MaterialTheme.typography.bodySmall)
                    }
                }

                state.telemetry?.let { tel ->
                    StatusBadge("${tel.extractedFrames.size} frames · ${tel.detectedCutTimesMs.size} cuts · Motion ${"%.2f".format(tel.motionIntensity)}", VyraEmerald)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tel.extractedFrames.forEach { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Extracted reference frame",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp, 88.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, VyraBorder, RoundedCornerShape(6.dp))
                            )
                        }
                    }
                }

                if (state.referenceImages.isNotEmpty()) {
                    Text("${state.referenceImages.size} Reference Image(s)", style = MaterialTheme.typography.labelMedium.copy(color = VyraCyan))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.referenceImages.forEach { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Reference image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        }
                    }
                }
            }
        }

        // Combine Roles & Analyze
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, VyraViolet.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("3. Build & Save Style Profile", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = state.profileName,
                    onValueChange = { onFieldsChange(null, null, it) },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.roleAssignment,
                    onValueChange = { onFieldsChange(null, it, null) },
                    label = { Text("Reference Roles (e.g., Ref A = Transitions, Ref B = Color)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = onRunAnalysis,
                    enabled = !state.isAnalyzing && !state.isExtracting,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = VyraViolet, contentColor = Color.White)
                ) {
                    if (state.isAnalyzing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isAnalyzing) "Analyzing..." else "Analyze Real Frames & Save Profile")
                }
                state.errorMessage?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall.copy(color = VyraCrimson))
                }
                state.generatedProfile?.let { gp ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(VyraEmerald.copy(alpha = 0.14f))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Saved: ${gp.name}", style = MaterialTheme.typography.titleSmall)
                            Text("${gp.bpmTarget} BPM · ${gp.transitionStyle}", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                        }
                        Button(onClick = { onApplyGenerated(gp) }) { Text("Apply") }
                    }
                }
            }
        }
    }
}

@Composable
fun StyleLibraryScreen(
    profiles: List<StyleProfile>,
    onApplyStyle: (StyleProfile) -> Unit,
    onDuplicateStyle: (StyleProfile) -> Unit,
    onDeleteStyle: (String) -> Unit,
    onOpenStyleLab: (StyleProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("VYRA Style Library", style = MaterialTheme.typography.headlineMedium)
                    Text("Distinct, separately editable style profiles.", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                StatusBadge("${profiles.size} PROFILES", VyraCyan)
            }
        }

        items(profiles, key = { it.id }) { profile ->
            val accent = parseHexColor(profile.accentHex, VyraCyan)
            val drawableRes = when (profile.drawableName) {
                "img_style_montagem" -> R.drawable.img_style_montagem
                "img_style_raya" -> R.drawable.img_style_raya
                "img_style_imitadora" -> R.drawable.img_style_imitadora
                else -> null
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(VyraPanelElevated)
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.35f), Color(0xFF0A0B0E))))
                ) {
                    if (drawableRes != null) {
                        val preview = if (LocalInspectionMode.current) painterResource(drawableRes) else null
                        AsyncImage(
                            model = drawableRes,
                            contentDescription = "${profile.name} preview artwork",
                            placeholder = preview,
                            error = preview,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0x330A0B0E), Color(0xEC0A0B0E))))
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        StatusBadge(
                            if (profile.analysisStatus == ReferenceAnalysisStatus.URL_ATTACHED_NEEDS_VIDEO) "REF URL · UPLOAD TO RE-ANALYZE" else profile.analysisStatus.label.uppercase(),
                            if (profile.analysisStatus == ReferenceAnalysisStatus.URL_ATTACHED_NEEDS_VIDEO) VyraAmber else VyraEmerald
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(profile.name, style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                        Text(profile.subtitle, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    }
                }

                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        StatusBadge("${profile.bpmTarget} BPM", accent)
                        StatusBadge("${profile.cutIntervalMs}ms cuts", VyraCyan)
                        StatusBadge("Zoom ${"%.2f".format(profile.zoomPunchScale)}x", VyraViolet)
                        StatusBadge("Shake ${"%.2f".format(profile.cameraShakeIntensity)}", VyraAmber)
                    }
                    Text("Transitions: ${profile.transitionStyle}", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextPrimary))
                    Text("Color: ${profile.colorGradeNotes}", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    Text("Effects: ${profile.effectIds.joinToString(", ")}", style = MaterialTheme.typography.labelSmall.copy(color = accent))

                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { onApplyStyle(profile) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF06070A))
                        ) {
                            Icon(Icons.Default.Style, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Apply")
                        }
                        if (profile.referenceUrl.isNotBlank()) {
                            IconButton(onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(profile.referenceUrl))) }
                            }) {
                                Icon(Icons.Default.OpenInNew, "Open YouTube reference", tint = VyraCyan)
                            }
                        }
                        OutlinedButton(onClick = { onOpenStyleLab(profile) }) { Text("Analyze") }
                        IconButton(onClick = { onDuplicateStyle(profile) }) {
                            Icon(Icons.Default.ContentCopy, "Duplicate style")
                        }
                        if (!profile.isBuiltIn) {
                            IconButton(onClick = { onDeleteStyle(profile.id) }) {
                                Icon(Icons.Default.DeleteOutline, "Delete style", tint = VyraCrimson)
                            }
                        }
                    }
                }
            }
        }
    }
}
