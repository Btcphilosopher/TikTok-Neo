package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.firebase.signOutUser
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VideoPost
import com.example.data.model.formatCompactCount
import com.example.ui.theme.CyanGlassBorder
import com.example.ui.theme.DeepJadeSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistSilver
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianGlass
import com.example.ui.viewmodel.TikTokNeoViewModel

private enum class ProfileTab(val label: String) {
    PUBLISHED("Published"),
    SAVED("Saved"),
    DASHBOARD("Creator Economy")
}

@Composable
fun ProfileScreen(
    viewModel: TikTokNeoViewModel,
    onWatchVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val feedState by viewModel.feedState.collectAsStateWithLifecycle()
    val myVideosState by viewModel.myVideosState.collectAsStateWithLifecycle()
    val interactions by viewModel.interactionsState.collectAsStateWithLifecycle()
    val coachingState by viewModel.creatorCoachingState.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(ProfileTab.DASHBOARD) }
    var showEditDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    val myVideos = (myVideosState as? UiState.Success)?.data.orEmpty()
    val publicVideos = (feedState as? UiState.Success)?.data.orEmpty()
    val savedVideos = remember(publicVideos, interactions) {
        publicVideos.filter { interactions[it.id]?.bookmarked == true }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightAbyss)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .widthIn(max = 880.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Header + Identity Card
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CREATOR PROFILE", style = MaterialTheme.typography.headlineSmall, color = FrostWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianGlass)
                            .testTag("profile_edit_button")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Profile", tint = ElectricCyan)
                    }
                    IconButton(
                        onClick = { signOutUser(credentialManager, scope) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianGlass)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign Out", tint = NeonMagenta)
                    }
                }
            }
        }

        if (profile == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth().height(140.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }
        } else {
            item {
                Surface(
                    color = ObsidianGlass,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, CyanGlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!profile.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = profile.avatarUrl,
                                contentDescription = profile.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(ElectricCyan, NeonMagenta))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = profile.displayName.take(2).uppercase(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MidnightAbyss,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = FrostWhite)
                            if (profile.verified) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Rounded.Verified, contentDescription = "Verified Creator", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(profile.handle, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(profile.bio, style = MaterialTheme.typography.bodySmall, color = MistSilver)

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatColumn("Followers", formatCompactCount(profile.followersCount))
                            StatColumn("Following", formatCompactCount(profile.followingCount))
                            StatColumn("Likes", formatCompactCount(profile.totalLikes))
                            StatColumn("NeoCoins", formatCompactCount(profile.neoCoins))
                        }
                    }
                }
            }

            // Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Surface(
                            onClick = { activeTab = tab },
                            color = if (selected) ElectricCyan else ObsidianGlass,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) ElectricCyan else GlassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_tab_${tab.name.lowercase()}")
                        ) {
                            Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MidnightAbyss else MistSilver,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                ProfileTab.DASHBOARD -> {
                    item {
                        CreatorEconomyDashboard(
                            profile = profile,
                            myVideos = myVideos,
                            coachingState = coachingState,
                            onRequestCoaching = viewModel::generateCreatorCoaching
                        )
                    }
                }

                ProfileTab.PUBLISHED -> {
                    if (myVideos.isEmpty()) {
                        item {
                            Text("No published reels yet. Open Create Studio to publish your first 4K reel!", color = MistSilver)
                        }
                    } else {
                        items(myVideos, key = { it.id }) { video ->
                            ProfileVideoRow(video = video, onClick = { onWatchVideo(video.id) })
                        }
                    }
                }

                ProfileTab.SAVED -> {
                    if (savedVideos.isEmpty()) {
                        item {
                            Text("Bookmark any 4K reel on the Home feed to save it here.", color = MistSilver)
                        }
                    } else {
                        items(savedVideos, key = { it.id }) { video ->
                            ProfileVideoRow(video = video, onClick = { onWatchVideo(video.id) })
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog && profile != null) {
        EditCreatorProfileDialog(
            profile = profile,
            onDismiss = { showEditDialog = false },
            onSave = { name, bio, quality, subEnabled, brand ->
                viewModel.updateProfile(name, bio, quality, subEnabled, brand)
                showEditDialog = false
            }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = FrostWhite, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MistSilver)
    }
}

@Composable
private fun CreatorEconomyDashboard(
    profile: UserProfile,
    myVideos: List<VideoPost>,
    coachingState: UiState<String?>,
    onRequestCoaching: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Revenue & Monetization Overview
        Surface(
            color = ObsidianGlass,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = ImperialGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CREATOR ECONOMY", style = MaterialTheme.typography.titleSmall, color = ImperialGold)
                    }
                    Surface(color = EmeraldLive.copy(alpha = 0.16f), shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = if (profile.subscriptionEnabled) "NEO+ $${profile.subscriptionPriceUsd}/mo" else "Free Tier",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldLive,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Est. Monthly Revenue", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                        Text(
                            text = "$${String.format("%.2f", profile.estimatedRevenueUsd)}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FrostWhite
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Sponsored Partner", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                        Text(
                            text = profile.sponsoredBrand ?: "Open for Brand Deals",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricCyan
                        )
                    }
                }

                // 7-Day Performance Sparkline Chart via Compose Canvas
                Text("7-DAY 4K VIEWS & ENGAGEMENT CURVE", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                val chartPoints = remember(myVideos) {
                    val base = myVideos.sumOf { it.viewsCount }.coerceAtLeast(1000L).toFloat()
                    listOf(0.42f, 0.56f, 0.51f, 0.72f, 0.68f, 0.89f, 1.0f).map { it * base }
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DeepJadeSlate)
                        .padding(12.dp)
                ) {
                    val maxVal = chartPoints.maxOrNull() ?: 1f
                    val minVal = chartPoints.minOrNull() ?: 0f
                    val range = (maxVal - minVal).coerceAtLeast(1f)
                    val stepX = size.width / (chartPoints.size - 1).coerceAtLeast(1)

                    val path = Path()
                    chartPoints.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = size.height - ((v - minVal) / range) * size.height
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(
                            color = if (idx == chartPoints.lastIndex) NeonMagenta else ElectricCyan,
                            radius = 5.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(listOf(ElectricCyan, NeonMagenta)),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EconomyMetricTile("Subscriptions", "$642.00", ElectricCyan, Modifier.weight(1f))
                    EconomyMetricTile("Virtual Gifts", "$518.75", NeonMagenta, Modifier.weight(1f))
                    EconomyMetricTile("4K Fund", "$760.00", ImperialGold, Modifier.weight(1f))
                }
            }
        }

        // Gemini AI Creator Strategist Card
        Surface(
            color = ObsidianGlass,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CyanGlassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = ElectricCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI CREATOR STRATEGIST", style = MaterialTheme.typography.titleSmall, color = FrostWhite)
                }

                when (coachingState) {
                    is UiState.Loading -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analyzing 4K watch-time & gift conversion...", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                        }
                    }
                    is UiState.Error -> {
                        Text(coachingState.message, style = MaterialTheme.typography.bodySmall, color = NeonMagenta)
                    }
                    is UiState.Success -> {
                        if (coachingState.data != null) {
                            Text(coachingState.data, style = MaterialTheme.typography.bodySmall, color = FrostWhite)
                        } else {
                            Text(
                                "Get tailored Gemini AI insights on your 4K retention, gift triggers, and optimal posting windows.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MistSilver
                            )
                        }
                    }
                }

                Button(
                    onClick = onRequestCoaching,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepJadeSlate, contentColor = ElectricCyan),
                    border = BorderStroke(1.dp, CyanGlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_creator_coaching_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ImperialGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Generate AI Analytics Insights")
                }
            }
        }
    }
}

@Composable
private fun EconomyMetricTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        color = DeepJadeSlate,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MistSilver)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProfileVideoRow(video: VideoPost, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = ObsidianGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(video.title, style = MaterialTheme.typography.titleSmall, color = FrostWhite)
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${video.qualityLabel} · ${video.category} · ${formatCompactCount(video.viewsCount)} views",
                    style = MaterialTheme.typography.bodySmall,
                    color = ElectricCyan
                )
            }
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Watch", tint = FrostWhite)
        }
    }
}

@Composable
private fun EditCreatorProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean, String?) -> Unit
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var bio by remember { mutableStateOf(profile.bio) }
    var preferredQuality by remember { mutableStateOf(profile.preferredQuality) }
    var subEnabled by remember { mutableStateOf(profile.subscriptionEnabled) }
    var brand by remember { mutableStateOf(profile.sponsoredBrand.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianGlass,
        titleContentColor = FrostWhite,
        textContentColor = MistSilver,
        title = { Text("Creator Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GlassBorder, focusedTextColor = FrostWhite, unfocusedTextColor = FrostWhite)
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Bio") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GlassBorder, focusedTextColor = FrostWhite, unfocusedTextColor = FrostWhite)
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Sponsored Brand Partner") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = GlassBorder, focusedTextColor = FrostWhite, unfocusedTextColor = FrostWhite)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Neo+ Subscriptions", color = FrostWhite)
                    Switch(
                        checked = subEnabled,
                        onCheckedChange = { subEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = MidnightAbyss, checkedTrackColor = ElectricCyan)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, bio, preferredQuality, subEnabled, brand.ifBlank { null }) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightAbyss)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MistSilver)
            }
        }
    )
}
