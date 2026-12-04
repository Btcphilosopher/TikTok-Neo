package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HomeFeedTab
import com.example.data.model.UiState
import com.example.data.model.UserVideoInteraction
import com.example.data.model.VideoComment
import com.example.data.model.VideoPost
import com.example.data.model.VideoQualityOption
import com.example.data.model.formatCompactCount
import com.example.ui.components.NeoVideoPlayer
import com.example.ui.theme.CyanGlassBorder
import com.example.ui.theme.DeepJadeSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistSilver
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianGlass
import com.example.ui.viewmodel.TikTokNeoViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: TikTokNeoViewModel,
    onOpenLive: () -> Unit,
    onOpenSearch: () -> Unit,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val activeTab by viewModel.homeFeedTab.collectAsStateWithLifecycle()
    val interactions by viewModel.interactionsState.collectAsStateWithLifecycle()
    val follows by viewModel.followsState.collectAsStateWithLifecycle()
    val focusedVideoId by viewModel.focusedVideoId.collectAsStateWithLifecycle()

    val selectedQuality by viewModel.selectedQuality.collectAsStateWithLifecycle()
    val playbackSpeed by viewModel.playbackSpeed.collectAsStateWithLifecycle()
    val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
    val loopEnabled by viewModel.loopEnabled.collectAsStateWithLifecycle()
    val subtitlesEnabled by viewModel.subtitlesEnabled.collectAsStateWithLifecycle()
    val translatedSubtitles by viewModel.translatedSubtitles.collectAsStateWithLifecycle()
    val isTranslating by viewModel.isTranslating.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()

    var commentsTargetVideo by remember { mutableStateOf<VideoPost?>(null) }
    var showQualitySheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightAbyss)
    ) {
        when (val state = feedState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = ElectricCyan)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Initializing 4K Neo Feed...",
                            style = MaterialTheme.typography.labelLarge,
                            color = MistSilver
                        )
                    }
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = ObsidianGlass,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Feed Sync Issue",
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonMagenta
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistSilver
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                val filteredVideos = remember(state.data, activeTab, follows) {
                    when (activeTab) {
                        HomeFeedTab.FOR_YOU -> state.data
                        HomeFeedTab.FOLLOWING -> state.data.filter { follows.contains(it.creatorHandle) }.ifEmpty { state.data }
                        HomeFeedTab.TRENDING -> state.data.sortedByDescending { it.likesCount + it.viewsCount }
                        HomeFeedTab.RECOMMENDED -> state.data.sortedByDescending { it.bookmarksCount }
                    }
                }

                if (filteredVideos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No videos yet. Tap Create to publish in 4K!",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MistSilver
                        )
                    }
                } else {
                    val pagerState = rememberPagerState(pageCount = { filteredVideos.size })

                    LaunchedEffect(focusedVideoId, filteredVideos) {
                        if (!focusedVideoId.isNullOrBlank()) {
                            val idx = filteredVideos.indexOfFirst { it.id == focusedVideoId }
                            if (idx >= 0) {
                                pagerState.animateScrollToPage(idx)
                                viewModel.focusVideo(null)
                            }
                        }
                    }

                    VerticalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val video = filteredVideos[page]
                        val isCurrentPage = pagerState.currentPage == page
                        val interaction = interactions[video.id] ?: UserVideoInteraction(videoId = video.id)
                        val isFollowing = follows.contains(video.creatorHandle)

                        VideoFeedPage(
                            video = video,
                            isActive = isCurrentPage,
                            interaction = interaction,
                            isFollowing = isFollowing,
                            selectedQuality = selectedQuality,
                            playbackSpeed = playbackSpeed,
                            isMuted = isMuted,
                            loopEnabled = loopEnabled,
                            subtitlesEnabled = subtitlesEnabled,
                            translatedSubtitle = translatedSubtitles[video.id],
                            isTranslating = isTranslating,
                            onToggleLike = { viewModel.toggleLike(video) },
                            onEnsureLiked = {
                                if (!interaction.liked) viewModel.toggleLike(video)
                            },
                            onOpenComments = {
                                commentsTargetVideo = video
                                viewModel.openComments(video.id)
                            },
                            onToggleBookmark = { viewModel.toggleBookmark(video) },
                            onShare = { viewModel.shareVideo(video) },
                            onToggleFollow = { viewModel.toggleFollow(video.creatorHandle, video.creatorName) },
                            onTranslateSubtitle = { lang -> viewModel.translateVideoSubtitle(video, lang) },
                            onOpenPlaybackSheet = { showQualitySheet = true }
                        )
                    }
                }
            }
        }

        // Top Translucent Chinese Futurist Navigation Bar
        HomeTopOverlayBar(
            activeTab = activeTab,
            onSelectTab = viewModel::selectHomeFeedTab,
            onOpenLive = onOpenLive,
            onOpenSearch = onOpenSearch,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    // Comments Drawer
    commentsTargetVideo?.let { video ->
        CommentsBottomSheet(
            video = video,
            commentsState = commentsState,
            onDismiss = {
                commentsTargetVideo = null
                viewModel.openComments(null)
            },
            onSendComment = { text ->
                viewModel.submitComment(video.id, text)
            }
        )
    }

    // 4K Quality, Speed, Audio & PiP Controls Sheet
    if (showQualitySheet) {
        PlaybackControlsBottomSheet(
            selectedQuality = selectedQuality,
            playbackSpeed = playbackSpeed,
            isMuted = isMuted,
            loopEnabled = loopEnabled,
            subtitlesEnabled = subtitlesEnabled,
            onSelectQuality = viewModel::setQualityOption,
            onSelectSpeed = viewModel::setPlaybackSpeed,
            onToggleMute = viewModel::toggleMute,
            onToggleLoop = viewModel::toggleLoop,
            onToggleSubtitles = viewModel::toggleSubtitles,
            onEnterPip = {
                showQualitySheet = false
                onEnterPip()
            },
            onDismiss = { showQualitySheet = false }
        )
    }
}

@Composable
private fun HomeTopOverlayBar(
    activeTab: HomeFeedTab,
    onSelectTab: (HomeFeedTab) -> Unit,
    onOpenLive: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // LIVE badge
        Surface(
            onClick = onOpenLive,
            color = GlassSurface,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.65f)),
            modifier = Modifier.testTag("home_live_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LiveTv,
                    contentDescription = "Live Streams",
                    tint = NeonMagenta,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.labelMedium,
                    color = FrostWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Scrollable Feed Tabs
        LazyRow(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(HomeFeedTab.entries) { tab ->
                val isSelected = tab == activeTab
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("home_tab_${tab.name.lowercase()}")
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) FrostWhite else FrostWhite.copy(alpha = 0.68f)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(if (isSelected) 22.dp else 0.dp)
                            .height(2.5.dp)
                            .background(
                                brush = Brush.horizontalGradient(listOf(ElectricCyan, NeonMagenta)),
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
        }

        // AI Search button
        Surface(
            onClick = onOpenSearch,
            color = GlassSurface,
            shape = CircleShape,
            border = BorderStroke(1.dp, CyanGlassBorder),
            modifier = Modifier
                .size(40.dp)
                .testTag("home_search_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "AI Video Search",
                    tint = ElectricCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun VideoFeedPage(
    video: VideoPost,
    isActive: Boolean,
    interaction: UserVideoInteraction,
    isFollowing: Boolean,
    selectedQuality: VideoQualityOption,
    playbackSpeed: Float,
    isMuted: Boolean,
    loopEnabled: Boolean,
    subtitlesEnabled: Boolean,
    translatedSubtitle: String?,
    isTranslating: Boolean,
    onToggleLike: () -> Unit,
    onEnsureLiked: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onToggleFollow: () -> Unit,
    onTranslateSubtitle: (String) -> Unit,
    onOpenPlaybackSheet: () -> Unit
) {
    var isPausedByUser by remember(video.id) { mutableStateOf(false) }
    var showDoubleTapHeart by remember { mutableStateOf(false) }
    var showLanguageBar by remember { mutableStateOf(false) }

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(700)
            showDoubleTapHeart = false
        }
    }

    val spinTransition = rememberInfiniteTransition(label = "discSpin")
    val discAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discAngle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(video.id) {
                detectTapGestures(
                    onTap = { isPausedByUser = !isPausedByUser },
                    onDoubleTap = {
                        showDoubleTapHeart = true
                        onEnsureLiked()
                    }
                )
            }
    ) {
        NeoVideoPlayer(
            videoUrl = video.videoUrl,
            isActive = isActive,
            isPausedByUser = isPausedByUser,
            playbackSpeed = playbackSpeed,
            isMuted = isMuted,
            loopEnabled = loopEnabled,
            isFlagshipHero = video.id == "neo_shanghai_skyline_2035" || video.category == "Chinese Futurism",
            modifier = Modifier.fillMaxSize()
        )

        // Subtle legibility gradient at bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MidnightAbyss.copy(alpha = 0.72f),
                            MidnightAbyss.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        // Double-tap heart burst
        AnimatedVisibility(
            visible = showDoubleTapHeart,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = "Liked",
                tint = NeonMagenta,
                modifier = Modifier.size(104.dp)
            )
        }

        // Bottom Content Row: Metadata Left + Action Rail Right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 12.dp, bottom = 14.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Metadata Column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 4K Technical HUD Badge
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = GlassSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CyanGlassBorder)
                    ) {
                        val effectiveQuality = if (selectedQuality == VideoQualityOption.AUTO_4K) video.qualityLabel else selectedQuality.label
                        Text(
                            text = "$effectiveQuality · ${video.fps}FPS · ${video.codec}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (!video.colorGrade.isNullOrBlank()) {
                        Surface(
                            color = GlassSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Text(
                                text = video.colorGrade,
                                style = MaterialTheme.typography.labelSmall,
                                color = ImperialGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Creator Handle + Verified
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = video.creatorHandle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FrostWhite
                    )
                    if (video.creatorVerified) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified Creator",
                            tint = ElectricCyan,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // Caption & Hashtags
                Text(
                    text = video.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = FrostWhite.copy(alpha = 0.94f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                // Subtitles + AI Multilingual Translation Pill
                val activeSubtitle = translatedSubtitle ?: video.subtitleText
                if (subtitlesEnabled && !activeSubtitle.isNullOrBlank()) {
                    Surface(
                        onClick = { showLanguageBar = !showLanguageBar },
                        color = MidnightAbyss.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "AI Translate Subtitles",
                                tint = ElectricCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTranslating) "Translating with Gemini AI..." else activeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = FrostWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showLanguageBar) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("中文", "English", "日本語", "Español", "Français")) { lang ->
                            Surface(
                                onClick = {
                                    showLanguageBar = false
                                    onTranslateSubtitle(lang)
                                },
                                color = DeepJadeSlate,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, CyanGlassBorder)
                            ) {
                                Text(
                                    text = lang,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Audio Row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Audio Track",
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = video.audioTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right Vertical Action Rail
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Creator Avatar + Follow Toggle
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(ElectricCyan, NeonMagenta))
                            )
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(DeepJadeSlate),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = video.creatorName.take(2).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = FrostWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        onClick = onToggleFollow,
                        color = if (isFollowing) ElectricCyan else NeonMagenta,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(22.dp)
                            .border(1.5.dp, MidnightAbyss, CircleShape)
                            .testTag("follow_button_${video.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFollowing) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = if (isFollowing) "Following" else "Follow Creator",
                                tint = if (isFollowing) MidnightAbyss else FrostWhite,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                FeedActionButton(
                    icon = if (interaction.liked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    countText = formatCompactCount(video.likesCount),
                    tint = if (interaction.liked) NeonMagenta else FrostWhite,
                    contentDescription = "Like video",
                    testTag = "like_button_${video.id}",
                    onClick = onToggleLike
                )

                FeedActionButton(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    countText = formatCompactCount(video.commentsCount),
                    tint = FrostWhite,
                    contentDescription = "Comments",
                    testTag = "comments_button_${video.id}",
                    onClick = onOpenComments
                )

                FeedActionButton(
                    icon = if (interaction.bookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    countText = formatCompactCount(video.bookmarksCount),
                    tint = if (interaction.bookmarked) ImperialGold else FrostWhite,
                    contentDescription = "Save video",
                    testTag = "bookmark_button_${video.id}",
                    onClick = onToggleBookmark
                )

                FeedActionButton(
                    icon = Icons.Rounded.Share,
                    countText = formatCompactCount(video.sharesCount),
                    tint = FrostWhite,
                    contentDescription = "Share video",
                    testTag = "share_button_${video.id}",
                    onClick = onShare
                )

                // Quality / Speed / PiP Trigger
                Surface(
                    onClick = onOpenPlaybackSheet,
                    color = GlassSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CyanGlassBorder),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("playback_controls_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "4K Playback Settings",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Spinning Vinyl Disc
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .rotate(if (isActive && !isPausedByUser) discAngle else 0f)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(MidnightAbyss, DeepJadeSlate, ElectricCyan.copy(alpha = 0.4f), MidnightAbyss)
                            )
                        )
                        .border(2.dp, GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(NeonMagenta)
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedActionButton(
    icon: ImageVector,
    countText: String,
    tint: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = countText,
            style = MaterialTheme.typography.labelMedium,
            color = FrostWhite
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
    video: VideoPost,
    commentsState: UiState<List<VideoComment>>,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit
) {
    var draftComment by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianGlass,
        contentColor = FrostWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "Comments · ${formatCompactCount(video.commentsCount)}",
                style = MaterialTheme.typography.titleMedium,
                color = FrostWhite
            )
            Spacer(modifier = Modifier.height(12.dp))

            when (commentsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
                is UiState.Error -> {
                    Text(
                        text = commentsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeonMagenta
                    )
                }
                is UiState.Success -> {
                    if (commentsState.data.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Be the first to comment on this 4K reel.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MistSilver
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(commentsState.data, key = { it.id }) { comment ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(DeepJadeSlate),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = comment.authorName.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ElectricCyan
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${comment.authorHandle} · ${comment.authorName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MistSilver
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = comment.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = FrostWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftComment,
                    onValueChange = { draftComment = it },
                    placeholder = { Text("Add a futuristic comment...", color = MistSilver) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = FrostWhite,
                        unfocusedTextColor = FrostWhite
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_field")
                )
                IconButton(
                    onClick = {
                        if (draftComment.isNotBlank()) {
                            onSendComment(draftComment)
                            draftComment = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ElectricCyan)
                        .testTag("comment_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Post Comment",
                        tint = MidnightAbyss
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaybackControlsBottomSheet(
    selectedQuality: VideoQualityOption,
    playbackSpeed: Float,
    isMuted: Boolean,
    loopEnabled: Boolean,
    subtitlesEnabled: Boolean,
    onSelectQuality: (VideoQualityOption) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onToggleLoop: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onEnterPip: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianGlass,
        contentColor = FrostWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "4K ULTRA HD PLAYBACK ENGINE",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricCyan
            )

            // Adaptive Resolution Selector
            Text("Adaptive Stream Resolution", style = MaterialTheme.typography.labelLarge, color = MistSilver)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VideoQualityOption.entries) { option ->
                    val selected = option == selectedQuality
                    Surface(
                        onClick = { onSelectQuality(option) },
                        color = if (selected) ElectricCyan.copy(alpha = 0.2f) else DeepJadeSlate,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (selected) ElectricCyan else GlassBorder)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) ElectricCyan else FrostWhite
                            )
                            Text(
                                text = option.bitrateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MistSilver
                            )
                        }
                    }
                }
            }

            // Playback Speed
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = NeonMagenta, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Playback Speed", style = MaterialTheme.typography.labelLarge, color = MistSilver)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { speed ->
                    val selected = playbackSpeed == speed
                    Surface(
                        onClick = { onSelectSpeed(speed) },
                        color = if (selected) NeonMagenta.copy(alpha = 0.25f) else DeepJadeSlate,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) NeonMagenta else GlassBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${speed}x",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) FrostWhite else MistSilver
                            )
                        }
                    }
                }
            }

            // Toggle Rows
            ControlToggleRow(
                icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                label = "Mute Audio",
                checked = isMuted,
                onCheckedChange = { onToggleMute() }
            )
            ControlToggleRow(
                icon = Icons.Rounded.Repeat,
                label = "Seamless Video Looping",
                checked = loopEnabled,
                onCheckedChange = { onToggleLoop() }
            )
            ControlToggleRow(
                icon = Icons.Rounded.ClosedCaption,
                label = "AI Subtitles & Translation",
                checked = subtitlesEnabled,
                onCheckedChange = { onToggleSubtitles() }
            )

            Surface(
                onClick = onEnterPip,
                color = DeepJadeSlate,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CyanGlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pip_mode_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Launch Picture-in-Picture (PiP)", style = MaterialTheme.typography.labelLarge, color = FrostWhite)
                }
            }
        }
    }
}

@Composable
private fun ControlToggleRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = ElectricCyan, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = FrostWhite)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onCheckedChange() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = MidnightAbyss,
                checkedTrackColor = ElectricCyan
            )
        )
    }
}
