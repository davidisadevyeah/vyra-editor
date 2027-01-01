package com.example.cloud

import android.content.Context
import com.example.R
import com.example.core.ProjectSerializer
import com.example.model.VyraProject
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Authenticated Firestore repository for VYRA Cloud, Community, Market, and Collaborative Editing.
 * Strictly binds to R.string.firestore_database_id (never parameterless Firebase.firestore).
 * All queries align 1:1 with firestore.rules allow list predicates.
 */
class VyraCloudRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google to use online features.")

    private fun currentDisplayName(): String =
        auth.currentUser?.displayName?.take(60)?.ifBlank { null } ?: "VYRA Creator"

    private fun currentHandle(): String {
        val base = currentDisplayName().lowercase().replace(Regex("[^a-z0-9_]"), "")
        return (if (base.length >= 2) base.take(24) else "creator_${requireUserId().take(6)}")
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100).ifBlank { UUID.randomUUID().toString() }

    private fun <T> Flow<List<T>>.guardFirestore(op: OperationType, path: String, uid: String): Flow<List<T>> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(fsError ?: error, op, path)
            }
            throw error
        }

    // ---- Profile ----
    suspend fun ensureMyProfile(): Result<VyraUserProfile> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(VyraUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                Result.success(existing ?: VyraUserProfile(id = uid, userId = uid, displayName = currentDisplayName(), handle = currentHandle()))
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to currentDisplayName(),
                    "handle" to currentHandle(),
                    "bio" to "Creator on VYRA Studio",
                    "verified" to false,
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(VyraUserProfile(id = uid, userId = uid, displayName = currentDisplayName(), handle = currentHandle(), bio = "Creator on VYRA Studio"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyProfile(displayName: String, handle: String, bio: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60).ifBlank { return Result.failure(IllegalArgumentException("Display name required")) }
            val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "").take(32)
            if (cleanHandle.length < 2) return Result.failure(IllegalArgumentException("Handle must be at least 2 characters"))
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to bio.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Cloud Projects ----
    fun observeMyCloudProjects(): Flow<List<CloudProjectRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/cloudProjects"
        emitAll(
            db.collection("users").document(uid).collection("cloudProjects")
                .snapshots()
                .map { snap -> snap.toObjects(CloudProjectRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.updatedAt?.seconds ?: 0L } }
                .guardFirestore(OperationType.LIST, path, uid)
        )
    }

    suspend fun uploadProjectToCloud(project: VyraProject, shareEnabled: Boolean = false): Result<String> {
        var path = "users/unauthenticated/cloudProjects"
        return try {
            val uid = requireUserId()
            val docId = sanitizeId(project.id)
            val docRef = db.collection("users").document(uid).collection("cloudProjects").document(docId)
            path = docRef.path
            val json = ProjectSerializer.toJson(project)
            require(json.length <= 490_000) { "Project JSON exceeds 500KB cloud document limit. Remove embedded heavy assets first." }
            val comp = project.activeComposition
            val snap = docRef.get().await()
            if (snap.exists()) {
                val curVer = snap.getLong("version") ?: 1L
                docRef.update(
                    mapOf(
                        "name" to project.name.take(80).ifBlank { "Untitled" },
                        "resolution" to "${comp.width}x${comp.height}".take(24),
                        "fps" to comp.fps.coerceIn(12, 120).toLong(),
                        "durationMs" to comp.durationMs.coerceIn(0L, 600_000L),
                        "layerCount" to comp.layers.size.coerceIn(0, 500).toLong(),
                        "version" to (curVer + 1L),
                        "shareEnabled" to shareEnabled,
                        "projectJson" to json,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to project.name.take(80).ifBlank { "Untitled" },
                        "resolution" to "${comp.width}x${comp.height}".take(24),
                        "fps" to comp.fps.coerceIn(12, 120).toLong(),
                        "durationMs" to comp.durationMs.coerceIn(0L, 600_000L),
                        "layerCount" to comp.layers.size.coerceIn(0, 500).toLong(),
                        "version" to 1L,
                        "shareEnabled" to shareEnabled,
                        "projectJson" to json,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudProject(projectId: String): Result<Unit> {
        var path = "users/unauthenticated/cloudProjects/$projectId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("cloudProjects").document(sanitizeId(projectId))
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Community Feed ----
    fun observeCommunityPosts(): Flow<List<CommunityPostRecord>> = flow {
        val uid = requireUserId()
        val path = "communityPosts"
        emitAll(
            db.collection(path)
                .whereIn("category", listOf("EDIT", "SHOWCASE", "TUTORIAL", "EXPERIMENT", "TEMPLATE"))
                .snapshots()
                .map { snap -> snap.toObjects(CommunityPostRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }
                .guardFirestore(OperationType.LIST, path, uid)
        )
    }

    suspend fun createCommunityPost(title: String, caption: String, category: String, styleTag: String): Result<Unit> {
        val path = "communityPosts"
        return try {
            val uid = requireUserId()
            val validCat = category.uppercase().takeIf { it in listOf("EDIT", "SHOWCASE", "TUTORIAL", "EXPERIMENT", "TEMPLATE") } ?: "EDIT"
            val docRef = db.collection(path).document()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to currentDisplayName(),
                "authorHandle" to currentHandle(),
                "title" to title.trim().take(100).ifBlank { return Result.failure(IllegalArgumentException("Title required")) },
                "caption" to caption.trim().take(1000),
                "category" to validCat,
                "styleTag" to styleTag.trim().take(50).ifBlank { null },
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikePost(postId: String): Result<Boolean> {
        val path = "communityPosts/$postId"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("communityPosts").document(sanitizeId(postId))
            val likeRef = postRef.collection("likes").document(uid)
            val liked = likeRef.get().await().exists()
            val batch = db.batch()
            if (liked) {
                batch.delete(likeRef)
                batch.update(postRef, mapOf("likesCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                batch.set(likeRef, mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                batch.update(postRef, mapOf("likesCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(!liked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addPostComment(postId: String, text: String): Result<Unit> {
        val path = "communityPosts/$postId/comments"
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(500).ifBlank { return Result.failure(IllegalArgumentException("Comment cannot be empty")) }
            val postRef = db.collection("communityPosts").document(sanitizeId(postId))
            val commentRef = postRef.collection("comments").document()
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "authorId" to uid,
                    "authorName" to currentDisplayName(),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(postRef, mapOf("commentsCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "communityPosts/$postId"
        return try {
            requireUserId()
            db.collection("communityPosts").document(sanitizeId(postId)).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Moderation: Reports, Blocks, Bookmarks ----
    suspend fun submitReport(targetType: String, targetId: String, reason: String): Result<Unit> {
        val path = "reports"
        return try {
            val uid = requireUserId()
            val validType = targetType.uppercase().takeIf { it in listOf("POST", "ASSET", "USER", "COMMENT") } ?: "POST"
            val cleanReason = reason.trim().take(400)
            require(cleanReason.length >= 3) { "Please provide a brief reason (3+ chars)." }
            db.collection(path).document().set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to validType,
                    "targetId" to sanitizeId(targetId),
                    "reason" to cleanReason,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeBlockedUsers(): Flow<List<BlockedUserRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/blockedUsers"
        emitAll(
            db.collection("users").document(uid).collection("blockedUsers")
                .snapshots()
                .map { it.toObjects(BlockedUserRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(OperationType.LIST, path, uid)
        )
    }

    suspend fun blockUser(blockedUid: String): Result<Unit> {
        var path = "users/unauthenticated/blockedUsers"
        return try {
            val uid = requireUserId()
            val cleanTarget = sanitizeId(blockedUid)
            val ref = db.collection("users").document(uid).collection("blockedUsers").document(cleanTarget)
            path = ref.path
            ref.set(mapOf("blockedUid" to cleanTarget, "createdAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        var path = "users/unauthenticated/blockedUsers"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blockedUsers").document(sanitizeId(blockedUid))
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBookmarks(): Flow<List<BookmarkRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { it.toObjects(BookmarkRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestore(OperationType.LIST, path, uid)
        )
    }

    suspend fun addBookmark(itemId: String, itemType: String, title: String): Result<Unit> {
        var path = "users/unauthenticated/bookmarks"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeId(itemId)
            val ref = db.collection("users").document(uid).collection("bookmarks").document(cleanId)
            path = ref.path
            ref.set(
                mapOf(
                    "itemId" to cleanId,
                    "itemType" to if (itemType == "ASSET") "ASSET" else "POST",
                    "title" to title.take(100),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- VYRA Market ----
    fun observeMarketAssets(): Flow<List<MarketAssetRecord>> = flow {
        val uid = requireUserId()
        val path = "marketAssets"
        emitAll(
            db.collection(path)
                .whereIn("licenseType", listOf("FREE_CC_BY", "FREE_PERSONAL", "COMMERCIAL_PAID"))
                .snapshots()
                .map { snap -> snap.toObjects(MarketAssetRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }
                .guardFirestore(OperationType.LIST, path, uid)
        )
    }

    suspend fun publishMarketAsset(
        title: String,
        description: String,
        category: String,
        tags: List<String>,
        licenseType: String,
        priceLabel: String,
        version: String,
        payloadJson: String
    ): Result<Unit> {
        val path = "marketAssets"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            val validLicense = licenseType.takeIf { it in listOf("FREE_CC_BY", "FREE_PERSONAL", "COMMERCIAL_PAID") } ?: "FREE_CC_BY"
            val payload = mapOf(
                "creatorId" to uid,
                "creatorName" to currentDisplayName(),
                "title" to cleanTitle,
                "description" to description.trim().take(800),
                "category" to category.trim().take(40).ifBlank { "Presets" },
                "tags" to tags.map { it.trim().take(24) }.filter { it.isNotBlank() }.take(10),
                "licenseType" to validLicense,
                "priceLabel" to priceLabel.trim().take(24).ifBlank { "Free" },
                "version" to version.trim().take(20).ifBlank { "1.0.0" },
                "downloadsCount" to 0L,
                "ratingSum" to 0L,
                "ratingCount" to 0L,
                "payloadJson" to payloadJson.take(240_000).ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection(path).document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementAssetDownload(assetId: String): Result<Unit> {
        val path = "marketAssets/$assetId"
        return try {
            requireUserId()
            db.collection("marketAssets").document(sanitizeId(assetId)).update(
                mapOf("downloadsCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rateMarketAsset(assetId: String, stars: Int): Result<Unit> {
        val path = "marketAssets/$assetId"
        return try {
            requireUserId()
            val clamped = stars.coerceIn(1, 5).toLong()
            db.collection("marketAssets").document(sanitizeId(assetId)).update(
                mapOf(
                    "ratingSum" to FieldValue.increment(clamped),
                    "ratingCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- Collaborative Editing ----
    fun observeMyCollabProjects(): Flow<List<CollabProjectRecord>> = flow {
        val uid = requireUserId()
        val path = "collabProjects"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(CollabProjectRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.updatedAt?.seconds ?: 0L } }
                .guardFirestore(OperationType.LIST, path, uid)
        )
    }

    fun observeCollabComments(projectId: String): Flow<List<CollabCommentRecord>> = flow {
        val uid = requireUserId()
        val cleanId = sanitizeId(projectId)
        val path = "collabProjects/$cleanId/comments"
        emitAll(
            db.collection("collabProjects").document(cleanId).collection("comments")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap -> snap.toObjects(CollabCommentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.timecodeMs } }
                .guardFirestore(OperationType.LIST, path, uid)
        )
    }

    suspend fun createCollabProject(title: String, description: String, project: VyraProject?): Result<String> {
        val path = "collabProjects"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(path).document()
            val json = project?.let { ProjectSerializer.toJson(it).take(490_000) }
            val payload = mapOf(
                "ownerId" to uid,
                "ownerName" to currentDisplayName(),
                "title" to title.trim().take(80).ifBlank { return Result.failure(IllegalArgumentException("Title required")) },
                "description" to description.trim().take(500),
                "memberUids" to listOf(uid),
                "version" to 1L,
                "status" to "ACTIVE",
                "projectJson" to json,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun inviteMemberToCollab(projectId: String, memberUid: String): Result<Unit> {
        val path = "collabProjects/$projectId"
        return try {
            requireUserId()
            val cleanMember = sanitizeId(memberUid)
            db.collection("collabProjects").document(sanitizeId(projectId)).update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(cleanMember),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCollabComment(
        projectId: String,
        memberUids: List<String>,
        timecodeMs: Long,
        text: String
    ): Result<Unit> {
        val cleanPid = sanitizeId(projectId)
        val path = "collabProjects/$cleanPid/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(500).ifBlank { return Result.failure(IllegalArgumentException("Comment required")) }
            val safeMembers = (memberUids + uid).distinct().take(20)
            db.collection("collabProjects").document(cleanPid).collection("comments").document().set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to currentDisplayName(),
                    "projectId" to cleanPid,
                    "memberUids" to safeMembers,
                    "timecodeMs" to timecodeMs.coerceAtLeast(0L),
                    "text" to cleanText,
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCollabCommentResolved(projectId: String, commentId: String, resolved: Boolean): Result<Unit> {
        val path = "collabProjects/$projectId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("collabProjects").document(sanitizeId(projectId))
                .collection("comments").document(sanitizeId(commentId))
                .update(mapOf("resolved" to resolved)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
