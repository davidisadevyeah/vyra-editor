package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.BackupEntity
import com.example.model.VyraProject
import com.example.ui.components.StatusBadge
import com.example.ui.components.VyraWordmark
import com.example.ui.components.parseHexColor
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraPanelElevated
import com.example.ui.theme.VyraTextMuted
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProjectsScreen(
    projects: List<VyraProject>,
    backups: List<BackupEntity>,
    onNewProjectClick: () -> Unit,
    onImportFileClick: () -> Unit,
    onOpenAeBridgeClick: () -> Unit,
    onOpenStyleLabClick: () -> Unit,
    onOpenAiClick: () -> Unit,
    onOpenProject: (VyraProject) -> Unit,
    onRenameProject: (VyraProject) -> Unit,
    onDuplicateProject: (VyraProject) -> Unit,
    onDeleteProject: (VyraProject) -> Unit,
    onRestoreBackup: (BackupEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                VyraWordmark()
                StatusBadge("PRO ENGINE", VyraCyan)
            }
        }

        // Hero Studio Banner
        item {
            val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_vyra_hero) else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, VyraBorder, RoundedCornerShape(18.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_vyra_hero,
                    contentDescription = "VYRA Studio hero banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xF0080A0F),
                                    Color(0xBA080A0F),
                                    Color(0x33080A0F)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        StatusBadge("VYRA AI · LIVE ENGINE", VyraViolet)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Motion graphics.\nBuilt on mobile.",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = VyraTextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Multi-layer timeline, keyframes, GPU FX & AI editing.",
                            style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNewProjectClick,
                            modifier = Modifier.testTag("new_project_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Project")
                        }
                        OutlinedButton(
                            onClick = onImportFileClick,
                            modifier = Modifier.testTag("import_project_button")
                        ) {
                            Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("XML / AEP")
                        }
                    }
                }
            }
        }

        // Quick Studio Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickStudioTile(
                    title = "VYRA AI",
                    subtitle = "Edit by prompt",
                    icon = Icons.Default.AutoAwesome,
                    accent = VyraViolet,
                    onClick = onOpenAiClick,
                    modifier = Modifier.weight(1f)
                )
                QuickStudioTile(
                    title = "Style Lab",
                    subtitle = "Analyze refs",
                    icon = Icons.Default.Style,
                    accent = VyraCyan,
                    onClick = onOpenStyleLabClick,
                    modifier = Modifier.weight(1f)
                )
                QuickStudioTile(
                    title = "AE Bridge",
                    subtitle = ".jsx script",
                    icon = Icons.Default.MovieCreation,
                    accent = VyraAmber,
                    onClick = onOpenAeBridgeClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Projects", style = MaterialTheme.typography.titleLarge)
                Text(
                    "${projects.size} saved",
                    style = MaterialTheme.typography.labelSmall.copy(color = VyraTextMuted)
                )
            }
        }

        if (projects.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(VyraPanel)
                        .border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.MovieCreation,
                        contentDescription = null,
                        tint = VyraTextMuted,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("No projects yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Create a new composition or import an Alight Motion XML / AE project.",
                        style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                    )
                }
            }
        } else {
            items(projects, key = { it.id }) { proj ->
                ProjectCard(
                    project = proj,
                    updatedLabel = dateFmt.format(Date(proj.updatedAtMs)),
                    onOpen = { onOpenProject(proj) },
                    onRename = { onRenameProject(proj) },
                    onDuplicate = { onDuplicateProject(proj) },
                    onDelete = { onDeleteProject(proj) }
                )
            }
        }

        if (backups.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, contentDescription = null, tint = VyraAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Recovery & Autosave Backups", style = MaterialTheme.typography.titleMedium)
                }
            }
            items(backups.take(4), key = { it.id }) { backup ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VyraPanel)
                        .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(backup.projectName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${backup.reason} · ${dateFmt.format(Date(backup.createdAtMs))}",
                            style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                        )
                    }
                    IconButton(onClick = { onRestoreBackup(backup) }) {
                        Icon(Icons.Default.Restore, contentDescription = "Restore backup", tint = VyraCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStudioTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .border(1.dp, VyraBorder, RoundedCornerShape(14.dp)),
        color = VyraPanel
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary), maxLines = 1)
        }
    }
}

@Composable
private fun ProjectCard(
    project: VyraProject,
    updatedLabel: String,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val comp = project.activeComposition
    val accent = parseHexColor(project.thumbnailColorHex, VyraCyan)
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(VyraPanelElevated)
            .border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Stylized live-accent composition thumbnail
        Box(
            modifier = Modifier
                .width(74.dp)
                .aspectRatio(9f / 12f)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.35f), Color(0xFF0A0B0E), VyraViolet.copy(alpha = 0.25f))
                    )
                )
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                comp.layers.size.toString(),
                style = MaterialTheme.typography.titleLarge.copy(color = accent, fontWeight = FontWeight.Bold)
            )
            Text(
                "LYR",
                style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                project.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "${comp.width}×${comp.height} · ${comp.fps} FPS · ${comp.durationMs / 1000}s",
                style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan)
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
                Text(updatedLabel, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextMuted))
                project.importedFrom?.let { src ->
                    StatusBadge(if (src.contains("XML")) "AM XML" else "AE", VyraViolet)
                }
            }
        }

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = "Project options", tint = VyraTextSecondary)
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text("Rename") },
                    leadingIcon = { Icon(Icons.Default.Edit, null) },
                    onClick = { menuExpanded = false; onRename() }
                )
                DropdownMenuItem(
                    text = { Text("Duplicate") },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                    onClick = { menuExpanded = false; onDuplicate() }
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                    onClick = { menuExpanded = false; onDelete() }
                )
            }
        }
    }
}
