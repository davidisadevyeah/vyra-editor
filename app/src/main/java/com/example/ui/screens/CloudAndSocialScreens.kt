package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cloud.CloudViewModel
import com.example.model.VyraProject
import com.example.ui.theme.VyraAmber
import com.example.ui.theme.VyraBorder
import com.example.ui.theme.VyraCyan
import com.example.ui.theme.VyraEmerald
import com.example.ui.theme.VyraObsidian
import com.example.ui.theme.VyraPanel
import com.example.ui.theme.VyraTextPrimary
import com.example.ui.theme.VyraTextSecondary
import com.example.ui.theme.VyraViolet

@Composable
fun CloudSignInGate(
    title: String,
    subtitle: String,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize().background(VyraObsidian).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = VyraPanel),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = VyraCyan, modifier = Modifier.size(40.dp))
                Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium.copy(color = VyraTextSecondary))
                Text(
                    "All local video editing, AI features, and offline projects continue working without signing in.",
                    style = MaterialTheme.typography.labelSmall.copy(color = VyraEmerald)
                )
                Button(
                    onClick = onSignInClick,
                    colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_sign_in_btn")
                ) { Text("Continue with Google", fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
fun VyraCloudScreen(
    cloudVm: CloudViewModel,
    activeProject: VyraProject?,
    userEmail: String?,
    onRestoreCloudJson: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cloudProjects by cloudVm.cloudProjects.collectAsStateWithLifecycle()
    val profile by cloudVm.myProfile.collectAsStateWithLifecycle()
    val errorBanner by cloudVm.errorBanner.collectAsStateWithLifecycle()
    val statusMsg by cloudVm.statusMessage.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("VYRA Cloud", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("${profile?.displayName ?: "Creator"} · ${userEmail.orEmpty()}", style = MaterialTheme.typography.bodySmall.copy(color = VyraCyan))
                }
                IconButton(onClick = onSignOut) { Icon(Icons.Default.Logout, contentDescription = "Sign out", tint = VyraTextSecondary) }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cloud Storage Overview", style = MaterialTheme.typography.titleSmall.copy(color = VyraTextPrimary))
                    Text("Editable project JSONs synced: ${cloudProjects.size} (max 500 KB per Firestore doc).", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    Text("Note: Binary video/audio media files stay local on-device because Firebase Storage is not provisioned in this environment.", style = MaterialTheme.typography.labelSmall.copy(color = VyraAmber))
                    if (activeProject != null) {
                        Button(
                            onClick = { cloudVm.syncProjectToCloud(activeProject, shareEnabled = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = VyraCyan, contentColor = Color(0xFF001F26)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Sync \"${activeProject.name}\" Now")
                        }
                    }
                }
            }
        }

        statusMsg?.let { item { Text(it, color = VyraEmerald, style = MaterialTheme.typography.bodySmall) } }
        errorBanner?.let { item { Text(it, color = Color(0xFFEF4444), style = MaterialTheme.typography.bodySmall) } }

        items(cloudProjects, key = { it.id }) { rec ->
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(12.dp))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(rec.name, color = VyraTextPrimary, style = MaterialTheme.typography.titleSmall)
                        Text("${rec.resolution} · ${rec.fps}fps · v${rec.version} · ${rec.layerCount} layers", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    }
                    OutlinedButton(onClick = { onRestoreCloudJson(rec.projectJson) }, modifier = Modifier.height(48.dp)) { Text("Restore") }
                    IconButton(onClick = { cloudVm.deleteCloudProject(rec.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete cloud project", tint = Color(0xFFEF4444)) }
                }
            }
        }
    }
}

@Composable
fun VyraCommunityScreen(
    cloudVm: CloudViewModel,
    modifier: Modifier = Modifier
) {
    val posts by cloudVm.communityPosts.collectAsStateWithLifecycle()
    val blocked by cloudVm.blockedUsers.collectAsStateWithLifecycle()
    val blockedSet = remember(blocked) { blocked.map { it.blockedUid }.toSet() }
    var filterCat by remember { mutableStateOf("ALL") }
    var showComposer by remember { mutableStateOf(false) }
    var commentTargetId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(posts, blockedSet, filterCat) {
        posts.filter { it.authorId !in blockedSet && (filterCat == "ALL" || it.category == filterCat) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("VYRA Community", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Live creator feed · Firestore backed", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                Button(onClick = { showComposer = true }, modifier = Modifier.height(48.dp)) { Text("+ Post") }
            }
        }
        item {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL", "EDIT", "SHOWCASE", "TUTORIAL", "EXPERIMENT", "TEMPLATE").forEach { c ->
                    FilterChip(selected = filterCat == c, onClick = { filterCat = c }, label = { Text(c) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item { Text("No community posts yet. Be the first creator to share an edit or tutorial!", style = MaterialTheme.typography.bodyMedium.copy(color = VyraTextSecondary)) }
        }
        items(filtered, key = { it.id }) { post ->
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${post.authorName} · @${post.authorHandle}", style = MaterialTheme.typography.labelMedium.copy(color = VyraCyan))
                        Text(post.category, style = MaterialTheme.typography.labelSmall.copy(color = VyraViolet))
                    }
                    Text(post.title, style = MaterialTheme.typography.titleMedium.copy(color = VyraTextPrimary, fontWeight = FontWeight.SemiBold))
                    Text(post.caption, style = MaterialTheme.typography.bodyMedium.copy(color = VyraTextSecondary))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { cloudVm.toggleLikePost(post.id) }) {
                            Icon(Icons.Default.Favorite, contentDescription = "Like", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${post.likesCount}")
                        }
                        TextButton(onClick = { commentTargetId = post.id }) { Text("Comment (${post.commentsCount})") }
                        IconButton(onClick = { cloudVm.bookmarkItem(post.id, "POST", post.title) }) { Icon(Icons.Default.Bookmark, contentDescription = "Bookmark", tint = VyraTextSecondary) }
                        IconButton(onClick = { cloudVm.reportContent("POST", post.id, "Reported by user") }) { Icon(Icons.Default.Flag, contentDescription = "Report", tint = VyraTextSecondary) }
                        if (post.authorId == cloudVm.userId) {
                            IconButton(onClick = { cloudVm.deletePost(post.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete post", tint = Color(0xFFEF4444)) }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        var title by remember { mutableStateOf("") }
        var caption by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("EDIT") }
        AlertDialog(
            onDismissRequest = { showComposer = false },
            title = { Text("Share to VYRA Community") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = caption, onValueChange = { caption = it }, label = { Text("Caption / breakdown") }, minLines = 3)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("EDIT", "SHOWCASE", "TUTORIAL", "TEMPLATE").forEach { c -> FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { cloudVm.createPost(title, caption, category, ""); showComposer = false }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showComposer = false }) { Text("Cancel") } }
        )
    }

    commentTargetId?.let { pid ->
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { commentTargetId = null },
            title = { Text("Add Comment") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Comment") }) },
            confirmButton = { Button(onClick = { cloudVm.addPostComment(pid, text); commentTargetId = null }) { Text("Post") } },
            dismissButton = { TextButton(onClick = { commentTargetId = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun VyraMarketScreen(
    cloudVm: CloudViewModel,
    modifier: Modifier = Modifier
) {
    val assets by cloudVm.marketAssets.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var showPublish by remember { mutableStateOf(false) }

    val filtered = remember(assets, query) {
        if (query.isBlank()) assets else assets.filter {
            it.title.contains(query, true) || it.category.contains(query, true) || it.tags.any { t -> t.contains(query, true) }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("VYRA Market", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Presets · LUTs · Titles · Templates", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                Button(onClick = { showPublish = true }, modifier = Modifier.height(48.dp)) { Text("Publish") }
            }
        }
        item {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search assets or tags") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        item {
            Text(
                "Note: Paid checkout requires Play Billing integration; creators can currently publish and share free licensed assets.",
                style = MaterialTheme.typography.labelSmall.copy(color = VyraAmber)
            )
        }
        if (filtered.isEmpty()) {
            item { Text("No marketplace assets published yet. Tap Publish to share your first pack!", style = MaterialTheme.typography.bodyMedium.copy(color = VyraTextSecondary)) }
        }
        items(filtered, key = { it.id }) { asset ->
            Card(
                colors = CardDefaults.cardColors(containerColor = VyraPanel),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(asset.title, style = MaterialTheme.typography.titleMedium.copy(color = VyraTextPrimary, fontWeight = FontWeight.SemiBold))
                        Text(asset.priceLabel, style = MaterialTheme.typography.labelMedium.copy(color = VyraEmerald))
                    }
                    Text("by ${asset.creatorName} · ${asset.category} · v${asset.version} · ${asset.licenseType}", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                    Text(asset.description, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("★ ${"%.1f".format(asset.averageRating)} (${asset.ratingCount})", style = MaterialTheme.typography.labelSmall.copy(color = VyraAmber))
                        Text("${asset.downloadsCount} downloads", style = MaterialTheme.typography.labelSmall.copy(color = VyraTextSecondary))
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { cloudVm.rateMarketAsset(asset.id, 5) }) { Icon(Icons.Default.Star, contentDescription = "Rate 5 stars", tint = VyraAmber) }
                        OutlinedButton(onClick = { cloudVm.downloadMarketAsset(asset.id) }, modifier = Modifier.height(48.dp)) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Get")
                        }
                    }
                }
            }
        }
    }

    if (showPublish) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Presets") }
        var tags by remember { mutableStateOf("transition,velocity") }
        AlertDialog(
            onDismissRequest = { showPublish = false },
            title = { Text("Publish Asset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    cloudVm.publishMarketAsset(title, desc, cat, tags, "FREE_CC_BY", "Free", "1.0.0", "{}")
                    showPublish = false
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showPublish = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun CollaborationScreen(
    cloudVm: CloudViewModel,
    activeProject: VyraProject?,
    currentPlayheadMs: Long,
    modifier: Modifier = Modifier
) {
    val rooms by cloudVm.collabProjects.collectAsStateWithLifecycle()
    val comments by cloudVm.collabComments.collectAsStateWithLifecycle()
    val selectedId by cloudVm.selectedCollabProjectId.collectAsStateWithLifecycle()
    val selectedRoom = rooms.firstOrNull { it.id == selectedId } ?: rooms.firstOrNull()
    var showCreate by remember { mutableStateOf(false) }
    var inviteUid by remember { mutableStateOf("") }
    var commentText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(VyraObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Collaborative Editing", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, color = VyraTextPrimary))
                    Text("Shared projects · UID invites · Timecode comments", style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                }
                Button(onClick = { showCreate = true }, modifier = Modifier.height(48.dp)) { Text("New Room") }
            }
        }
        item {
            Text("Your UID: ${cloudVm.userId}", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
        }
        if (rooms.isEmpty()) {
            item { Text("No shared collaboration rooms yet. Create one to invite teammates by UID.", style = MaterialTheme.typography.bodyMedium.copy(color = VyraTextSecondary)) }
        } else {
            item {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rooms.forEach { r ->
                        FilterChip(selected = selectedRoom?.id == r.id, onClick = { cloudVm.selectCollabProject(r.id) }, label = { Text("${r.title} (${r.memberUids.size})") })
                    }
                }
            }
        }
        selectedRoom?.let { room ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyraPanel),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, VyraBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${room.title} · v${room.version}", style = MaterialTheme.typography.titleMedium.copy(color = VyraTextPrimary))
                        Text(room.description, style = MaterialTheme.typography.bodySmall.copy(color = VyraTextSecondary))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = inviteUid, onValueChange = { inviteUid = it }, label = { Text("Teammate UID") }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(onClick = { if (inviteUid.isNotBlank()) { cloudVm.inviteMember(room.id, inviteUid.trim()); inviteUid = "" } }, modifier = Modifier.height(52.dp)) {
                                Icon(Icons.Default.GroupAdd, contentDescription = "Invite")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = commentText, onValueChange = { commentText = it }, label = { Text("Pin comment @ ${currentPlayheadMs}ms") }, singleLine = true, modifier = Modifier.weight(1f))
                            Button(onClick = { if (commentText.isNotBlank()) { cloudVm.addCollabComment(room.id, room.memberUids, currentPlayheadMs, commentText); commentText = "" } }, modifier = Modifier.height(52.dp)) { Text("Pin") }
                        }
                    }
                }
            }
            items(comments, key = { it.id }) { c ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = VyraPanel),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, if (c.resolved) VyraEmerald.copy(alpha = 0.4f) else VyraBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.authorName} @ ${c.timecodeMs}ms", style = MaterialTheme.typography.labelSmall.copy(color = VyraCyan))
                            Text(c.text, style = MaterialTheme.typography.bodyMedium.copy(color = VyraTextPrimary))
                        }
                        TextButton(onClick = { cloudVm.toggleCommentResolved(room.id, c.id, !c.resolved) }) {
                            Text(if (c.resolved) "Reopen" else "Resolve", color = if (c.resolved) VyraTextSecondary else VyraEmerald)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf(activeProject?.name ?: "Shared Edit") }
        var desc by remember { mutableStateOf("Team review & notes") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Collab Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Room Title") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Notes") })
                }
            },
            confirmButton = { Button(onClick = { cloudVm.createCollabProject(title, desc, activeProject); showCreate = false }) { Text("Create") } },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }
}
