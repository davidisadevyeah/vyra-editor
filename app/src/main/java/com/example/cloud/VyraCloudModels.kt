package com.example.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class VyraUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val verified: Boolean = false,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudProjectRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val resolution: String = "1080x1920",
    val fps: Long = 60L,
    val durationMs: Long = 0L,
    val layerCount: Long = 0L,
    val version: Long = 1L,
    val shareEnabled: Boolean = false,
    val projectJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPostRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val title: String = "",
    val caption: String = "",
    val category: String = "EDIT",
    val styleTag: String = "",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityCommentRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketAssetRecord(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Presets",
    val tags: List<String> = emptyList(),
    val licenseType: String = "FREE_CC_BY",
    val priceLabel: String = "Free",
    val version: String = "1.0.0",
    val downloadsCount: Long = 0L,
    val ratingSum: Long = 0L,
    val ratingCount: Long = 0L,
    val payloadJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val averageRating: Float
        get() = if (ratingCount > 0L) ratingSum.toFloat() / ratingCount.toFloat() else 0f
}

@Keep
@IgnoreExtraProperties
data class CollabProjectRecord(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    val version: Long = 1L,
    val status: String = "ACTIVE",
    val projectJson: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CollabCommentRecord(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val projectId: String = "",
    val memberUids: List<String> = emptyList(),
    val timecodeMs: Long = 0L,
    val text: String = "",
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUserRecord(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkRecord(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val itemType: String = "POST",
    val title: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
