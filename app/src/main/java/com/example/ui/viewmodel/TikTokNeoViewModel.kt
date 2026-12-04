package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.NeoAiService
import com.example.data.firebase.NeoRepository
import com.example.data.model.AiSearchResult
import com.example.data.model.HomeFeedTab
import com.example.data.model.InboxItem
import com.example.data.model.LiveChatMessage
import com.example.data.model.LiveStreamRoom
import com.example.data.model.StudioAiPackage
import com.example.data.model.StudioProject
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserVideoInteraction
import com.example.data.model.VideoComment
import com.example.data.model.VideoPost
import com.example.data.model.VideoQualityOption
import com.example.data.model.VirtualGift
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "TikTokNeoVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class TikTokNeoViewModel(
    private val repository: NeoRepository,
    private val aiService: NeoAiService,
    val currentUserId: String,
    private val initialDisplayName: String?,
    private val initialEmail: String?,
    private val initialPhotoUrl: String?
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(errorLabel: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorLabel, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: errorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiStateFlow("Failed to load creator profile")

    val feedState: StateFlow<UiState<List<VideoPost>>> =
        repository.observePublicVideos(currentUserId)
            .toUiStateFlow("Failed to load 4K video feed")

    val myVideosState: StateFlow<UiState<List<VideoPost>>> =
        repository.observeMyVideos(currentUserId)
            .toUiStateFlow("Failed to load published videos")

    val interactionsState: StateFlow<Map<String, UserVideoInteraction>> =
        repository.observeInteractions(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Failed to observe interactions", error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyMap()
            )

    val followsState: StateFlow<Set<String>> =
        repository.observeFollows(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Failed to observe follows", error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptySet()
            )

    val liveStreamsState: StateFlow<UiState<List<LiveStreamRoom>>> =
        repository.observeLiveStreams(currentUserId)
            .toUiStateFlow("Failed to load live streams")

    val studioProjectsState: StateFlow<List<StudioProject>> =
        repository.observeStudioProjects(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Failed to observe studio projects", error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val inboxState: StateFlow<UiState<List<InboxItem>>> =
        repository.observeInbox(currentUserId)
            .toUiStateFlow("Failed to load inbox")

    private val _selectedVideoForComments = MutableStateFlow<String?>(null)
    val commentsState: StateFlow<UiState<List<VideoComment>>> =
        _selectedVideoForComments.flatMapLatest { videoId ->
            if (videoId.isNullOrBlank()) {
                flowOf<UiState<List<VideoComment>>>(UiState.Success(emptyList()))
            } else {
                repository.observeComments(videoId, currentUserId)
                    .map<List<VideoComment>, UiState<List<VideoComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load comments"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    private val _activeLiveStreamId = MutableStateFlow<String?>(null)
    val liveMessagesState: StateFlow<UiState<List<LiveChatMessage>>> =
        _activeLiveStreamId.flatMapLatest { streamId ->
            if (streamId.isNullOrBlank()) {
                flowOf<UiState<List<LiveChatMessage>>>(UiState.Success(emptyList()))
            } else {
                repository.observeLiveMessages(streamId, currentUserId)
                    .map<List<LiveChatMessage>, UiState<List<LiveChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load live chat"))
                    }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    private val _homeFeedTab = MutableStateFlow(HomeFeedTab.FOR_YOU)
    val homeFeedTab: StateFlow<HomeFeedTab> = _homeFeedTab.asStateFlow()

    private val _selectedQuality = MutableStateFlow(VideoQualityOption.AUTO_4K)
    val selectedQuality: StateFlow<VideoQualityOption> = _selectedQuality.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _loopEnabled = MutableStateFlow(true)
    val loopEnabled: StateFlow<Boolean> = _loopEnabled.asStateFlow()

    private val _subtitlesEnabled = MutableStateFlow(true)
    val subtitlesEnabled: StateFlow<Boolean> = _subtitlesEnabled.asStateFlow()

    private val _translatedSubtitles = MutableStateFlow<Map<String, String>>(emptyMap())
    val translatedSubtitles: StateFlow<Map<String, String>> = _translatedSubtitles.asStateFlow()

    private val _isTranslating = MutableStateFlow(false)
    val isTranslating: StateFlow<Boolean> = _isTranslating.asStateFlow()

    private val _aiSearchState = MutableStateFlow<UiState<AiSearchResult?>>(UiState.Success(null))
    val aiSearchState: StateFlow<UiState<AiSearchResult?>> = _aiSearchState.asStateFlow()

    private val _studioAiState = MutableStateFlow<UiState<StudioAiPackage?>>(UiState.Success(null))
    val studioAiState: StateFlow<UiState<StudioAiPackage?>> = _studioAiState.asStateFlow()

    private val _creatorCoachingState = MutableStateFlow<UiState<String?>>(UiState.Success(null))
    val creatorCoachingState: StateFlow<UiState<String?>> = _creatorCoachingState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _focusedVideoId = MutableStateFlow<String?>(null)
    val focusedVideoId: StateFlow<String?> = _focusedVideoId.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfileAndSeedIfNeeded(
                uid = currentUserId,
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl
            ).onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to sync profile"
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun selectHomeFeedTab(tab: HomeFeedTab) {
        _homeFeedTab.value = tab
    }

    fun focusVideo(videoId: String?) {
        _focusedVideoId.value = videoId
    }

    fun setQualityOption(option: VideoQualityOption) {
        _selectedQuality.value = option
    }

    fun setPlaybackSpeed(speed: Float) {
        _playbackSpeed.value = speed
    }

    fun toggleMute() {
        _isMuted.value = !_isMuted.value
    }

    fun toggleLoop() {
        _loopEnabled.value = !_loopEnabled.value
    }

    fun toggleSubtitles() {
        _subtitlesEnabled.value = !_subtitlesEnabled.value
    }

    fun openComments(videoId: String?) {
        _selectedVideoForComments.value = videoId
    }

    fun selectLiveStream(streamId: String?) {
        _activeLiveStreamId.value = streamId
    }

    fun toggleLike(video: VideoPost) {
        val current = interactionsState.value[video.id]
        val liked = current?.liked == true
        val bookmarked = current?.bookmarked == true
        viewModelScope.launch {
            repository.toggleLike(video, liked, bookmarked).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update like"
            }
        }
    }

    fun toggleBookmark(video: VideoPost) {
        val current = interactionsState.value[video.id]
        val liked = current?.liked == true
        val bookmarked = current?.bookmarked == true
        viewModelScope.launch {
            repository.toggleBookmark(video, liked, bookmarked).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to save video"
            }
        }
    }

    fun shareVideo(video: VideoPost) {
        viewModelScope.launch {
            repository.recordShare(video.id).onSuccess {
                _statusBanner.value = "4K link copied & share recorded"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Share failed"
            }
        }
    }

    fun toggleFollow(creatorHandle: String, creatorName: String) {
        val following = followsState.value.contains(creatorHandle)
        viewModelScope.launch {
            repository.toggleFollow(creatorHandle, creatorName, following).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Follow update failed"
            }
        }
    }

    fun submitComment(videoId: String, text: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val handle = profile?.handle ?: "@neo_creator"
        val name = profile?.displayName ?: (initialDisplayName ?: "Neo Creator")
        viewModelScope.launch {
            repository.addComment(videoId, handle, name, text).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to post comment"
            }
        }
    }

    fun runAiSearch(query: String) {
        val catalog = (feedState.value as? UiState.Success)?.data.orEmpty()
        if (query.isBlank()) {
            _aiSearchState.value = UiState.Success(null)
            return
        }
        viewModelScope.launch {
            _aiSearchState.value = UiState.Loading
            aiService.searchVideos(query, catalog)
                .onSuccess { res -> _aiSearchState.value = UiState.Success(res) }
                .onFailure { err -> _aiSearchState.value = UiState.Error(err.localizedMessage ?: "AI search failed") }
        }
    }

    fun translateVideoSubtitle(video: VideoPost, targetLanguage: String) {
        val sourceText = video.subtitleText?.takeIf { it.isNotBlank() } ?: video.caption
        viewModelScope.launch {
            _isTranslating.value = true
            aiService.translateSubtitle(sourceText, targetLanguage)
                .onSuccess { translated ->
                    _translatedSubtitles.value = _translatedSubtitles.value + (video.id to "[$targetLanguage] $translated")
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "AI translation failed"
                }
            _isTranslating.value = false
        }
    }

    fun generateStudioAiEnhancements(title: String, notes: String, speedPreset: String) {
        viewModelScope.launch {
            _studioAiState.value = UiState.Loading
            aiService.generateStudioEnhancements(title, notes, speedPreset)
                .onSuccess { pkg -> _studioAiState.value = UiState.Success(pkg) }
                .onFailure { err -> _studioAiState.value = UiState.Error(err.localizedMessage ?: "AI studio failed") }
        }
    }

    fun saveStudioDraft(project: StudioProject) {
        viewModelScope.launch {
            repository.saveStudioProject(project)
                .onSuccess { _statusBanner.value = "Studio timeline draft saved to cloud" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save draft" }
        }
    }

    fun publishFromStudio(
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
        qualityLabel: String,
        onPublished: () -> Unit
    ) {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
        viewModelScope.launch {
            repository.publishVideoFromStudio(
                profile = profile,
                title = title,
                caption = caption,
                category = category,
                hashtags = hashtags,
                audioTrack = audioTrack,
                subtitleText = subtitleText,
                videoUrl = videoUrl,
                colorGrade = colorGrade,
                speedRamp = speedRamp,
                transitionEffect = transitionEffect,
                qualityLabel = qualityLabel
            ).onSuccess { newId ->
                _focusedVideoId.value = newId
                _statusBanner.value = "Published 4K reel to TikTok Neo feed!"
                onPublished()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Publish failed"
            }
        }
    }

    fun startNewLiveStream(title: String, category: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
        viewModelScope.launch {
            repository.startLiveStream(profile, title, category)
                .onSuccess { streamId ->
                    _activeLiveStreamId.value = streamId
                    _statusBanner.value = "You are LIVE in 4K Ultra HD!"
                }
                .onFailure { err -> _statusBanner.value = err.localizedMessage ?: "Could not start live stream" }
        }
    }

    fun sendLiveChat(streamId: String, message: String) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val handle = profile?.handle ?: "@neo_creator"
        viewModelScope.launch {
            repository.sendLiveMessageOrGift(streamId, handle, message)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Chat send failed" }
        }
    }

    fun sendLiveGift(streamId: String, gift: VirtualGift) {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val handle = profile?.handle ?: "@neo_creator"
        viewModelScope.launch {
            repository.sendLiveMessageOrGift(
                streamId = streamId,
                senderHandle = handle,
                message = "Sent ${gift.badge} ${gift.name} (+${gift.coins} NeoCoins)!",
                giftName = gift.name,
                giftCoins = gift.coins
            ).onSuccess {
                _statusBanner.value = "Sent ${gift.badge} ${gift.name}!"
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Gift send failed"
            }
        }
    }

    fun toggleLiveSlowMode(stream: LiveStreamRoom) {
        viewModelScope.launch {
            repository.toggleLiveSlowMode(stream)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Moderator update failed" }
        }
    }

    fun generateCreatorCoaching() {
        val profile = (userProfileState.value as? UiState.Success)?.data ?: return
        val videos = (myVideosState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            _creatorCoachingState.value = UiState.Loading
            aiService.generateCreatorCoaching(profile, videos)
                .onSuccess { advice -> _creatorCoachingState.value = UiState.Success(advice) }
                .onFailure { err -> _creatorCoachingState.value = UiState.Error(err.localizedMessage ?: "AI coaching failed") }
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        preferredQuality: String,
        subscriptionEnabled: Boolean,
        sponsoredBrand: String?
    ) {
        viewModelScope.launch {
            repository.updateProfileSettings(displayName, bio, preferredQuality, subscriptionEnabled, sponsoredBrand)
                .onSuccess { _statusBanner.value = "Creator settings saved" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun markInboxRead(itemId: String) {
        viewModelScope.launch {
            repository.markInboxRead(itemId)
        }
    }

    fun sendDirectMessage(recipientHandle: String, recipientName: String, message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            repository.sendDirectMessage(recipientHandle, recipientName, message)
                .onSuccess { _statusBanner.value = "Encrypted DM sent to $recipientHandle" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to send message" }
        }
    }
}
