package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DISCOVER_CATEGORIES
import com.example.data.model.StudioProject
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

private enum class StudioMode(val label: String) {
    TIMELINE("Timeline Studio"),
    CAMERA("4K Camera"),
    DRAFTS("Cloud Drafts")
}

@Composable
fun StudioScreen(
    viewModel: TikTokNeoViewModel,
    onPublishedToFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val studioProjects by viewModel.studioProjectsState.collectAsStateWithLifecycle()
    val studioAiState by viewModel.studioAiState.collectAsStateWithLifecycle()

    var activeMode by remember { mutableStateOf(StudioMode.TIMELINE) }
    var title by remember { mutableStateOf("Pudong Skyway 2035") }
    var notes by remember { mutableStateOf("Sunset flight past Shanghai Tower with autonomous EVs and neon rain reflections.") }
    var selectedCategory by remember { mutableStateOf("Chinese Futurism") }
    var videoUri by remember { mutableStateOf("https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4") }
    var trimRange by remember { mutableStateOf(0.05f..0.92f) }
    var speedPreset by remember { mutableStateOf("1.0x Normal") }
    var colorGrade by remember { mutableStateOf("Shanghai Dusk") }
    var transitionEffect by remember { mutableStateOf("Cyber Dissolve") }
    var audioTrack by remember { mutableStateOf("Neon Erhu Pulse · 124 BPM") }
    var subtitleText by remember { mutableStateOf("Ascending above the Huangpu River in 4K 60FPS.") }
    var hashtagsText by remember { mutableStateOf("#Shanghai2035 #Futurism #TikTokNeo #4K") }
    var aiSuggestions by remember { mutableStateOf("") }
    var portraitEnhance by remember { mutableStateOf(true) }
    var audioEnhance by remember { mutableStateOf(true) }
    var bgRemoval by remember { mutableStateOf(false) }
    var exportQuality by remember { mutableStateOf("2160P 4K") }

    // Apply Gemini AI Studio enhancements automatically when received
    LaunchedEffect(studioAiState) {
        val pkg = (studioAiState as? UiState.Success)?.data
        if (pkg != null) {
            subtitleText = pkg.subtitleText
            if (pkg.category in DISCOVER_CATEGORIES) {
                selectedCategory = pkg.category
            }
            if (pkg.hashtags.isNotEmpty()) {
                hashtagsText = pkg.hashtags.joinToString(" ")
            }
            colorGrade = pkg.recommendedColorGrade
            aiSuggestions = pkg.editingSuggestions
        }
    }

    // Zero-permission Android Photo Picker for importing video clips
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            videoUri = uri.toString()
            activeMode = StudioMode.TIMELINE
        }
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("NEO CREATION STUDIO", style = MaterialTheme.typography.headlineSmall, color = FrostWhite)
                Text("Multi-track 4K NLE · Gemini AI Production", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
            }
            OutlinedButton(
                onClick = {
                    videoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanGlassBorder),
                modifier = Modifier.testTag("studio_import_video")
            ) {
                Icon(Icons.Rounded.VideoLibrary, contentDescription = "Import Video", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import", color = ElectricCyan, style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Studio Mode Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioMode.entries.forEach { mode ->
                val selected = mode == activeMode
                Surface(
                    onClick = { activeMode = mode },
                    color = if (selected) ElectricCyan else ObsidianGlass,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else GlassBorder),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_mode_${mode.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MidnightAbyss else MistSilver,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (activeMode) {
            StudioMode.CAMERA -> {
                CameraCapturePane(
                    onCapturedReady = {
                        title = "Live Camera Capture 4K"
                        activeMode = StudioMode.TIMELINE
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            StudioMode.DRAFTS -> {
                if (studioProjects.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No cloud drafts yet. Save an edit from Timeline Studio!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MistSilver
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(studioProjects, key = { it.id }) { proj ->
                            Surface(
                                onClick = {
                                    title = proj.title
                                    videoUri = proj.videoUri
                                    trimRange = proj.trimStartPct.toFloat()..proj.trimEndPct.toFloat()
                                    speedPreset = proj.speedPreset
                                    colorGrade = proj.colorGrade
                                    transitionEffect = proj.transitionEffect
                                    audioTrack = proj.audioTrack
                                    subtitleText = proj.subtitleText.orEmpty()
                                    if (proj.hashtags.isNotEmpty()) hashtagsText = proj.hashtags.joinToString(" ")
                                    aiSuggestions = proj.aiSuggestions.orEmpty()
                                    portraitEnhance = proj.portraitEnhance
                                    audioEnhance = proj.audioEnhance
                                    bgRemoval = proj.bgRemoval
                                    activeMode = StudioMode.TIMELINE
                                },
                                color = ObsidianGlass,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(proj.title, style = MaterialTheme.typography.titleMedium, color = FrostWhite)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${proj.colorGrade} · ${proj.speedPreset} · ${proj.transitionEffect}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ElectricCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }

            StudioMode.TIMELINE -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    // Multi-Track Visual Preview & Timeline
                    item {
                        Surface(
                            color = ObsidianGlass,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, CyanGlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("MULTI-TRACK TIMELINE", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                    Text(
                                        text = "$exportQuality · $speedPreset",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ImperialGold
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))

                                TimelineTrackRow("VID", ElectricCyan, "$colorGrade · ${(trimRange.start * 18).toInt()}s–${(trimRange.endInclusive * 18).toInt()}s")
                                Spacer(modifier = Modifier.height(6.dp))
                                TimelineTrackRow("AUD", NeonMagenta, audioTrack)
                                Spacer(modifier = Modifier.height(6.dp))
                                TimelineTrackRow("SUB", ImperialGold, subtitleText.ifBlank { "AI Subtitles Track" })
                                Spacer(modifier = Modifier.height(6.dp))
                                TimelineTrackRow("FX", Color(0xFF00E5A3), "$transitionEffect${if (bgRemoval) " · AI Matte" else ""}")

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Precision Trim Range", style = MaterialTheme.typography.labelSmall, color = MistSilver)
                                RangeSlider(
                                    value = trimRange,
                                    onValueChange = { trimRange = it },
                                    colors = SliderDefaults.colors(
                                        thumbColor = ElectricCyan,
                                        activeTrackColor = ElectricCyan,
                                        inactiveTrackColor = DeepJadeSlate
                                    )
                                )
                            }
                        }
                    }

                    // Title & Notes + Gemini AI Producer
                    item {
                        Surface(
                            color = ObsidianGlass,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text("Reel Title") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricCyan,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedTextColor = FrostWhite,
                                        unfocusedTextColor = FrostWhite
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_title_input")
                                )
                                OutlinedTextField(
                                    value = notes,
                                    onValueChange = { notes = it },
                                    label = { Text("Scene Description / AI Prompt") },
                                    maxLines = 3,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricCyan,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedTextColor = FrostWhite,
                                        unfocusedTextColor = FrostWhite
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = { viewModel.generateStudioAiEnhancements(title, notes, speedPreset) },
                                    enabled = studioAiState !is UiState.Loading,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeepJadeSlate,
                                        contentColor = ElectricCyan
                                    ),
                                    border = BorderStroke(1.dp, CyanGlassBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_ai_enhance_button")
                                ) {
                                    if (studioAiState is UiState.Loading) {
                                        CircularProgressIndicator(color = ElectricCyan, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Gemini AI Directing...")
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ImperialGold)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("AI Generate Subtitles, Tags & Edit Plan")
                                    }
                                }

                                if (studioAiState is UiState.Error) {
                                    Text(
                                        text = (studioAiState as UiState.Error).message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NeonMagenta
                                    )
                                }

                                if (aiSuggestions.isNotBlank()) {
                                    Surface(
                                        color = DeepJadeSlate,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CyanGlassBorder)
                                    ) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(aiSuggestions, style = MaterialTheme.typography.bodySmall, color = FrostWhite)
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = subtitleText,
                                    onValueChange = { subtitleText = it },
                                    label = { Text("Subtitles & Captions") },
                                    leadingIcon = { Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = ImperialGold) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricCyan,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedTextColor = FrostWhite,
                                        unfocusedTextColor = FrostWhite
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = hashtagsText,
                                    onValueChange = { hashtagsText = it },
                                    label = { Text("Hashtags") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricCyan,
                                        unfocusedBorderColor = GlassBorder,
                                        focusedTextColor = FrostWhite,
                                        unfocusedTextColor = FrostWhite
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // Speed Ramp, Color Grading, Transitions & Audio Sync
                    item {
                        StudioOptionSelector(
                            title = "Speed Ramping",
                            options = listOf("0.5x Slow-Mo", "1.0x Normal", "1.5x Hyper", "Dynamic Ramp"),
                            selected = speedPreset,
                            onSelect = { speedPreset = it }
                        )
                    }
                    item {
                        StudioOptionSelector(
                            title = "Cinematic Color Grading",
                            options = listOf("Shanghai Dusk", "Shenzhen Cyber", "Jade Monochrome", "Imperial Gold"),
                            selected = colorGrade,
                            onSelect = { colorGrade = it }
                        )
                    }
                    item {
                        StudioOptionSelector(
                            title = "Video Transitions",
                            options = listOf("Cyber Dissolve", "Cyan Wipe", "Neo Glitch", "Silk Fade"),
                            selected = transitionEffect,
                            onSelect = { transitionEffect = it }
                        )
                    }
                    item {
                        StudioOptionSelector(
                            title = "Synchronized Music",
                            options = listOf(
                                "Neon Erhu Pulse · 124 BPM",
                                "Quantum Jade Synth · 128 BPM",
                                "Maglev Doppler Drive · 132 BPM",
                                "Guzheng Midnight Bass"
                            ),
                            selected = audioTrack,
                            onSelect = { audioTrack = it }
                        )
                    }

                    // AI Enhancement Switches & Export Quality
                    item {
                        Surface(
                            color = ObsidianGlass,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("AI VIDEO & AUDIO FX", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                StudioSwitchRow("Portrait Enhancement", portraitEnhance) { portraitEnhance = it }
                                StudioSwitchRow("Spatial Audio Enhancement", audioEnhance) { audioEnhance = it }
                                StudioSwitchRow("Neural Background Removal", bgRemoval) { bgRemoval = it }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Export Resolution", style = MaterialTheme.typography.labelMedium, color = MistSilver)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("2160P 4K", "1080P FHD", "720P HD").forEach { q ->
                                        val isSel = exportQuality == q
                                        Surface(
                                            onClick = { exportQuality = q },
                                            color = if (isSel) ElectricCyan.copy(alpha = 0.2f) else DeepJadeSlate,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, if (isSel) ElectricCyan else GlassBorder),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                                Text(q, style = MaterialTheme.typography.labelMedium, color = if (isSel) ElectricCyan else MistSilver)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Save Draft & Publish Actions
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.saveStudioDraft(
                                        StudioProject(
                                            userId = viewModel.currentUserId,
                                            title = title,
                                            videoUri = videoUri,
                                            trimStartPct = trimRange.start.toDouble(),
                                            trimEndPct = trimRange.endInclusive.toDouble(),
                                            speedPreset = speedPreset,
                                            colorGrade = colorGrade,
                                            transitionEffect = transitionEffect,
                                            audioTrack = audioTrack,
                                            subtitleText = subtitleText,
                                            hashtags = hashtagsText.split(" ").filter { it.isNotBlank() },
                                            aiSuggestions = aiSuggestions.ifBlank { null },
                                            portraitEnhance = portraitEnhance,
                                            audioEnhance = audioEnhance,
                                            bgRemoval = bgRemoval
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("studio_save_draft_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, tint = FrostWhite, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Draft", color = FrostWhite)
                            }

                            Button(
                                onClick = {
                                    val tags = hashtagsText.split(" ").map { it.trim() }.filter { it.isNotBlank() }.take(10)
                                    viewModel.publishFromStudio(
                                        title = title,
                                        caption = "$notes $hashtagsText",
                                        category = selectedCategory,
                                        hashtags = tags,
                                        audioTrack = audioTrack,
                                        subtitleText = subtitleText,
                                        videoUrl = videoUri,
                                        colorGrade = colorGrade,
                                        speedRamp = speedPreset,
                                        transitionEffect = transitionEffect,
                                        qualityLabel = exportQuality,
                                        onPublished = onPublishedToFeed
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonMagenta,
                                    contentColor = FrostWhite
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(52.dp)
                                    .testTag("studio_publish_button")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Publish 4K Reel", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineTrackRow(tag: String, color: Color, summary: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DeepJadeSlate)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = color.copy(alpha = 0.2f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = FrostWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun StudioOptionSelector(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MistSilver)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { opt ->
                val isSel = opt == selected
                Surface(
                    onClick = { onSelect(opt) },
                    color = if (isSel) ElectricCyan.copy(alpha = 0.18f) else ObsidianGlass,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isSel) ElectricCyan else GlassBorder)
                ) {
                    Text(
                        text = opt,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSel) ElectricCyan else FrostWhite,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = FrostWhite)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = MidnightAbyss, checkedTrackColor = ElectricCyan)
        )
    }
}

@Composable
private fun CameraCapturePane(
    onCapturedReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isRecording by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianGlass)
    ) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview
                            )
                        } catch (_: Exception) {
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera", tint = ElectricCyan, modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text("4K Camera Studio Ready", style = MaterialTheme.typography.titleMedium, color = FrostWhite)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Grant camera access to preview live 60fps capture, or import any video from your gallery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistSilver
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MidnightAbyss)
                ) {
                    Text("Enable Camera Preview", fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = {
                    if (isRecording) {
                        isRecording = false
                        onCapturedReady()
                    } else {
                        isRecording = true
                    }
                },
                color = if (isRecording) NeonMagenta else FrostWhite,
                shape = CircleShape,
                border = BorderStroke(4.dp, ElectricCyan),
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MovieCreation,
                        contentDescription = if (isRecording) "Stop and Edit" else "Record",
                        tint = MidnightAbyss
                    )
                }
            }
        }
    }
}
