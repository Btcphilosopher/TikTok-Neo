package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainNavTab(val label: String) {
    HOME("Home"),
    DISCOVER("Discover"),
    CREATE("Create"),
    INBOX("Inbox"),
    PROFILE("Profile")
}

enum class HomeFeedTab(val label: String) {
    FOLLOWING("Following"),
    FOR_YOU("For You"),
    TRENDING("Trending"),
    RECOMMENDED("Recommended")
}

enum class VideoQualityOption(val code: String, val label: String, val bitrateLabel: String) {
    AUTO_4K("AUTO_4K", "Auto 4K", "Adaptive 24 Mbps"),
    Q_2160P("2160P", "2160P 4K", "4K UHD · H.265"),
    Q_1080P("1080P", "1080P FHD", "Full HD · 60 FPS"),
    Q_720P("720P", "720P HD", "Data Saver · H.264")
}

data class VirtualGift(
    val id: String,
    val name: String,
    val coins: Long,
    val badge: String
)

val NEO_VIRTUAL_GIFTS = listOf(
    VirtualGift("lantern", "Cyber Lantern", 10L, "🏮"),
    VirtualGift("dragon", "Jade Dragon", 100L, "🐉"),
    VirtualGift("pearl", "Pearl Tower", 500L, "🗼"),
    VirtualGift("shuttle", "Orbital Shuttle", 1000L, "🚀")
)

val DISCOVER_CATEGORIES = listOf(
    "All",
    "Chinese Futurism",
    "Technology",
    "Architecture",
    "Robotics",
    "Mobility",
    "Fashion",
    "Music",
    "Business",
    "Gaming",
    "Travel"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val handle: String = "@neo_creator",
    val displayName: String = "Neo Creator",
    val bio: String = "Exploring 2035 Shanghai & Shenzhen in 4K Ultra HD.",
    val email: String? = null,
    val avatarUrl: String? = null,
    val verified: Boolean = true,
    val followersCount: Long = 12840L,
    val followingCount: Long = 186L,
    val totalLikes: Long = 342900L,
    val neoCoins: Long = 2400L,
    val estimatedRevenueUsd: Double = 1840.50,
    val subscriptionEnabled: Boolean = true,
    val subscriptionPriceUsd: Double = 4.99,
    val sponsoredBrand: String? = "Lujiazui Orbital Mobility",
    val preferredQuality: String = "AUTO_4K",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorHandle: String = "@tiktok_neo",
    val creatorName: String = "TikTok Neo",
    val creatorVerified: Boolean = true,
    val title: String = "",
    val caption: String = "",
    val category: String = "Chinese Futurism",
    val hashtags: List<String> = emptyList(),
    val audioTitle: String = "Original Sound - TikTok Neo",
    val subtitleText: String? = null,
    val videoUrl: String = "",
    val thumbnailUrl: String? = null,
    val colorGrade: String? = "Shanghai Dusk",
    val speedRamp: String? = "1.0x Normal",
    val transitionEffect: String? = "Cyber Dissolve",
    val visibility: String = "PUBLIC",
    val qualityLabel: String = "2160P 4K",
    val codec: String = "H.265",
    val fps: Int = 60,
    val durationSec: Int = 18,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val bookmarksCount: Long = 0L,
    val sharesCount: Long = 0L,
    val viewsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorHandle: String = "",
    val authorName: String = "",
    val text: String = "",
    val videoVisibility: String = "PUBLIC",
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveStreamRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostHandle: String = "",
    val hostName: String = "",
    val title: String = "",
    val category: String = "Chinese Futurism",
    val status: String = "LIVE",
    val streamUrl: String = "",
    val viewerCount: Long = 0L,
    val giftsTotalCoins: Long = 0L,
    val slowMode: Boolean = false,
    val pinnedNotice: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderHandle: String = "",
    val message: String = "",
    val giftName: String? = null,
    val giftCoins: Long = 0L,
    val streamStatus: String = "LIVE",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserVideoInteraction(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val liked: Boolean = false,
    val bookmarked: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserFollow(
    @DocumentId val id: String = "",
    val creatorHandle: String = "",
    val creatorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudioProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Untitled Neo Edit",
    val videoUri: String = "",
    val trimStartPct: Double = 0.0,
    val trimEndPct: Double = 1.0,
    val speedPreset: String = "1.0x Normal",
    val colorGrade: String = "Shanghai Dusk",
    val transitionEffect: String = "Cyber Dissolve",
    val audioTrack: String = "Neon Erhu Pulse · 124 BPM",
    val subtitleText: String? = null,
    val hashtags: List<String> = emptyList(),
    val aiSuggestions: String? = null,
    val portraitEnhance: Boolean = true,
    val audioEnhance: Boolean = true,
    val bgRemoval: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InboxItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "NOTIFICATION",
    val senderHandle: String = "",
    val senderName: String = "",
    val message: String = "",
    val unread: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiSearchResult(
    val matchedVideoIds: List<String>,
    val curatorSummary: String
)

data class StudioAiPackage(
    val subtitleText: String,
    val category: String,
    val hashtags: List<String>,
    val editingSuggestions: String,
    val recommendedColorGrade: String
)

fun sanitizeFirestoreId(raw: String): String =
    raw.trim().trimStart('@').replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        .take(120)
        .ifBlank { "item_${System.currentTimeMillis()}" }

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000L -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
}
