package com.example

import android.app.PictureInPictureParams
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.NeoAiService
import com.example.data.firebase.NeoRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.model.MainNavTab
import com.example.data.model.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.LiveStreamScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.CyanGlassBorder
import com.example.ui.theme.DeepJadeSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MidnightAbyss
import com.example.ui.theme.MistSilver
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.TikTokNeoTheme
import com.example.ui.viewmodel.TikTokNeoViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    private var isInPipState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            TikTokNeoTheme {
                AppNavigation(
                    isInPip = isInPipState,
                    onEnterPip = { enterNeoPipMode() }
                )
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipState = isInPictureInPictureMode
    }

    private fun enterNeoPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(9, 16))
                .build()
            enterPictureInPictureMode(params)
        }
    }
}

@Composable
fun AppNavigation(
    isInPip: Boolean,
    onEnterPip: () -> Unit,
    auth: FirebaseAuth = Firebase.auth
) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            TikTokNeoShell(
                user = user,
                isInPip = isInPip,
                onEnterPip = onEnterPip
            )
        }
    }
}

@Composable
private fun TikTokNeoShell(
    user: FirebaseUser,
    isInPip: Boolean,
    onEnterPip: () -> Unit
) {
    val uid = user.uid
    val viewModel: TikTokNeoViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                TikTokNeoViewModel(
                    repository = NeoRepository(db),
                    aiService = NeoAiService(),
                    currentUserId = uid,
                    initialDisplayName = user.displayName,
                    initialEmail = user.email,
                    initialPhotoUrl = user.photoUrl?.toString()
                )
            }
        }
    )

    var selectedTab by remember { mutableStateOf(MainNavTab.HOME) }
    var liveOverlayStreamId by remember { mutableStateOf<String?>(null) }
    var showLiveOverlay by remember { mutableStateOf(false) }

    val inboxState by viewModel.inboxState.collectAsStateWithLifecycle()
    val unreadInboxCount = remember(inboxState) {
        (inboxState as? UiState.Success)?.data?.count { it.unread } ?: 0
    }

    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    BackHandler(enabled = showLiveOverlay || selectedTab != MainNavTab.HOME) {
        if (showLiveOverlay) {
            showLiveOverlay = false
        } else {
            selectedTab = MainNavTab.HOME
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAbyss)
    ) {
        val isExpanded = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpanded && !isInPip) {
                NeoNavigationRail(
                    selectedTab = selectedTab,
                    unreadInboxCount = unreadInboxCount,
                    onSelectTab = { selectedTab = it }
                )
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (selectedTab) {
                        MainNavTab.HOME -> HomeFeedScreen(
                            viewModel = viewModel,
                            onOpenLive = {
                                liveOverlayStreamId = null
                                showLiveOverlay = true
                            },
                            onOpenSearch = { selectedTab = MainNavTab.DISCOVER },
                            onEnterPip = onEnterPip
                        )

                        MainNavTab.DISCOVER -> DiscoverScreen(
                            viewModel = viewModel,
                            onWatchVideo = { videoId ->
                                viewModel.focusVideo(videoId)
                                selectedTab = MainNavTab.HOME
                            },
                            onOpenLiveRoom = { streamId ->
                                liveOverlayStreamId = streamId
                                showLiveOverlay = true
                            }
                        )

                        MainNavTab.CREATE -> StudioScreen(
                            viewModel = viewModel,
                            onPublishedToFeed = { selectedTab = MainNavTab.HOME }
                        )

                        MainNavTab.INBOX -> InboxScreen(viewModel = viewModel)

                        MainNavTab.PROFILE -> ProfileScreen(
                            viewModel = viewModel,
                            onWatchVideo = { videoId ->
                                viewModel.focusVideo(videoId)
                                selectedTab = MainNavTab.HOME
                            }
                        )
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 80.dp, start = 16.dp, end = 16.dp)
                    )
                }

                if (!isExpanded && !isInPip) {
                    NeoBottomNavBar(
                        selectedTab = selectedTab,
                        unreadInboxCount = unreadInboxCount,
                        onSelectTab = { selectedTab = it }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showLiveOverlay && !isInPip,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LiveStreamScreen(
                viewModel = viewModel,
                initialStreamId = liveOverlayStreamId,
                onClose = { showLiveOverlay = false }
            )
        }
    }
}

@Composable
private fun NeoBottomNavBar(
    selectedTab: MainNavTab,
    unreadInboxCount: Int,
    onSelectTab: (MainNavTab) -> Unit
) {
    Surface(
        color = ObsidianGlass.copy(alpha = 0.96f),
        border = BorderStroke(0.5.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomTabItem(
                tab = MainNavTab.HOME,
                selected = selectedTab == MainNavTab.HOME,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                badgeCount = 0,
                onClick = { onSelectTab(MainNavTab.HOME) }
            )
            BottomTabItem(
                tab = MainNavTab.DISCOVER,
                selected = selectedTab == MainNavTab.DISCOVER,
                selectedIcon = Icons.Rounded.Explore,
                unselectedIcon = Icons.Outlined.Explore,
                badgeCount = 0,
                onClick = { onSelectTab(MainNavTab.DISCOVER) }
            )

            // Futuristic Dual-Neon Create Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(ElectricCyan, FrostWhite, NeonMagenta)))
                    .clickable { onSelectTab(MainNavTab.CREATE) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .testTag("nav_tab_create"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Create Studio",
                    tint = MidnightAbyss,
                    modifier = Modifier.size(22.dp)
                )
            }

            BottomTabItem(
                tab = MainNavTab.INBOX,
                selected = selectedTab == MainNavTab.INBOX,
                selectedIcon = Icons.Rounded.Inbox,
                unselectedIcon = Icons.Outlined.Inbox,
                badgeCount = unreadInboxCount,
                onClick = { onSelectTab(MainNavTab.INBOX) }
            )
            BottomTabItem(
                tab = MainNavTab.PROFILE,
                selected = selectedTab == MainNavTab.PROFILE,
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.Person,
                badgeCount = 0,
                onClick = { onSelectTab(MainNavTab.PROFILE) }
            )
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: MainNavTab,
    selected: Boolean,
    selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    badgeCount: Int,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("nav_tab_${tab.name.lowercase()}")
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(containerColor = NeonMagenta, contentColor = FrostWhite) {
                        Text(badgeCount.toString(), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) ElectricCyan else MistSilver,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) FrostWhite else MistSilver,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun NeoNavigationRail(
    selectedTab: MainNavTab,
    unreadInboxCount: Int,
    onSelectTab: (MainNavTab) -> Unit
) {
    NavigationRail(
        containerColor = ObsidianGlass,
        contentColor = FrostWhite
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        MainNavTab.entries.forEach { tab ->
            val icon = when (tab) {
                MainNavTab.HOME -> if (selectedTab == tab) Icons.Rounded.Home else Icons.Outlined.Home
                MainNavTab.DISCOVER -> if (selectedTab == tab) Icons.Rounded.Explore else Icons.Outlined.Explore
                MainNavTab.CREATE -> Icons.Rounded.Add
                MainNavTab.INBOX -> if (selectedTab == tab) Icons.Rounded.Inbox else Icons.Outlined.Inbox
                MainNavTab.PROFILE -> if (selectedTab == tab) Icons.Rounded.Person else Icons.Outlined.Person
            }
            NavigationRailItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == MainNavTab.INBOX && unreadInboxCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = NeonMagenta, contentColor = FrostWhite) {
                                    Text(unreadInboxCount.toString())
                                }
                            }
                        ) {
                            Icon(icon, contentDescription = tab.label)
                        }
                    } else {
                        Icon(icon, contentDescription = tab.label)
                    }
                },
                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = ElectricCyan,
                    selectedTextColor = FrostWhite,
                    indicatorColor = DeepJadeSlate,
                    unselectedIconColor = MistSilver,
                    unselectedTextColor = MistSilver
                )
            )
        }
    }
}
