package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.InboxItem
import com.example.data.model.UiState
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
fun InboxScreen(
    viewModel: TikTokNeoViewModel,
    modifier: Modifier = Modifier
) {
    val inboxState by viewModel.inboxState.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("ALL") }
    var showComposeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightAbyss)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .widthIn(max = 820.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("NEO INBOX", style = MaterialTheme.typography.headlineSmall, color = FrostWhite)
                Text("Direct messages, creator mentions & live alerts", style = MaterialTheme.typography.bodySmall, color = MistSilver)
            }
            Button(
                onClick = { showComposeDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightAbyss),
                modifier = Modifier.testTag("inbox_new_dm_button")
            ) {
                Icon(Icons.Rounded.Create, contentDescription = "New DM", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Message", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val tabs = listOf(
            "ALL" to "All Activity",
            "DM" to "Direct Messages",
            "MENTION" to "Mentions",
            "NOTIFICATION" to "Notifications",
            "LIVE" to "Live Alerts"
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tabs) { (key, label) ->
                val selected = filter == key
                Surface(
                    onClick = { filter = key },
                    color = if (selected) ElectricCyan else ObsidianGlass,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else GlassBorder)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MidnightAbyss else MistSilver,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (val state = inboxState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }
            is UiState.Error -> {
                Text(state.message, color = NeonMagenta, style = MaterialTheme.typography.bodyMedium)
            }
            is UiState.Success -> {
                val items = remember(state.data, filter) {
                    if (filter == "ALL") state.data else state.data.filter { it.category == filter }
                }
                if (items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No messages in this channel yet.", style = MaterialTheme.typography.bodyMedium, color = MistSilver)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(items, key = { it.id }) { item ->
                            InboxRow(item = item, onClick = { viewModel.markInboxRead(item.id) })
                        }
                    }
                }
            }
        }
    }

    if (showComposeDialog) {
        var handle by remember { mutableStateOf("@shanghai_neo") }
        var msg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showComposeDialog = false },
            containerColor = ObsidianGlass,
            titleContentColor = FrostWhite,
            textContentColor = MistSilver,
            title = { Text("Direct Message Creator") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it },
                        label = { Text("Creator Handle") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = FrostWhite,
                            unfocusedTextColor = FrostWhite
                        )
                    )
                    OutlinedTextField(
                        value = msg,
                        onValueChange = { msg = it },
                        label = { Text("Message") },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = FrostWhite,
                            unfocusedTextColor = FrostWhite
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.sendDirectMessage(handle, handle.trimStart('@'), msg)
                        showComposeDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightAbyss)
                ) {
                    Text("Send", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showComposeDialog = false }) {
                    Text("Cancel", color = MistSilver)
                }
            }
        )
    }
}

@Composable
private fun InboxRow(item: InboxItem, onClick: () -> Unit) {
    val (icon, tint) = when (item.category) {
        "DM" -> Icons.AutoMirrored.Rounded.Message to ElectricCyan
        "MENTION" -> Icons.Rounded.AlternateEmail to ImperialGold
        "LIVE" -> Icons.Rounded.LiveTv to NeonMagenta
        else -> Icons.Rounded.Notifications to ElectricCyan
    }

    Surface(
        onClick = onClick,
        color = if (item.unread) DeepJadeSlate else ObsidianGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (item.unread) CyanGlassBorder else GlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = item.category, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(item.senderName, style = MaterialTheme.typography.titleSmall, color = FrostWhite)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(item.senderHandle, style = MaterialTheme.typography.labelSmall, color = MistSilver)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(item.message, style = MaterialTheme.typography.bodySmall, color = FrostWhite.copy(alpha = 0.9f))
            }
            if (item.unread) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(NeonMagenta)
                )
            }
        }
    }
}
