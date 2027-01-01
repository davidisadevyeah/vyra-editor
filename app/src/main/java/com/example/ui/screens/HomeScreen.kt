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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.VyraProject
import com.example.ui.StudioDestination
import com.example.ui.components.VyraWordmark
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
import com.example.ui.theme.VyraViolet

private data class StudioToolTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val destination: StudioDestination
)

@Composable
fun HomeScreen(
    recentProjects: List<VyraProject>,
    signedInName: String?,
    onNewProject: () -> Unit,
    onOpenProject: (VyraProject) -> Unit,
    onNavigate: (StudioDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val proTools = listOf(
        StudioToolTile("Auto Headbop", "1-Click Viral Sync", Icons.Default.AutoAwesome, Color(0xFFEC4899), StudioDestination.AUTO_HEADBOP),
        StudioToolTile("Color Lab", "Wheels, LUT, Scopes", Icons.Default.Palette, VyraAmber, StudioDestination.COLOR_LAB),
        StudioToolTile("Green Screen", "Chroma & Spill", Icons.Default.Colorize, VyraEmerald, StudioDestination.GREEN_SCREEN),
        StudioToolTile("Audio Studio", "EQ, Mix & Beats", Icons.Default.GraphicEq, VyraCyan, StudioDestination.AUDIO_STUDIO),
        StudioToolTile("Node Graph", "DAG Compositor", Icons.Default.Hub, VyraViolet, StudioDestination.NODE_COMPOSITOR),
        StudioToolTile("Motion Track", "SAD Stabilization", Icons.Default.TrackChanges, VyraMagenta, StudioDestination.MOTION_TRACKER),
        StudioToolTile("Roto & Masks", "Bezier Cutouts", Icons.Default.Brush, Color(0xFFEC4899), StudioDestination.ROTO_STUDIO),
        StudioToolTile("Velocity", "Speed Ramps", Icons.Default.Speed, Color(0xFF3B82F6), StudioDestination.VELOCITY_STUDIO),
        StudioToolTile("Title Studio", "2D / 3D Type", Icons.Default.TextFields, VyraViolet, StudioDestination.TITLE_DESIGNER),
        StudioToolTile("AI Subtitles", "SRT & Translate", Icons.Default.Subtitles, VyraCyan, StudioDestination.SUBTITLE_STUDIO),
        StudioToolTile("Panzoid 3D", "3D Intros & Logos", Icons.Default.ViewInAr, VyraEmerald, StudioDestination.PANZOID),
        StudioToolTile("Screen Rec", "MediaProjection", Icons.Default.RadioButtonChecked, Color(0xFFEF4444), StudioDestination.SCREEN_RECORDER),
        StudioToolTile("Render Queue", "Multi-Job Export", Icons.Default.MovieCreation, VyraAmber, StudioDestination.RENDER_MANAGER)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    VyraWordmark()
                    Text(
                        if (signedInName != null) "Signed in · $signedInName" else "Local Studio Ready · Offline-First",
                        style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VyraPanelElevated,
                    modifier = Modifier
                        .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
                        .clickable { onNavigate(StudioDestination.CLOUD) }
                        .testTag("home_cloud_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Cloud, contentDescription = "Cloud", tint = if (signedInName != null) VyraEmerald else VyraCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (signedInName != null) "Synced" else "Cloud", style = MaterialTheme.typography.labelMedium.copy(color = VyraTextPrimary))
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF121829), Color(0xFF1B1438), Color(0xFF062C39))
                        )
                    )
                    .border(1.dp, VyraCyan.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Direct, Composite & Grade",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary)
                    )
                    Text(
                        "Full multi-layer editing, node compositing, real PCM music intelligence, bilingual RO/EN AI direction, and live cloud collaboration.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = VyraTextSecondary)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNewProject,
                            colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26)),
                            modifier = Modifier.height(48.dp).testTag("home_new_project_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Project", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { onNavigate(StudioDestination.AI) },
                            modifier = Modifier.height(48.dp).testTag("home_ai_btn")
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VyraViolet, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("VYRA AI", color = VyraTextPrimary)
                        }
                    }
                }
            }
        }

        // Quick Ecosystem Strip (Market, Community, Collab, Batch)
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EcosystemPill("Market", Icons.Default.Storefront, VyraAmber, Modifier.weight(1f)) { onNavigate(StudioDestination.MARKET) }
                EcosystemPill("Community", Icons.Default.Layers, VyraCyan, Modifier.weight(1f)) { onNavigate(StudioDestination.COMMUNITY) }
                EcosystemPill("Collab", Icons.Default.Group, VyraViolet, Modifier.weight(1f)) { onNavigate(StudioDestination.COLLABORATION) }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Recent Projects", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, color = VyraTextPrimary))
                Text(
                    "See All",
                    style = MaterialTheme.typography.labelLarge.copy(color = VyraCyan),
                    modifier = Modifier.clickable { onNavigate(StudioDestination.PROJECTS) }.padding(8.dp)
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(recentProjects.take(6), key = { it.id }) { proj ->
                    val comp = proj.activeComposition
                    Card(
                        colors = CardDefaults.cardColors(containerColor = VyraPanel),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(210.dp)
                            .border(1.dp, VyraBorder, RoundedCornerShape(16.dp))
                            .clickable { onOpenProject(proj) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(listOf(VyraPanelElevated, Color(0xFF0A2433))))
                                    .padding(10.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Text(
                                    "${comp.width}×${comp.height} · ${comp.fps}fps",
                                    style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan)
                                )
                            }
                            Text(proj.name, style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${comp.layers.size} layers · ${comp.durationMs / 1000}s", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                        }
                    }
                }
            }
        }

        item {
            Text("Pro Studios & Post-Production", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold, color = VyraTextPrimary))
        }

        items(proTools.chunked(2)) { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { tool ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = VyraPanel),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                            .clickable { onNavigate(tool.destination) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(tool.accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(tool.icon, contentDescription = tool.title, tint = tool.accent, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tool.title, style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(tool.subtitle, style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun EcosystemPill(label: String, icon: ImageVector, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = VyraPanel,
        modifier = modifier
            .height(50.dp)
            .border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium.copy(color = VyraTextPrimary), maxLines = 1)
        }
    }
}
