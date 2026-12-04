package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.InboxItem
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveStreamRoom
import com.example.data.model.StudioProject
import com.example.data.model.UserFollow
import com.example.data.model.UserProfile
import com.example.data.model.UserVideoInteraction
import com.example.data.model.VideoComment
import com.example.data.model.VideoPost
import com.example.data.model.sanitizeFirestoreId
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NeoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> unwrapFlowError(
        path: String,
        uid: String,
        upstream: Flow<T>
    ): Flow<T> = upstream.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    suspend fun ensureUserProfileAndSeedIfNeeded(
        uid: String,
        displayName: String?,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        val userDocPath = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in UID mismatch." }

            val userRef = db.collection("users").document(uid)
            val existingUser = userRef.get().await()
            if (!existingUser.exists()) {
                val safeName = displayName?.takeIf { it.isNotBlank() }?.take(60) ?: "Shanghai Pioneer"
                val handleBase = safeName.lowercase().replace(Regex("[^a-z0-9]"), "").take(16).ifBlank { "neo" }
                val profilePayload = mapOf(
                    "userId" to uid,
                    "handle" to "@${handleBase}_neo",
                    "displayName" to safeName,
                    "bio" to "4K Futurist Creator · Exploring Shanghai 2035 & Shenzhen Tech Districts.",
                    "email" to email?.take(120),
                    "avatarUrl" to photoUrl?.take(500),
                    "verified" to true,
                    "followersCount" to 14820L,
                    "followingCount" to 124L,
                    "totalLikes" to 384600L,
                    "neoCoins" to 2500L,
                    "estimatedRevenueUsd" to 1920.75,
                    "subscriptionEnabled" to true,
                    "subscriptionPriceUsd" to 4.99,
                    "sponsoredBrand" to "NioSky Orbital Mobility",
                    "preferredQuality" to "AUTO_4K",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(profilePayload).await()
            }

            // Seed public 4K Chinese Futurist feed if empty
            val publicVideosSnap = db.collection("videos")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(1)
                .get()
                .await()

            if (publicVideosSnap.isEmpty) {
                seedInitialVideos(uid)
            }

            // Seed active live streams if empty
            val liveSnap = db.collection("liveStreams")
                .whereEqualTo("status", "LIVE")
                .limit(1)
                .get()
                .await()

            if (liveSnap.isEmpty) {
                seedInitialLiveStreams(uid)
            }

            // Seed user's initial inbox if empty
            val inboxSnap = db.collection("users").document(uid).collection("inboxItems")
                .limit(1)
                .get()
                .await()

            if (inboxSnap.isEmpty) {
                seedInitialInbox(uid)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDocPath)
            Result.failure(e)
        }
    }

    private suspend fun seedInitialVideos(uid: String) {
        val batch = db.batch()
        val starterVideos = listOf(
            mapOf(
                "id" to "neo_shanghai_skyline_2035",
                "userId" to uid,
                "creatorHandle" to "@TikTok",
                "creatorName" to "TikTok Neo Official",
                "creatorVerified" to true,
                "title" to "Pudong Orbital Dusk 2035",
                "caption" to "Discover a more connected world over Lujiazui & Yu Garden Lanterns #Futurism #China #Innovation #TikTok",
                "category" to "Chinese Futurism",
                "hashtags" to listOf("#Futurism", "#China", "#Innovation", "#Shanghai2035"),
                "audioTitle" to "Original Sound - TikTok Neo",
                "subtitleText" to "Autonomous sky-cruisers glide above the Huangpu River as heritage eaves glow beneath 2035 Pudong towers.",
                "videoUrl" to "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                "colorGrade" to "Shanghai Dusk",
                "speedRamp" to "1.0x Normal",
                "transitionEffect" to "Cyber Dissolve",
                "visibility" to "PUBLIC",
                "qualityLabel" to "2160P 4K",
                "codec" to "H.265",
                "fps" to 60,
                "durationSec" to 15,
                "likesCount" to 325600L,
                "commentsCount" to 12800L,
                "bookmarksCount" to 74200L,
                "sharesCount" to 28900L,
                "viewsCount" to 4280000L
            ),
            mapOf(
                "id" to "neo_shenzhen_robotics",
                "userId" to uid,
                "creatorHandle" to "@shenzhen_labs",
                "creatorName" to "Shenzhen Robotics Lab",
                "creatorVerified" to true,
                "title" to "Bionic Atelier · Nanshan District",
                "caption" to "Zero-latency dexterous assembly in our 2033 Shenzhen micro-factory #Robotics #Technology #Shenzhen",
                "category" to "Robotics",
                "hashtags" to listOf("#Robotics", "#Technology", "#Shenzhen", "#AI"),
                "audioTitle" to "Quantum Jade Synth · 128 BPM",
                "subtitleText" to "Sub-millimeter tactile actuators calibrate carbon-silk aerospace weaves at 60 frames per second.",
                "videoUrl" to "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                "colorGrade" to "Shenzhen Cyber",
                "speedRamp" to "Dynamic Ramp",
                "transitionEffect" to "Cyan Wipe",
                "visibility" to "PUBLIC",
                "qualityLabel" to "2160P 4K",
                "codec" to "H.265",
                "fps" to 60,
                "durationSec" to 15,
                "likesCount" to 184200L,
                "commentsCount" to 4920L,
                "bookmarksCount" to 39100L,
                "sharesCount" to 11400L,
                "viewsCount" to 1950000L
            ),
            mapOf(
                "id" to "neo_maglev_express_2034",
                "userId" to uid,
                "creatorHandle" to "@maglev_horizon",
                "creatorName" to "Horizon Rail China",
                "creatorVerified" to true,
                "title" to "650 km/h Maglev Through Chongqing",
                "caption" to "Vacuum-tube skyway slicing through neon river mist at twilight #Mobility #HighSpeedRail #Architecture",
                "category" to "Mobility",
                "hashtags" to listOf("#Mobility", "#HighSpeedRail", "#Chongqing", "#EV"),
                "audioTitle" to "Maglev Doppler Drive · 132 BPM",
                "subtitleText" to "Boarding the 18:40 superconducting express from Pudong Terminal to Hangzhou Innovation Hub.",
                "videoUrl" to "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
                "colorGrade" to "Jade Monochrome",
                "speedRamp" to "1.5x Hyper",
                "transitionEffect" to "Neo Glitch",
                "visibility" to "PUBLIC",
                "qualityLabel" to "2160P 4K",
                "codec" to "AV1",
                "fps" to 60,
                "durationSec" to 15,
                "likesCount" to 241800L,
                "commentsCount" to 8150L,
                "bookmarksCount" to 52300L,
                "sharesCount" to 19200L,
                "viewsCount" to 3120000L
            ),
            mapOf(
                "id" to "neo_hanfu_runway_2035",
                "userId" to uid,
                "creatorHandle" to "@hanfu_vogue",
                "creatorName" to "Celestial Silk Couture",
                "creatorVerified" to true,
                "title" to "Photonic Silk Runway · West Bund",
                "caption" to "Electro-luminescent Neo-Hanfu woven with optical fibers at Shanghai Fashion Week #Fashion #DigitalArt",
                "category" to "Fashion",
                "hashtags" to listOf("#Fashion", "#NeoHanfu", "#Shanghai", "#Luxury"),
                "audioTitle" to "Guzheng Midnight Bass · Original",
                "subtitleText" to "Hand-embroidered Suzhou silk reacts dynamically to spatial audio frequencies on the glass runway.",
                "videoUrl" to "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
                "colorGrade" to "Imperial Gold",
                "speedRamp" to "0.5x Slow-Mo",
                "transitionEffect" to "Silk Fade",
                "visibility" to "PUBLIC",
                "qualityLabel" to "2160P 4K",
                "codec" to "H.265",
                "fps" to 60,
                "durationSec" to 60,
                "likesCount" to 159400L,
                "commentsCount" to 3760L,
                "bookmarksCount" to 44800L,
                "sharesCount" to 9600L,
                "viewsCount" to 1640000L
            ),
            mapOf(
                "id" to "neo_suzhou_pavilion_art",
                "userId" to uid,
                "creatorHandle" to "@digital_suzhou",
                "creatorName" to "Suzhou Holo-Pavilion",
                "creatorVerified" to false,
                "title" to "Holographic Water Courtyard 2033",
                "caption" to "Supermodernist limestone hotel meeting classical koi reflections #Architecture #Travel #DigitalArt",
                "category" to "Architecture",
                "hashtags" to listOf("#Architecture", "#Travel", "#Suzhou", "#Hotels2035"),
                "audioTitle" to "Rain on Glass Eaves · Spatial Mix",
                "subtitleText" to "Architectural water acoustics harmonize with suspended kinetic lantern arrays.",
                "videoUrl" to "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
                "colorGrade" to "Shanghai Dusk",
                "speedRamp" to "1.0x Normal",
                "transitionEffect" to "Silk Fade",
                "visibility" to "PUBLIC",
                "qualityLabel" to "1080P FHD",
                "codec" to "H.264",
                "fps" to 60,
                "durationSec" to 15,
                "likesCount" to 94100L,
                "commentsCount" to 2190L,
                "bookmarksCount" to 31200L,
                "sharesCount" to 5400L,
                "viewsCount" to 890000L
            )
        )

        starterVideos.forEach { raw ->
            val docId = raw["id"] as String
            val docRef = db.collection("videos").document(docId)
            val payload = raw.filterKeys { it != "id" } + mapOf(
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(docRef, payload)
        }
        batch.commit().await()
    }

    private suspend fun seedInitialLiveStreams(uid: String) {
        val batch = db.batch()
        val streams = listOf(
            Triple(
                "live_lujiazui_drone_2035",
                mapOf(
                    "hostId" to uid,
                    "hostHandle" to "@shanghai_neo",
                    "hostName" to "Lin Wei · Lujiazui",
                    "title" to "4K Skybridge Sunset & Flying EV Traffic Live",
                    "category" to "Chinese Futurism",
                    "status" to "LIVE",
                    "streamUrl" to "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
                    "viewerCount" to 4820L,
                    "giftsTotalCoins" to 18400L,
                    "slowMode" to false,
                    "pinnedNotice" to "Welcome to Lujiazui Skybridge 2035! Send a Pearl Tower to trigger rooftop light sync."
                ),
                "Welcome everyone to our 4K 60fps broadcast above the Huangpu River!"
            ),
            Triple(
                "live_shenzhen_drone_show",
                mapOf(
                    "hostId" to uid,
                    "hostHandle" to "@shenzhen_labs",
                    "hostName" to "Shenzhen Bay Tech",
                    "title" to "5,000 Autonomous Drones Rehearsal · Talent Park",
                    "category" to "Technology",
                    "status" to "LIVE",
                    "streamUrl" to "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
                    "viewerCount" to 3190L,
                    "giftsTotalCoins" to 9600L,
                    "slowMode" to false,
                    "pinnedNotice" to "Real-time telemetry HUD active · Q&A on swarm choreography."
                ),
                "Swarm formation delta initiating over Shenzhen Bay!"
            )
        )

        streams.forEach { (streamId, data, firstMsg) ->
            val streamRef = db.collection("liveStreams").document(streamId)
            batch.set(
                streamRef,
                data + mapOf(
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val msgRef = streamRef.collection("messages").document("msg_welcome")
            batch.set(
                msgRef,
                mapOf(
                    "senderId" to uid,
                    "senderHandle" to (data["hostHandle"] as String),
                    "message" to firstMsg,
                    "giftCoins" to 0L,
                    "streamStatus" to "LIVE",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    private suspend fun seedInitialInbox(uid: String) {
        val batch = db.batch()
        val items = listOf(
            mapOf(
                "id" to "inbox_welcome_neo",
                "category" to "NOTIFICATION",
                "senderHandle" to "@TikTok",
                "senderName" to "TikTok Neo Studio",
                "message" to "4K Ultra HD H.265 encoding & Gemini AI Studio unlocked on your creator profile.",
                "unread" to true
            ),
            mapOf(
                "id" to "inbox_dm_shenzhen",
                "category" to "DM",
                "senderHandle" to "@shenzhen_labs",
                "senderName" to "Shenzhen Robotics Lab",
                "message" to "Would love to co-produce a 4K spatial reel at our Nanshan bionic lab next week!",
                "unread" to true
            ),
            mapOf(
                "id" to "inbox_mention_hanfu",
                "category" to "MENTION",
                "senderHandle" to "@hanfu_vogue",
                "senderName" to "Celestial Silk Couture",
                "message" to "Mentioned you in #Shanghai2035 photonic silk behind-the-scenes.",
                "unread" to false
            ),
            mapOf(
                "id" to "inbox_live_lujiazui",
                "category" to "LIVE",
                "senderHandle" to "@maglev_horizon",
                "senderName" to "Horizon Rail China",
                "message" to "Scheduled a 4K sunset maglev test broadcast from Pudong Terminal.",
                "unread" to true
            )
        )

        items.forEach { item ->
            val id = item["id"] as String
            val ref = db.collection("users").document(uid).collection("inboxItems").document(id)
            batch.set(
                ref,
                item.filterKeys { it != "id" } + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = requireUserId()
        check(activeUid == uid)
        val path = "users/$uid"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("users").document(uid)
                    .snapshots()
                    .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    fun observePublicVideos(uid: String): Flow<List<VideoPost>> = flow {
        requireUserId()
        val path = "videos"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("videos")
                    .whereEqualTo("visibility", "PUBLIC")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.viewsCount }
                    }
            )
        )
    }

    fun observeMyVideos(uid: String): Flow<List<VideoPost>> = flow {
        requireUserId()
        val path = "videos"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("videos")
                    .whereEqualTo("userId", uid)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    fun observeInteractions(uid: String): Flow<Map<String, UserVideoInteraction>> = flow {
        requireUserId()
        val path = "users/$uid/interactions"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("users").document(uid).collection("interactions")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(UserVideoInteraction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .associateBy { it.videoId }
                    }
            )
        )
    }

    fun observeFollows(uid: String): Flow<Set<String>> = flow {
        requireUserId()
        val path = "users/$uid/follows"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("users").document(uid).collection("follows")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(UserFollow::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .map { it.creatorHandle }
                            .toSet()
                    }
            )
        )
    }

    fun observeComments(videoId: String, uid: String): Flow<List<VideoComment>> = flow {
        requireUserId()
        val path = "videos/$videoId/comments"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("videos").document(videoId).collection("comments")
                    .whereEqualTo("videoVisibility", "PUBLIC")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    fun observeLiveStreams(uid: String): Flow<List<LiveStreamRoom>> = flow {
        requireUserId()
        val path = "liveStreams"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("liveStreams")
                    .whereEqualTo("status", "LIVE")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(LiveStreamRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.viewerCount }
                    }
            )
        )
    }

    fun observeLiveMessages(streamId: String, uid: String): Flow<List<LiveChatMessage>> = flow {
        requireUserId()
        val path = "liveStreams/$streamId/messages"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("liveStreams").document(streamId).collection("messages")
                    .whereEqualTo("streamStatus", "LIVE")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(LiveChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    }
            )
        )
    }

    fun observeStudioProjects(uid: String): Flow<List<StudioProject>> = flow {
        requireUserId()
        val path = "users/$uid/studioProjects"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("users").document(uid).collection("studioProjects")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(StudioProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    }
            )
        )
    }

    fun observeInbox(uid: String): Flow<List<InboxItem>> = flow {
        requireUserId()
        val path = "users/$uid/inboxItems"
        emitAll(
            unwrapFlowError(
                path = path,
                uid = uid,
                upstream = db.collection("users").document(uid).collection("inboxItems")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(InboxItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
            )
        )
    }

    suspend fun toggleLike(video: VideoPost, currentlyLiked: Boolean, currentlyBookmarked: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "videos/${video.id}"
        return try {
            val activeUid = requireUserId()
            val safeVideoId = sanitizeFirestoreId(video.id)
            val delta = if (currentlyLiked) {
                if (video.likesCount > 0L) -1L else 0L
            } else {
                1L
            }
            val batch = db.batch()
            val interactionRef = db.collection("users").document(activeUid).collection("interactions").document(safeVideoId)
            batch.set(
                interactionRef,
                mapOf(
                    "videoId" to safeVideoId,
                    "liked" to !currentlyLiked,
                    "bookmarked" to currentlyBookmarked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (delta != 0L) {
                val videoRef = db.collection("videos").document(safeVideoId)
                batch.update(
                    videoRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(video: VideoPost, currentlyLiked: Boolean, currentlyBookmarked: Boolean): Result<Unit> {
        val path = "videos/${video.id}"
        return try {
            val activeUid = requireUserId()
            val safeVideoId = sanitizeFirestoreId(video.id)
            val delta = if (currentlyBookmarked) {
                if (video.bookmarksCount > 0L) -1L else 0L
            } else {
                1L
            }
            val batch = db.batch()
            val interactionRef = db.collection("users").document(activeUid).collection("interactions").document(safeVideoId)
            batch.set(
                interactionRef,
                mapOf(
                    "videoId" to safeVideoId,
                    "liked" to currentlyLiked,
                    "bookmarked" to !currentlyBookmarked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (delta != 0L) {
                val videoRef = db.collection("videos").document(safeVideoId)
                batch.update(
                    videoRef,
                    mapOf(
                        "bookmarksCount" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordShare(videoId: String): Result<Unit> {
        val safeId = sanitizeFirestoreId(videoId)
        val path = "videos/$safeId"
        return try {
            requireUserId()
            db.collection("videos").document(safeId).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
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

    suspend fun toggleFollow(creatorHandle: String, creatorName: String, currentlyFollowing: Boolean): Result<Unit> {
        val creatorDocId = sanitizeFirestoreId(creatorHandle)
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/follows/$creatorDocId"
        return try {
            val uid = requireUserId()
            val followRef = db.collection("users").document(uid).collection("follows").document(creatorDocId)
            val userRef = db.collection("users").document(uid)
            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(followRef)
                batch.update(
                    userRef,
                    mapOf(
                        "followingCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    followRef,
                    mapOf(
                        "creatorHandle" to creatorHandle.take(40),
                        "creatorName" to creatorName.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    userRef,
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        videoId: String,
        authorHandle: String,
        authorName: String,
        text: String
    ): Result<Unit> {
        val safeVideoId = sanitizeFirestoreId(videoId)
        val commentId = "c_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "videos/$safeVideoId/comments/$commentId"
        return try {
            val uid = requireUserId()
            val trimmed = text.trim().take(400)
            require(trimmed.isNotEmpty()) { "Comment cannot be empty" }

            val batch = db.batch()
            val commentRef = db.collection("videos").document(safeVideoId).collection("comments").document(commentId)
            batch.set(
                commentRef,
                mapOf(
                    "authorId" to uid,
                    "authorHandle" to authorHandle.take(40).ifBlank { "@neo_creator" },
                    "authorName" to authorName.take(60).ifBlank { "Neo Creator" },
                    "text" to trimmed,
                    "videoVisibility" to "PUBLIC",
                    "likesCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("videos").document(safeVideoId),
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishVideoFromStudio(
        profile: UserProfile,
        title: String,
        caption: String,
        category: String,
        hashtags: List<String>,
        audioTrack: String,
        subtitleText: String?,
        videoUrl: String,
        colorGrade: String,
        speedRamp: String,
        transitionEffect: String,
        qualityLabel: String
    ): Result<String> {
        val videoId = "vid_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "videos/$videoId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120).ifBlank { "Shanghai Neo 4K Reel" }
            val cleanCategory = category.trim().take(40).ifBlank { "Chinese Futurism" }
            val cleanTags = hashtags.map { it.trim() }.filter { it.isNotBlank() }.take(12)
            val cleanQuality = if (qualityLabel in listOf("2160P 4K", "1080P FHD", "720P HD")) qualityLabel else "2160P 4K"
            val validVideoUrl = videoUrl.trim().take(1000).ifBlank {
                "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
            }

            val payload = mapOf(
                "userId" to uid,
                "creatorHandle" to profile.handle.take(40).ifBlank { "@neo_creator" },
                "creatorName" to profile.displayName.take(60).ifBlank { "Neo Creator" },
                "creatorVerified" to profile.verified,
                "title" to cleanTitle,
                "caption" to caption.trim().take(500),
                "category" to cleanCategory,
                "hashtags" to cleanTags,
                "audioTitle" to audioTrack.trim().take(120).ifBlank { "Original Sound - TikTok Neo" },
                "subtitleText" to subtitleText?.trim()?.take(2000)?.takeIf { it.isNotBlank() },
                "videoUrl" to validVideoUrl,
                "colorGrade" to colorGrade.take(40),
                "speedRamp" to speedRamp.take(40),
                "transitionEffect" to transitionEffect.take(40),
                "visibility" to "PUBLIC",
                "qualityLabel" to cleanQuality,
                "codec" to "H.265",
                "fps" to 60,
                "durationSec" to 18,
                "likesCount" to 1L,
                "commentsCount" to 0L,
                "bookmarksCount" to 0L,
                "sharesCount" to 0L,
                "viewsCount" to 12L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("videos").document(videoId).set(payload).await()
            Result.success(videoId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStudioProject(project: StudioProject): Result<Unit> {
        val uid = auth.currentUser?.uid
        val projId = if (project.id.isNotBlank()) sanitizeFirestoreId(project.id)
        else "proj_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/${uid ?: "unauth"}/studioProjects/$projId"
        return try {
            val activeUid = requireUserId()
            val payload = mapOf(
                "userId" to activeUid,
                "title" to project.title.trim().take(120).ifBlank { "Untitled Neo Edit" },
                "videoUri" to project.videoUri.take(1000),
                "trimStartPct" to project.trimStartPct.coerceIn(0.0, 1.0),
                "trimEndPct" to project.trimEndPct.coerceIn(project.trimStartPct.coerceIn(0.0, 1.0), 1.0),
                "speedPreset" to project.speedPreset.take(30),
                "colorGrade" to project.colorGrade.take(40),
                "transitionEffect" to project.transitionEffect.take(40),
                "audioTrack" to project.audioTrack.take(120),
                "subtitleText" to project.subtitleText?.take(2000)?.takeIf { it.isNotBlank() },
                "hashtags" to project.hashtags.take(12),
                "aiSuggestions" to project.aiSuggestions?.take(2000)?.takeIf { it.isNotBlank() },
                "portraitEnhance" to project.portraitEnhance,
                "audioEnhance" to project.audioEnhance,
                "bgRemoval" to project.bgRemoval,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            db.collection("users").document(activeUid).collection("studioProjects")
                .document(projId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun startLiveStream(profile: UserProfile, title: String, category: String): Result<String> {
        val streamId = "live_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "liveStreams/$streamId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "hostId" to uid,
                "hostHandle" to profile.handle.take(40),
                "hostName" to profile.displayName.take(60),
                "title" to title.trim().take(120).ifBlank { "Live 4K Showcase · Shanghai Neo" },
                "category" to category.take(40).ifBlank { "Chinese Futurism" },
                "status" to "LIVE",
                "streamUrl" to "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
                "viewerCount" to 128L,
                "giftsTotalCoins" to 0L,
                "slowMode" to false,
                "pinnedNotice" to "4K Broadcast Online · Low-latency WebSocket Sync",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("liveStreams").document(streamId).set(payload).await()
            Result.success(streamId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendLiveMessageOrGift(
        streamId: String,
        senderHandle: String,
        message: String,
        giftName: String? = null,
        giftCoins: Long = 0L
    ): Result<Unit> {
        val safeStreamId = sanitizeFirestoreId(streamId)
        val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "liveStreams/$safeStreamId/messages/$msgId"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val msgRef = db.collection("liveStreams").document(safeStreamId).collection("messages").document(msgId)
            val payload = mapOf(
                "senderId" to uid,
                "senderHandle" to senderHandle.take(40).ifBlank { "@neo_viewer" },
                "message" to message.trim().take(300).ifBlank { "Joined the 4K stream" },
                "giftName" to giftName?.take(40),
                "giftCoins" to giftCoins.coerceAtLeast(0L),
                "streamStatus" to "LIVE",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(msgRef, payload)

            if (giftCoins > 0L) {
                batch.update(
                    db.collection("liveStreams").document(safeStreamId),
                    mapOf(
                        "giftsTotalCoins" to FieldValue.increment(giftCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLiveSlowMode(stream: LiveStreamRoom): Result<Unit> {
        val safeId = sanitizeFirestoreId(stream.id)
        val path = "liveStreams/$safeId"
        return try {
            requireUserId()
            db.collection("liveStreams").document(safeId).update(
                mapOf(
                    "slowMode" to !stream.slowMode,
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

    suspend fun updateProfileSettings(
        displayName: String,
        bio: String,
        preferredQuality: String,
        subscriptionEnabled: Boolean,
        sponsoredBrand: String?
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauth"}"
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(60).ifBlank { "Neo Creator" },
                "bio" to bio.trim().take(240),
                "preferredQuality" to preferredQuality,
                "subscriptionEnabled" to subscriptionEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!sponsoredBrand.isNullOrBlank()) {
                updates["sponsoredBrand"] = sponsoredBrand.trim().take(80)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markInboxRead(itemId: String): Result<Unit> {
        val safeId = sanitizeFirestoreId(itemId)
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/inboxItems/$safeId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("inboxItems").document(safeId)
                .update(
                    mapOf(
                        "unread" to false,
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

    suspend fun sendDirectMessage(recipientHandle: String, recipientName: String, message: String): Result<Unit> {
        val itemId = "dm_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/${auth.currentUser?.uid ?: "unauth"}/inboxItems/$itemId"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).collection("inboxItems").document(itemId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "category" to "DM",
                        "senderHandle" to recipientHandle.take(40).ifBlank { "@shanghai_neo" },
                        "senderName" to recipientName.take(60).ifBlank { "Creator DM" },
                        "message" to "You: ${message.trim()}".take(500),
                        "unread" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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
}
