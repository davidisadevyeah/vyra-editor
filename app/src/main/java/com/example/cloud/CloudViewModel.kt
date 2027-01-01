package com.example.cloud

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.model.VyraProject
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Auth-gated ViewModel strictly keyed by userId via viewModel(key = uid, factory = ...).
 * Re-checks FirebaseFirestoreException cause chains and emits safe fallback state without crashing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CloudViewModel(
    private val repo: VyraCloudRepository,
    val userId: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _myProfile = MutableStateFlow<VyraUserProfile?>(null)
    val myProfile: StateFlow<VyraUserProfile?> = _myProfile.asStateFlow()

    private val _selectedCollabProjectId = MutableStateFlow<String?>(null)
    val selectedCollabProjectId: StateFlow<String?> = _selectedCollabProjectId.asStateFlow()

    val cloudProjects: StateFlow<List<CloudProjectRecord>> = repo.observeMyCloudProjects()
        .catch { e -> handleStreamError(e, "cloud projects"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val communityPosts: StateFlow<List<CommunityPostRecord>> = repo.observeCommunityPosts()
        .catch { e -> handleStreamError(e, "community feed"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val marketAssets: StateFlow<List<MarketAssetRecord>> = repo.observeMarketAssets()
        .catch { e -> handleStreamError(e, "market"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val collabProjects: StateFlow<List<CollabProjectRecord>> = repo.observeMyCollabProjects()
        .catch { e -> handleStreamError(e, "collaboration"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val collabComments: StateFlow<List<CollabCommentRecord>> = _selectedCollabProjectId
        .flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else repo.observeCollabComments(pid).catch { e -> handleStreamError(e, "comments"); emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val blockedUsers: StateFlow<List<BlockedUserRecord>> = repo.observeBlockedUsers()
        .catch { e -> handleStreamError(e, "blocked list"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarks: StateFlow<List<BookmarkRecord>> = repo.observeBookmarks()
        .catch { e -> handleStreamError(e, "bookmarks"); emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repo.ensureMyProfile()
                .onSuccess { _myProfile.value = it }
                .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
        }
    }

    private fun handleStreamError(error: Throwable, contextLabel: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        _errorBanner.value = "Could not load $contextLabel: ${friendlyFirestoreMessage(fsError ?: error)}"
    }

    fun clearMessages() {
        _statusMessage.value = null
        _errorBanner.value = null
    }

    fun selectCollabProject(id: String?) {
        _selectedCollabProjectId.value = id
    }

    fun updateProfile(displayName: String, handle: String, bio: String) = viewModelScope.launch {
        repo.updateMyProfile(displayName, handle, bio)
            .onSuccess {
                _myProfile.value = _myProfile.value?.copy(displayName = displayName, handle = handle, bio = bio)
                _statusMessage.value = "Creator profile updated."
            }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun syncProjectToCloud(project: VyraProject, shareEnabled: Boolean = false) = viewModelScope.launch {
        repo.uploadProjectToCloud(project, shareEnabled)
            .onSuccess { docId -> _statusMessage.value = "Synced \"${project.name}\" to VYRA Cloud (ID: ${docId.take(12)})." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun deleteCloudProject(projectId: String) = viewModelScope.launch {
        repo.deleteCloudProject(projectId)
            .onSuccess { _statusMessage.value = "Removed project from VYRA Cloud." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun createPost(title: String, caption: String, category: String, styleTag: String) = viewModelScope.launch {
        repo.createCommunityPost(title, caption, category, styleTag)
            .onSuccess { _statusMessage.value = "Post published to VYRA Community." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun toggleLikePost(postId: String) = viewModelScope.launch {
        repo.toggleLikePost(postId)
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun addPostComment(postId: String, text: String) = viewModelScope.launch {
        repo.addPostComment(postId, text)
            .onSuccess { _statusMessage.value = "Comment added." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun deletePost(postId: String) = viewModelScope.launch {
        repo.deletePost(postId)
            .onSuccess { _statusMessage.value = "Post deleted." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun bookmarkItem(itemId: String, itemType: String, title: String) = viewModelScope.launch {
        repo.addBookmark(itemId, itemType, title)
            .onSuccess { _statusMessage.value = "Saved to bookmarks." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun reportContent(targetType: String, targetId: String, reason: String) = viewModelScope.launch {
        repo.submitReport(targetType, targetId, reason)
            .onSuccess { _statusMessage.value = "Report submitted for moderation review." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun blockUser(blockedUid: String) = viewModelScope.launch {
        repo.blockUser(blockedUid)
            .onSuccess { _statusMessage.value = "User blocked." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun unblockUser(blockedUid: String) = viewModelScope.launch {
        repo.unblockUser(blockedUid)
            .onSuccess { _statusMessage.value = "User unblocked." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun publishMarketAsset(
        title: String,
        description: String,
        category: String,
        tagsCsv: String,
        licenseType: String,
        priceLabel: String,
        version: String,
        payloadJson: String
    ) = viewModelScope.launch {
        val tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
        repo.publishMarketAsset(title, description, category, tags, licenseType, priceLabel, version, payloadJson)
            .onSuccess { _statusMessage.value = "Published \"$title\" to VYRA Market." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun downloadMarketAsset(assetId: String) = viewModelScope.launch {
        repo.incrementAssetDownload(assetId)
            .onSuccess { _statusMessage.value = "Asset saved to your Studio." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun rateMarketAsset(assetId: String, stars: Int) = viewModelScope.launch {
        repo.rateMarketAsset(assetId, stars)
            .onSuccess { _statusMessage.value = "Rated $stars★." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun createCollabProject(title: String, description: String, project: VyraProject?) = viewModelScope.launch {
        repo.createCollabProject(title, description, project)
            .onSuccess { pid ->
                _selectedCollabProjectId.value = pid
                _statusMessage.value = "Shared collab room created."
            }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun inviteMember(projectId: String, memberUid: String) = viewModelScope.launch {
        repo.inviteMemberToCollab(projectId, memberUid)
            .onSuccess { _statusMessage.value = "Invited UID to project." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun addCollabComment(projectId: String, memberUids: List<String>, timecodeMs: Long, text: String) = viewModelScope.launch {
        repo.addCollabComment(projectId, memberUids, timecodeMs, text)
            .onSuccess { _statusMessage.value = "Timecode comment pinned." }
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    fun toggleCommentResolved(projectId: String, commentId: String, resolved: Boolean) = viewModelScope.launch {
        repo.toggleCollabCommentResolved(projectId, commentId, resolved)
            .onFailure { _errorBanner.value = friendlyFirestoreMessage(it) }
    }

    class Factory(
        private val repo: VyraCloudRepository,
        private val uid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CloudViewModel(repo, uid) as T
    }
}
