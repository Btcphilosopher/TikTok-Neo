package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.NEO_VIRTUAL_GIFTS
import com.example.data.model.UiState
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

@Composable
fun LiveStreamScreen(
    viewModel: TikTokNeoViewModel,
    initialStreamId: String?,
    onClose: () -> Unit
) {
    val streamsState by viewModel.liveStreamsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.liveMessagesState.collectAsStateWithLifecycle()

    val streams = (streamsState as? UiState.Success)?.data.orEmpty()
    var selectedStreamId by remember(initialStreamId) { mutableStateOf(initialStreamId) }

    val activeStream = remember(streams, selectedStreamId) {
        streams.firstOrNull { it.id == selectedStreamId } ?: streams.firstOrNull()
    }

    LaunchedEffect(activeStream?.id) {
        viewModel.selectLiveStream(activeStream?.id)
    }

    var chatInput by remember { mutableStateOf("") }
    var showModeratorDialog by remember { mutableStateOf(false) }
    var showGoLiveDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightAbyss)
    ) {
        if (activeStream != null) {
            NeoVideoPlayer(
                videoUrl = activeStream.streamUrl,
                isActive = true,
                isPausedByUser = false,
                playbackSpeed = 1.0f,
                isMuted = false,
                loopEnabled = true,
                isFlagshipHero = true,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MidnightAbyss.copy(alpha = 0.65f),
                            Color.Transparent,
                            MidnightAbyss.copy(alpha = 0.92f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Live Header & Room Switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeStream != null) {
                        Surface(
                            color = GlassSurface,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(color = NeonMagenta, shape = RoundedCornerShape(6.dp)) {
                                    Text(
                                        "LIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FrostWhite,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(activeStream.hostHandle, style = MaterialTheme.typography.labelLarge, color = FrostWhite)
                                Spacer(modifier = Modifier.width(10.dp))
                                Icon(Icons.Rounded.Visibility, contentDescription = "Viewers", tint = ElectricCyan, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(formatCompactCount(activeStream.viewerCount), style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                            }
                        }
                    } else {
                        Text("LIVE STREAMS", style = MaterialTheme.typography.titleMedium, color = FrostWhite)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { showGoLiveDialog = true },
                            color = NeonMagenta,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("go_live_button")
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LiveTv, contentDescription = "Go Live", tint = FrostWhite, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Go Live", style = MaterialTheme.typography.labelMedium, color = FrostWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (activeStream != null) {
                            Surface(
                                onClick = { showModeratorDialog = true },
                                color = GlassSurface,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, CyanGlassBorder),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Shield, contentDescription = "Moderator Tools", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Surface(
                            onClick = onClose,
                            color = GlassSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("close_live_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, contentDescription = "Exit Live", tint = FrostWhite, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                // Stream Discovery Pills
                if (streams.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(streams, key = { it.id }) { room ->
                            val isSel = room.id == activeStream?.id
                            Surface(
                                onClick = { selectedStreamId = room.id },
                                color = if (isSel) ElectricCyan.copy(alpha = 0.25f) else GlassSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (isSel) ElectricCyan else GlassBorder)
                            ) {
                                Text(
                                    text = "${room.hostHandle} · ${room.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSel) ElectricCyan else FrostWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Pinned Notice & Gift Coins Counter
                if (activeStream != null) {
                    Surface(
                        color = GlassSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeStream.pinnedNotice ?: activeStream.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = FrostWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "💎 ${formatCompactCount(activeStream.giftsTotalCoins)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ImperialGold
                            )
                        }
                    }
                }
            }

            // Bottom Live Chat + Virtual Gifts Tray
            if (activeStream != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            val isGift = msg.giftCoins > 0L
                            Surface(
                                color = if (isGift) NeonMagenta.copy(alpha = 0.28f) else MidnightAbyss.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isGift) ImperialGold.copy(alpha = 0.6f) else GlassBorder)
                            ) {
                                Text(
                                    text = "${msg.senderHandle}: ${msg.message}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isGift) ImperialGold else FrostWhite,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Virtual Gifts Tray
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(NEO_VIRTUAL_GIFTS, key = { it.id }) { gift ->
                            Surface(
                                onClick = { viewModel.sendLiveGift(activeStream.id, gift) },
                                color = ObsidianGlass.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("live_gift_${gift.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(gift.badge, style = MaterialTheme.typography.bodyLarge)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(gift.name, style = MaterialTheme.typography.labelSmall, color = FrostWhite)
                                        Text("${gift.coins} NeoCoins", style = MaterialTheme.typography.labelSmall, color = ImperialGold)
                                    }
                                }
                            }
                        }
                    }

                    // Live Chat Input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = {
                                Text(
                                    if (activeStream.slowMode) "Slow mode active..." else "Send live comment...",
                                    color = MistSilver
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(50),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = GlassSurface,
                                unfocusedContainerColor = GlassSurface,
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = FrostWhite,
                                unfocusedTextColor = FrostWhite
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    viewModel.sendLiveChat(activeStream.id, chatInput)
                                    chatInput = ""
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ElectricCyan)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send Live Chat", tint = MidnightAbyss)
                        }
                    }
                }
            }
        }
    }

    if (showModeratorDialog && activeStream != null) {
        AlertDialog(
            onDismissRequest = { showModeratorDialog = false },
            containerColor = ObsidianGlass,
            titleContentColor = FrostWhite,
            textContentColor = MistSilver,
            title = { Text("Moderator & Stream Controls") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Chat Slow Mode", color = FrostWhite)
                        Switch(
                            checked = activeStream.slowMode,
                            onCheckedChange = { viewModel.toggleLiveSlowMode(activeStream) },
                            colors = SwitchDefaults.colors(checkedThumbColor = MidnightAbyss, checkedTrackColor = ElectricCyan)
                        )
                    }
                    Text("Stream Codec: H.265 · 2160P 60FPS · WebSocket Low-Latency", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
            },
            confirmButton = {
                TextButton(onClick = { showModeratorDialog = false }) {
                    Text("Done", color = ElectricCyan)
                }
            }
        )
    }

    if (showGoLiveDialog) {
        var newTitle by remember { mutableStateOf("Shanghai Rooftop 4K Live 2035") }
        AlertDialog(
            onDismissRequest = { showGoLiveDialog = false },
            containerColor = ObsidianGlass,
            titleContentColor = FrostWhite,
            textContentColor = MistSilver,
            title = { Text("Start 4K Live Broadcast") },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Broadcast Title") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = FrostWhite,
                        unfocusedTextColor = FrostWhite
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.startNewLiveStream(newTitle, "Chinese Futurism")
                        showGoLiveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta, contentColor = FrostWhite)
                ) {
                    Text("Go Live Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoLiveDialog = false }) {
                    Text("Cancel", color = MistSilver)
                }
            }
        )
    }
}
