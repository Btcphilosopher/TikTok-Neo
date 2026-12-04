package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.DISCOVER_CATEGORIES
import com.example.data.model.UiState
import com.example.data.model.VideoPost
import com.example.data.model.formatCompactCount
import com.example.ui.theme.CyanGlassBorder
import com.example.ui.theme.DeepJadeSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistSilver
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianGlass
import com.example.ui.viewmodel.TikTokNeoViewModel

@Composable
fun DiscoverScreen(
    viewModel: TikTokNeoViewModel,
    onWatchVideo: (String) -> Unit,
    onOpenLiveRoom: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val liveStreamsState by viewModel.liveStreamsState.collectAsStateWithLifecycle()
    val follows by viewModel.followsState.collectAsStateWithLifecycle()
    val aiSearchState by viewModel.aiSearchState.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val allVideos = (feedState as? UiState.Success)?.data.orEmpty()
    val aiResult = (aiSearchState as? UiState.Success)?.data

    val displayedVideos = remember(allVideos, selectedCategory, aiResult) {
        val byAi = if (aiResult != null && aiResult.matchedVideoIds.isNotEmpty()) {
            val order = aiResult.matchedVideoIds.withIndex().associate { it.value to it.index }
            allVideos.filter { order.containsKey(it.id) }.sortedBy { order[it.id] ?: Int.MAX_VALUE }
        } else {
            allVideos
        }
        if (selectedCategory == "All") byAi
        else byAi.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    val popularCreators = remember(allVideos) {
        allVideos.distinctBy { it.creatorHandle }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightAbyss)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .widthIn(max = 900.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "DISCOVER NEO 2035",
            style = MaterialTheme.typography.headlineSmall,
            color = FrostWhite
        )
        Text(
            text = "Natural-language AI discovery across Shanghai, Shenzhen & 4K cinema",
            style = MaterialTheme.typography.bodySmall,
            color = MistSilver
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Natural-Language Gemini AI Search Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        "Ask AI: e.g. 'flying EVs over Shanghai at dusk'",
                        color = MistSilver,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Search", tint = ElectricCyan)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            query = ""
                            viewModel.runAiSearch("")
                        }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search", tint = MistSilver)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianGlass,
                    unfocusedContainerColor = ObsidianGlass,
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = FrostWhite,
                    unfocusedTextColor = FrostWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_search_input")
            )
            Button(
                onClick = { viewModel.runAiSearch(query) },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = MidnightAbyss
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                modifier = Modifier.testTag("ai_search_submit")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Run AI Search")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // AI Search Result / Error Banner
        when (val s = aiSearchState) {
            is UiState.Loading -> {
                Surface(
                    color = DeepJadeSlate,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CyanGlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = ElectricCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Gemini AI is indexing visual scenes & telemetry...",
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            is UiState.Error -> {
                Surface(
                    color = NeonMagenta.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = FrostWhite,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            is UiState.Success -> {
                if (s.data != null) {
                    Surface(
                        color = DeepJadeSlate,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanGlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ImperialGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = s.data.curatorSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = FrostWhite
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // Category Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(DISCOVER_CATEGORIES) { category ->
                val selected = category == selectedCategory
                Surface(
                    onClick = { selectedCategory = category },
                    color = if (selected) ElectricCyan else ObsidianGlass,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else GlassBorder),
                    modifier = Modifier.testTag("category_chip_${category.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MidnightAbyss else MistSilver,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Live Broadcasts Row
            val streams = (liveStreamsState as? UiState.Success)?.data.orEmpty()
            if (streams.isNotEmpty()) {
                item {
                    Text("LIVE IN CHINA · 2035", style = MaterialTheme.typography.labelLarge, color = NeonMagenta)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(streams, key = { it.id }) { stream ->
                            Surface(
                                onClick = { onOpenLiveRoom(stream.id) },
                                color = ObsidianGlass,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.55f)),
                                modifier = Modifier.width(240.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = NeonMagenta,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = FrostWhite, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("LIVE", style = MaterialTheme.typography.labelSmall, color = FrostWhite)
                                            }
                                        }
                                        Text(
                                            text = "${formatCompactCount(stream.viewerCount)} watching",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = stream.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = FrostWhite,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${stream.hostHandle} · ${stream.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistSilver
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Popular Creators Row
            if (popularCreators.isNotEmpty()) {
                item {
                    Text("POPULAR CREATORS", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(popularCreators, key = { it.creatorHandle }) { creator ->
                            val isFollowing = follows.contains(creator.creatorHandle)
                            Surface(
                                color = ObsidianGlass,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.width(168.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Brush.linearGradient(listOf(ElectricCyan, NeonMagenta))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = creator.creatorName.take(2).uppercase(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MidnightAbyss,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = creator.creatorHandle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = FrostWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (creator.creatorVerified) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Text(
                                        text = creator.category,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MistSilver,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        onClick = { viewModel.toggleFollow(creator.creatorHandle, creator.creatorName) },
                                        color = if (isFollowing) DeepJadeSlate else ElectricCyan,
                                        shape = RoundedCornerShape(10.dp),
                                        border = if (isFollowing) BorderStroke(1.dp, CyanGlassBorder) else null,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isFollowing) "Following" else "Follow",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isFollowing) ElectricCyan else MidnightAbyss,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Trending 4K Videos Grid
            item {
                Text(
                    text = if (selectedCategory == "All") "TRENDING 4K REELS" else "${selectedCategory.uppercase()} REELS",
                    style = MaterialTheme.typography.labelLarge,
                    color = ImperialGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (displayedVideos.isEmpty()) {
                    Surface(
                        color = ObsidianGlass,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No videos match this filter yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistSilver,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        displayedVideos.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { video ->
                                    DiscoverVideoCard(
                                        video = video,
                                        onClick = { onWatchVideo(video.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverVideoCard(
    video: VideoPost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = ObsidianGlass,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier.testTag("discover_video_${video.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.75f)
            ) {
                if (video.id == "neo_shanghai_skyline_2035" || video.category == "Chinese Futurism") {
                    Image(
                        painter = painterResource(id = R.drawable.shanghai_futurist_hero),
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xFF0E1B3E),
                                        Color(0xFF23113A),
                                        MidnightAbyss
                                    )
                                )
                            )
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, MidnightAbyss.copy(alpha = 0.85f))
                            )
                        )
                )

                Surface(
                    color = MidnightAbyss.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyanGlassBorder),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = video.qualityLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = FrostWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatCompactCount(video.viewsCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostWhite
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = FrostWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = video.creatorHandle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MistSilver,
                    maxLines = 1
                )
            }
        }
    }
}
