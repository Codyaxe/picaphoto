package com.picaphoto.ui.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import com.picaphoto.AppContainer
import com.picaphoto.R
import com.picaphoto.data.AlbumEntity
import com.picaphoto.data.AppSettings
import com.picaphoto.data.AppThemeMode
import com.picaphoto.data.AssetAvailability
import com.picaphoto.data.PerfSnapshot
import com.picaphoto.domain.FaceGroupSummary
import com.picaphoto.domain.FaceItem
import com.picaphoto.domain.IndexingPhase
import com.picaphoto.domain.IndexingUiState
import com.picaphoto.domain.PermissionSnapshot
import com.picaphoto.domain.PersonTag
import com.picaphoto.domain.PhotoAccessLevel
import com.picaphoto.domain.PhotoDetail
import com.picaphoto.domain.PhotoResult
import com.picaphoto.ui.companion.CompanionExpression
import com.picaphoto.voice.CompanionReply
import com.picaphoto.work.IndexingWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object PermissionChecker {
    fun readSnapshot(context: Context): PermissionSnapshot {
        val photoAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val full = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES,
            ) == PackageManager.PERMISSION_GRANTED
            val partial = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                ) == PackageManager.PERMISSION_GRANTED
            when {
                full -> PhotoAccessLevel.FULL
                partial -> PhotoAccessLevel.PARTIAL
                else -> PhotoAccessLevel.NONE
            }
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) PhotoAccessLevel.FULL else PhotoAccessLevel.NONE
        }

        val hasLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_MEDIA_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        val canReadVideos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_VIDEO,
            ) == PackageManager.PERMISSION_GRANTED ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                    ) == PackageManager.PERMISSION_GRANTED)
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        }

        val hasCamera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED

        return PermissionSnapshot(
            photoAccess = photoAccess,
            hasMediaLocation = hasLocation,
            hasRecordAudio = hasMic,
            canReadVideos = canReadVideos,
            hasCamera = hasCamera,
        )
    }

    fun videoPermissionsToRequest(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
    }

    fun photoPermissionsToRequest(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        else -> arrayOf(
            Manifest.permission.READ_EXTERNAL_STORAGE,
        )
    }
}

sealed interface ChatMessage {
    val id: String

    data class CompanionPrompt(
        override val id: String,
        val text: String,
    ) : ChatMessage

    data class UserQuery(
        override val id: String,
        val text: String,
    ) : ChatMessage

    data class PhotoResults(
        override val id: String,
        val photos: List<PhotoResult>,
        val emptyMessage: String? = null,
    ) : ChatMessage
}

enum class SearchResultSort {
    RELEVANCE,
    NEWEST,
    OLDEST,
}

data class SearchUiState(
    val query: String = "",
    val results: List<PhotoResult> = emptyList(),
    val recentPhotos: List<PhotoResult> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val isChatMode: Boolean = false,
    val chatEntryFromAiPill: Boolean = false,
    val isChatExpanded: Boolean = false,
    val isViewingAllResults: Boolean = false,
    val resultSort: SearchResultSort = SearchResultSort.RELEVANCE,
    val resultOnlyWithPlace: Boolean = false,
    val resultGridColumns: Int = 4,
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false,
    val indexedPhotoCount: Int = 0,
    val isListening: Boolean = false,
    val voiceTranscript: String? = null,
    val companionExpression: CompanionExpression = CompanionExpression.IDLE,
    val companionBubble: String = "",
    val mouthOpen: Float = 0f,
    val isDemoMode: Boolean = false,
    val permissions: PermissionSnapshot = PermissionSnapshot(),
)

class SearchViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val initialPrompt = container.appContext.getString(R.string.chat_initial_prompt)

    private val _state = MutableStateFlow(
        SearchUiState(
            isDemoMode = container.isDemoMode,
            permissions = PermissionChecker.readSnapshot(container.appContext),
            companionBubble = container.companionLogic.greet().bubbleText,
            chatMessages = listOf(
                ChatMessage.CompanionPrompt(id = "welcome_prompt", text = initialPrompt),
            ),
        ),
    )
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var voiceJob: Job? = null
    private var voiceAutoSendJob: Job? = null
    private val voiceMutex = Mutex()
    private var searchJob: Job? = null
    private var voiceEnabled: Boolean = true
    private var autoSendVoice: Boolean = true
    private var userDisplayName: String = ""
    private var warnedTtsMissing: Boolean = false
    private var msgSeq: Int = 0

    init {
        viewModelScope.launch {
            container.database.photoDao().observePhotoCount().collect { count ->
                _state.update { it.copy(indexedPhotoCount = count) }
            }
        }
        viewModelScope.launch {
            container.database.photoDao().observeRecentPhotos(12).collect { entities ->
                val mapped = entities.map {
                    PhotoResult(
                        id = it.id,
                        uri = it.uri,
                        dateTaken = it.dateTaken,
                        placeName = it.placeName,
                        city = it.city,
                        score = 1f,
                    )
                }
                _state.update { it.copy(recentPhotos = mapped) }
            }
        }
        viewModelScope.launch {
            container.settingsStore.settingsFlow.collect { settings ->
                voiceEnabled = settings.companionVoiceEnabled
                autoSendVoice = settings.autoSendVoice
                val prevName = userDisplayName
                userDisplayName = settings.userDisplayName
                if (prevName != userDisplayName && !_state.value.hasSearched && !_state.value.isListening) {
                    val greet = personalizedGreeting()
                    _state.update { it.copy(companionBubble = greet) }
                }
            }
        }
        viewModelScope.launch {
            combine(
                container.voiceLinePlayer.mouthOpen,
                container.audioRecorder.amplitude,
            ) { voiceMouth, micLevel ->
                maxOf(voiceMouth, micLevel)
            }.collect { mouth ->
                _state.update { it.copy(mouthOpen = mouth) }
            }
        }
        @OptIn(kotlinx.coroutines.FlowPreview::class)
        viewModelScope.launch {
            container.mediaStoreRepository.observeGalleryChanges()
                .debounce(2000L)
                .collect {
                    val settings = container.settingsStore.current()
                    if (!settings.indexingPaused && _state.value.permissions.canReadPhotos) {
                        container.indexingScheduler.triggerImmediateScan(
                            chargingOnly = false,
                            ignorePause = false,
                            replaceExisting = false,
                        )
                    }
                }
        }
    }

    fun refreshPermissions() {
        val snapshot = PermissionChecker.readSnapshot(container.appContext)
        _state.update { it.copy(permissions = snapshot) }
    }

    fun openChatMode(fromAiPill: Boolean = false) {
        _state.update {
            it.copy(
                isChatMode = true,
                chatEntryFromAiPill = fromAiPill,
                isViewingAllResults = false,
            )
        }
    }

    fun exitChatMode() {
        searchJob?.cancel()
        val greet = container.companionLogic.greet()
        _state.update {
            it.copy(
                isChatMode = false,
                chatEntryFromAiPill = false,
                isChatExpanded = false,
                isViewingAllResults = false,
                isSearching = false,
                companionExpression = greet.expression,
                companionBubble = greet.bubbleText,
            )
        }
    }

    fun toggleChatExpanded() {
        _state.update { it.copy(isChatExpanded = !it.isChatExpanded) }
    }

    fun openSeeAllResults() {
        _state.update { it.copy(isViewingAllResults = true) }
    }

    fun closeSeeAllResults() {
        _state.update { it.copy(isViewingAllResults = false) }
    }

    fun cycleResultSort() {
        _state.update {
            val next = when (it.resultSort) {
                SearchResultSort.RELEVANCE -> SearchResultSort.NEWEST
                SearchResultSort.NEWEST -> SearchResultSort.OLDEST
                SearchResultSort.OLDEST -> SearchResultSort.RELEVANCE
            }
            it.copy(resultSort = next)
        }
    }

    fun toggleResultPlaceFilter() {
        if (!_state.value.permissions.hasMediaLocation) return
        _state.update { it.copy(resultOnlyWithPlace = !it.resultOnlyWithPlace) }
    }

    fun cycleResultGridColumns() {
        _state.update {
            val next = when (it.resultGridColumns) {
                4 -> 3
                3 -> 2
                else -> 4
            }
            it.copy(resultGridColumns = next)
        }
    }

    fun setResultSort(sort: SearchResultSort) {
        _state.update { it.copy(resultSort = sort) }
    }

    fun setResultOnlyWithPlace(enabled: Boolean) {
        if (enabled && !_state.value.permissions.hasMediaLocation) return
        _state.update { it.copy(resultOnlyWithPlace = enabled) }
    }

    fun setResultGridColumns(columns: Int) {
        _state.update { it.copy(resultGridColumns = columns.coerceIn(2, 4)) }
    }

    fun onQueryChanged(newQuery: String) {
        _state.update { it.copy(query = newQuery) }
    }

    fun onClearQuery() {
        searchJob?.cancel()
        val greet = container.companionLogic.greet()
        _state.update {
            it.copy(
                query = "",
                results = emptyList(),
                hasSearched = false,
                isSearching = false,
                voiceTranscript = null,
                isViewingAllResults = false,
                companionExpression = greet.expression,
                companionBubble = greet.bubbleText,
                chatMessages = listOf(
                    ChatMessage.CompanionPrompt(id = "welcome_prompt", text = initialPrompt),
                ),
            )
        }
    }

    fun onEditTranscript(updatedTranscript: String) {
        _state.update {
            it.copy(
                query = updatedTranscript,
                voiceTranscript = updatedTranscript.takeIf { s -> s.isNotBlank() },
            )
        }
        submitSearch(updatedTranscript)
    }

    fun onDismissTranscript() {
        _state.update { it.copy(voiceTranscript = null) }
    }

    fun submitSearch(overrideQuery: String? = null) {
        val raw = (overrideQuery ?: _state.value.query).trim()
        if (raw.isEmpty()) {
            openChatMode()
            return
        }

        searchJob?.cancel()
        val userMsgId = "user_${++msgSeq}"
        val thinkingReply = container.companionLogic.thinking()

        _state.update { current ->
            current.copy(
                isChatMode = true,
                isViewingAllResults = false,
                isSearching = true,
                hasSearched = true,
                query = "",
                chatMessages = current.chatMessages + ChatMessage.UserQuery(userMsgId, raw),
            )
        }
        applyCompanionReply(thinkingReply, speak = false)

        searchJob = viewModelScope.launch {
            try {
                val results = withContext(Dispatchers.Default) {
                    val knownPeople = container.database.faceDao().getAllNamedPeople()
                    val parsed = container.queryParser.parse(
                        rawQuery = raw,
                        knownPeople = knownPeople,
                        knownPlaces = container.geocoder.cityNames,
                        placeFilterEnabled = _state.value.permissions.hasMediaLocation,
                    )
                    container.ranker.search(parsed)
                }
                val parsed = container.queryParser.parse(
                    rawQuery = raw,
                    knownPeople = emptyList(),
                    knownPlaces = container.geocoder.cityNames,
                    placeFilterEnabled = _state.value.permissions.hasMediaLocation,
                )
                val reply = if (results.isEmpty()) {
                    container.companionLogic.notFound()
                } else {
                    container.companionLogic.found(
                        count = results.size,
                        personName = parsed.personNames.firstOrNull(),
                        placeName = parsed.placeQuery,
                    )
                }

                val resultMsg = if (results.isEmpty()) {
                    ChatMessage.PhotoResults(
                        id = "res_${++msgSeq}",
                        photos = emptyList(),
                        emptyMessage = reply.bubbleText,
                    )
                } else {
                    ChatMessage.PhotoResults(
                        id = "res_${++msgSeq}",
                        photos = results,
                    )
                }

                _state.update { current ->
                    current.copy(
                        results = results,
                        isSearching = false,
                        chatMessages = current.chatMessages + resultMsg,
                    )
                }
                applyCompanionReply(reply, speak = true)
            } catch (_: Throwable) {
                val errReply = container.companionLogic.error()
                _state.update { current ->
                    current.copy(
                        isSearching = false,
                        chatMessages = current.chatMessages + ChatMessage.CompanionPrompt(
                            id = "err_${++msgSeq}",
                            text = errReply.bubbleText,
                        ),
                    )
                }
                applyCompanionReply(errReply, speak = true)
            }
        }
    }

    private fun personalizedGreeting(): String {
        val base = container.companionLogic.greet().bubbleText
        val name = userDisplayName.trim()
        return if (name.isNotEmpty()) {
            base.replaceFirst("Hello!", "Hello, $name!")
        } else {
            base
        }
    }

    fun startPushToTalk() {
        refreshPermissions()
        if (!_state.value.permissions.hasRecordAudio) {
            applyCompanionReply(container.companionLogic.micDenied(), speak = true)
            return
        }
        if (_state.value.isListening) return

        voiceAutoSendJob?.cancel()
        voiceAutoSendJob = null
        val listenReply = container.companionLogic.listening()
        applyCompanionReply(listenReply, speak = false)
        _state.update { it.copy(isListening = true, voiceTranscript = null) }

        val previousJob = voiceJob
        voiceJob = viewModelScope.launch {
            container.audioRecorder.stop()
            previousJob?.cancelAndJoin()
            voiceMutex.withLock {
                val engine = container.speechRecognizerEngine
                val ready = engine.ensureReady()
                if (!ready) {
                    container.audioRecorder.recordStream { _, _ -> }
                    return@withLock
                }
                engine.resetSession()
                container.audioRecorder.recordStream { bytes, len ->
                    val partial = engine.acceptAudio(bytes, len)
                    if (!partial.isNullOrBlank()) {
                        val changed = partial != _state.value.voiceTranscript
                        _state.update { it.copy(voiceTranscript = partial, query = partial) }
                        if (changed && autoSendVoice) {
                            voiceAutoSendJob?.cancel()
                            voiceAutoSendJob = viewModelScope.launch {
                                delay(1650L)
                                if (_state.value.isListening && !_state.value.voiceTranscript.isNullOrBlank()) {
                                    stopPushToTalk()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun stopPushToTalk() {
        if (!_state.value.isListening) return
        val stopNanos = System.nanoTime()
        voiceAutoSendJob?.cancel()
        voiceAutoSendJob = null
        val fallbackTranscript = _state.value.voiceTranscript.orEmpty().trim()
        container.audioRecorder.stop()
        val activeJob = voiceJob
        voiceJob = null

        viewModelScope.launch {
            activeJob?.cancelAndJoin()
            val engineTranscript = voiceMutex.withLock {
                withContext(Dispatchers.Default) {
                    container.speechRecognizerEngine.finishSession()
                }
            }
            val transcript = engineTranscript.trim().ifBlank { fallbackTranscript }
            container.perfMetrics.recordTranscriptDelayNanos(System.nanoTime() - stopNanos)
            _state.update { it.copy(isListening = false) }

            if (transcript.isNotBlank()) {
                _state.update {
                    it.copy(
                        query = transcript,
                        voiceTranscript = transcript,
                        isChatMode = true,
                    )
                }
                submitSearch(transcript)
            } else {
                val reply = if (container.speechRecognizerEngine.isFallback) {
                    container.companionLogic.greet()
                } else {
                    container.companionLogic.notFound()
                }
                applyCompanionReply(reply, speak = false)
            }
        }
    }

    fun cancelPushToTalk() {
        if (!_state.value.isListening) return
        voiceAutoSendJob?.cancel()
        voiceAutoSendJob = null
        container.audioRecorder.stop()
        val activeJob = voiceJob
        voiceJob = null
        val greet = container.companionLogic.greet()
        _state.update {
            it.copy(
                isListening = false,
                voiceTranscript = null,
                companionExpression = greet.expression,
                companionBubble = personalizedGreeting(),
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            activeJob?.cancelAndJoin()
            voiceMutex.withLock {
                runCatching { container.speechRecognizerEngine.resetSession() }
            }
        }
    }

    private fun applyCompanionReply(reply: CompanionReply, speak: Boolean) {
        _state.update {
            it.copy(
                companionExpression = reply.expression,
                companionBubble = reply.bubbleText,
            )
        }
        if (speak) {
            val played = container.voiceLinePlayer.play(
                lineId = reply.voiceLineId,
                spokenText = reply.spokenText,
                voiceEnabled = voiceEnabled,
            )
            if (voiceEnabled && !played && !warnedTtsMissing && !container.voiceLinePlayer.isOfflineTtsAvailable) {
                warnedTtsMissing = true
                val notice = container.companionLogic.ttsMissing()
                _state.update { it.copy(companionBubble = notice.bubbleText) }
            }
        }
    }

    override fun onCleared() {
        container.audioRecorder.stop()
        container.voiceLinePlayer.stopCurrent()
        super.onCleared()
    }
}

enum class PhotoCategoryFilter {
    ALL,
    PLACES,
    ALBUMS,
    DATES,
    GIFS,
    VIDEOS,
}

enum class PhotoSortField {
    DATE,
    NAME,
}

enum class PhotoSortDirection {
    DESCENDING,
    ASCENDING,
}

enum class PhotoDateFilter {
    ALL,
    LAST_7_DAYS,
    LAST_30_DAYS,
    YEAR,
}

enum class OrganizerPanelMode {
    SORT,
    FILTER,
    VIEW,
}

data class PhotoYearSection(
    val label: String,
    val photos: List<PhotoResult>,
)

data class AlbumSummary(
    val id: String,
    val name: String,
    val coverUri: String,
    val photos: List<PhotoResult>,
    val isCustom: Boolean = false,
    val customAlbumId: Long? = null,
)

data class PhotosUiState(
    val category: PhotoCategoryFilter = PhotoCategoryFilter.ALL,
    val sortField: PhotoSortField = PhotoSortField.DATE,
    val sortDirection: PhotoSortDirection = PhotoSortDirection.DESCENDING,
    val sortNewestFirst: Boolean = true,
    val onlyWithPlace: Boolean = false,
    val selectedPlace: String? = null,
    val availablePlaces: List<String> = emptyList(),
    val dateFilter: PhotoDateFilter = PhotoDateFilter.ALL,
    val selectedYear: Int? = null,
    val availableYears: List<Int> = emptyList(),
    val onlyWithNamedPeople: Boolean = false,
    val selectedPersonName: String? = null,
    val availablePeopleNames: List<String> = emptyList(),
    val gridColumns: Int = 4,
    val sections: List<PhotoYearSection> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val selectedAlbumId: String? = null,
    val totalCount: Int = 0,
    val hasMediaLocation: Boolean = false,
    val canReadVideos: Boolean = true,
) {
    val hasActiveFilters: Boolean
        get() = onlyWithPlace ||
            selectedPlace != null ||
            dateFilter != PhotoDateFilter.ALL ||
            onlyWithNamedPeople ||
            selectedPersonName != null
}

private data class PhotosControlState(
    val category: PhotoCategoryFilter = PhotoCategoryFilter.ALL,
    val sortField: PhotoSortField = PhotoSortField.DATE,
    val sortDirection: PhotoSortDirection = PhotoSortDirection.DESCENDING,
    val onlyWithPlace: Boolean = false,
    val selectedPlace: String? = null,
    val dateFilter: PhotoDateFilter = PhotoDateFilter.ALL,
    val selectedYear: Int? = null,
    val onlyWithNamedPeople: Boolean = false,
    val selectedPersonName: String? = null,
    val gridColumns: Int = 4,
    val selectedAlbumId: String? = null,
    val hasLocation: Boolean = false,
    val canReadVideos: Boolean = false,
    val refreshToken: Int = 0,
)

private data class MediaStoreExtraMedia(
    val gifMediaIds: Set<Long> = emptySet(),
    val videos: List<com.picaphoto.data.DeviceVideo> = emptyList(),
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PhotosViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _controls = MutableStateFlow(
        PermissionChecker.readSnapshot(container.appContext).let { snap ->
            PhotosControlState(
                hasLocation = snap.hasMediaLocation,
                canReadVideos = snap.canReadVideos,
            )
        },
    )

    private val galleryRefreshTrigger = kotlinx.coroutines.flow.merge(
        container.mediaStoreRepository.observeGalleryChanges().map { Unit },
        _controls.map { it.refreshToken },
    )

    private val extraMediaFlow: kotlinx.coroutines.flow.Flow<MediaStoreExtraMedia> =
        galleryRefreshTrigger.flatMapLatest {
            kotlinx.coroutines.flow.flow {
                val gifs = container.mediaStoreRepository.queryGifMediaStoreIds()
                val videos = container.mediaStoreRepository.queryAllVideos()
                emit(MediaStoreExtraMedia(gifMediaIds = gifs, videos = videos))
            }
        }

    val state: StateFlow<PhotosUiState> = combine(
        container.database.photoDao().observeAllPhotos(),
        container.database.faceDao().observePhotoNamedPeople(),
        container.database.albumDao().observeAllAlbums(),
        container.database.albumDao().observeAllAlbumPhotos(),
        extraMediaFlow,
        _controls,
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val entities = args[0] as List<com.picaphoto.data.PhotoEntity>
        @Suppress("UNCHECKED_CAST")
        val namedPeopleRows = args[1] as List<com.picaphoto.data.PhotoPersonRow>
        @Suppress("UNCHECKED_CAST")
        val customAlbums = args[2] as List<com.picaphoto.data.AlbumEntity>
        @Suppress("UNCHECKED_CAST")
        val albumPhotoRefs = args[3] as List<com.picaphoto.data.AlbumPhotoCrossRef>
        val extraMedia = args[4] as MediaStoreExtraMedia
        val controls = args[5] as PhotosControlState

        val hasLocation = controls.hasLocation
        val zone = ZoneId.systemDefault()
        val nowMillis = System.currentTimeMillis()
        val unknownLabel = container.appContext.getString(R.string.photos_unknown_year)

        if (controls.category == PhotoCategoryFilter.VIDEOS) {
            val videoYears = extraMedia.videos.mapNotNull { v ->
                v.dateTakenMillis.takeIf { it > 0L }?.let { Instant.ofEpochMilli(it).atZone(zone).year }
            }.distinct().sortedDescending()

            val filteredVideos = extraMedia.videos.filter { video ->
                when (controls.dateFilter) {
                    PhotoDateFilter.ALL -> true
                    PhotoDateFilter.LAST_7_DAYS -> video.dateTakenMillis >= nowMillis - TimeUnit.DAYS.toMillis(7)
                    PhotoDateFilter.LAST_30_DAYS -> video.dateTakenMillis >= nowMillis - TimeUnit.DAYS.toMillis(30)
                    PhotoDateFilter.YEAR -> controls.selectedYear == null ||
                        (video.dateTakenMillis > 0L && Instant.ofEpochMilli(video.dateTakenMillis).atZone(zone).year == controls.selectedYear)
                }
            }

            val sortedVideos = when (controls.sortField) {
                PhotoSortField.DATE -> {
                    if (controls.sortDirection == PhotoSortDirection.DESCENDING) {
                        filteredVideos.sortedByDescending { it.dateTakenMillis }
                    } else {
                        filteredVideos.sortedBy { it.dateTakenMillis }
                    }
                }
                PhotoSortField.NAME -> {
                    if (controls.sortDirection == PhotoSortDirection.ASCENDING) {
                        filteredVideos.sortedWith(compareBy<com.picaphoto.data.DeviceVideo> { it.displayName.lowercase() }.thenByDescending { it.dateTakenMillis })
                    } else {
                        filteredVideos.sortedWith(compareByDescending<com.picaphoto.data.DeviceVideo> { it.displayName.lowercase() }.thenByDescending { it.dateTakenMillis })
                    }
                }
            }

            val videoSections = sortedVideos.groupBy { video ->
                when (controls.sortField) {
                    PhotoSortField.DATE -> {
                        if (video.dateTakenMillis > 0L) {
                            Instant.ofEpochMilli(video.dateTakenMillis).atZone(zone).year.toString()
                        } else {
                            unknownLabel
                        }
                    }
                    PhotoSortField.NAME -> {
                        val ch = video.displayName.trim().firstOrNull()?.uppercaseChar()
                        if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
                    }
                }
            }.map { (label, list) ->
                PhotoYearSection(
                    label = label,
                    photos = list.map { v ->
                        PhotoResult(
                            id = -v.mediaStoreId,
                            uri = v.uri.toString(),
                            dateTaken = v.dateTakenMillis,
                            placeName = v.folderName,
                            city = v.displayName.ifBlank { null },
                            score = 1f,
                            mimeType = v.mimeType,
                            durationMillis = v.durationMillis,
                            isVideo = true,
                        )
                    },
                )
            }

            return@combine PhotosUiState(
                category = controls.category,
                sortField = controls.sortField,
                sortDirection = controls.sortDirection,
                sortNewestFirst = controls.sortField == PhotoSortField.DATE && controls.sortDirection == PhotoSortDirection.DESCENDING,
                dateFilter = controls.dateFilter,
                selectedYear = controls.selectedYear,
                availableYears = videoYears,
                gridColumns = controls.gridColumns,
                sections = videoSections,
                totalCount = sortedVideos.size,
                hasMediaLocation = hasLocation,
                canReadVideos = controls.canReadVideos,
            )
        }

        val photoNamesMap = mutableMapOf<Long, MutableSet<String>>()
        for (row in namedPeopleRows) {
            photoNamesMap.getOrPut(row.photoId) { mutableSetOf() }.add(row.name.trim())
        }

        val availablePlaces = if (hasLocation) {
            entities.mapNotNull { it.city?.trim()?.takeIf(String::isNotBlank) ?: it.placeName?.trim()?.takeIf(String::isNotBlank) }
                .distinct()
                .sorted()
        } else {
            emptyList()
        }
        val availableYears = entities.mapNotNull { photo ->
            photo.dateTaken.takeIf { it > 0L }?.let { Instant.ofEpochMilli(it).atZone(zone).year }
        }.distinct().sortedDescending()
        val availablePeopleNames = namedPeopleRows.map { it.name.trim() }
            .filter(String::isNotBlank)
            .distinct()
            .sorted()

        val filtered = entities.filter { photo ->
            val photoPlace = photo.city?.trim()?.takeIf(String::isNotBlank) ?: photo.placeName?.trim()?.takeIf(String::isNotBlank)
            val matchesPlaceFilter = when {
                controls.selectedPlace != null -> hasLocation && photoPlace.equals(controls.selectedPlace, ignoreCase = true)
                controls.onlyWithPlace -> hasLocation && photoPlace != null
                else -> true
            }

            val matchesDateFilter = when (controls.dateFilter) {
                PhotoDateFilter.ALL -> true
                PhotoDateFilter.LAST_7_DAYS -> photo.dateTaken >= nowMillis - TimeUnit.DAYS.toMillis(7)
                PhotoDateFilter.LAST_30_DAYS -> photo.dateTaken >= nowMillis - TimeUnit.DAYS.toMillis(30)
                PhotoDateFilter.YEAR -> controls.selectedYear == null || (photo.dateTaken > 0L && Instant.ofEpochMilli(photo.dateTaken).atZone(zone).year == controls.selectedYear)
            }

            val namesInPhoto = photoNamesMap[photo.id].orEmpty()
            val matchesPeopleFilter = when {
                controls.selectedPersonName != null -> namesInPhoto.any { it.equals(controls.selectedPersonName, ignoreCase = true) }
                controls.onlyWithNamedPeople -> namesInPhoto.isNotEmpty()
                else -> true
            }

            val isGifPhoto = photo.mimeType.equals("image/gif", ignoreCase = true) ||
                photo.uri.endsWith(".gif", ignoreCase = true) ||
                photo.mediaStoreId in extraMedia.gifMediaIds

            val matchesCategory = when (controls.category) {
                PhotoCategoryFilter.PLACES -> hasLocation && photoPlace != null
                PhotoCategoryFilter.GIFS -> isGifPhoto
                else -> true
            }

            matchesPlaceFilter && matchesDateFilter && matchesPeopleFilter && matchesCategory
        }

        val sortNameKey: (com.picaphoto.data.PhotoEntity) -> String = { photo ->
            (photo.city?.trim()?.takeIf(String::isNotBlank)
                ?: photo.placeName?.trim()?.takeIf(String::isNotBlank)
                ?: Uri.decode(photo.uri).substringAfterLast('/').substringBeforeLast('.'))
                .lowercase()
        }

        val sorted = when (controls.sortField) {
            PhotoSortField.DATE -> {
                if (controls.sortDirection == PhotoSortDirection.DESCENDING) {
                    filtered.sortedByDescending { it.dateTaken }
                } else {
                    filtered.sortedBy { it.dateTaken }
                }
            }
            PhotoSortField.NAME -> {
                if (controls.sortDirection == PhotoSortDirection.ASCENDING) {
                    filtered.sortedWith(compareBy(sortNameKey).thenByDescending { it.dateTaken })
                } else {
                    filtered.sortedWith(compareByDescending(sortNameKey).thenByDescending { it.dateTaken })
                }
            }
        }

        val photoToResult: (com.picaphoto.data.PhotoEntity) -> PhotoResult = {
            val resolvedMime = it.mimeType ?: if (it.mediaStoreId in extraMedia.gifMediaIds) "image/gif" else null
            PhotoResult(
                id = it.id,
                uri = it.uri,
                dateTaken = it.dateTaken,
                placeName = it.placeName,
                city = it.city,
                score = 1f,
                mimeType = resolvedMime,
            )
        }

        val grouped = sorted.groupBy { photo ->
            when (controls.sortField) {
                PhotoSortField.DATE -> {
                    if (photo.dateTaken > 0L) {
                        Instant.ofEpochMilli(photo.dateTaken).atZone(zone).year.toString()
                    } else {
                        unknownLabel
                    }
                }
                PhotoSortField.NAME -> {
                    val ch = sortNameKey(photo).firstOrNull()?.uppercaseChar()
                    if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
                }
            }
        }

        val sections = grouped.map { (sectionLabel, list) ->
            PhotoYearSection(
                label = sectionLabel,
                photos = list.map(photoToResult),
            )
        }

        val sortedById = sorted.associateBy { it.id }
        val assignedPhotoIds = albumPhotoRefs.map { it.photoId }.toSet()
        val albumIdToPhotoIds = albumPhotoRefs.groupBy({ it.albumId }, { it.photoId })

        val customAlbumSummaries = customAlbums.map { album ->
            val memberIds = albumIdToPhotoIds[album.id].orEmpty().toSet()
            val memberPhotos = sorted.filter { it.id in memberIds }.map(photoToResult)
            AlbumSummary(
                id = "custom_${album.id}",
                name = album.name,
                coverUri = memberPhotos.firstOrNull()?.uri.orEmpty(),
                photos = memberPhotos,
                isCustom = true,
                customAlbumId = album.id,
            )
        }

        val unassignedPhotos = sorted.filter { it.id !in assignedPhotoIds }
        val albumFallback = container.appContext.getString(R.string.album_dcim_fallback)
        val albumBuckets = unassignedPhotos.groupBy { photo ->
            photo.folderName?.trim()?.takeIf(String::isNotBlank) ?: albumFallback
        }
        val autoAlbums = albumBuckets.map { (name, list) ->
            val mapped = list.map(photoToResult)
            AlbumSummary(
                id = "auto_$name",
                name = name,
                coverUri = mapped.firstOrNull()?.uri.orEmpty(),
                photos = mapped,
                isCustom = false,
                customAlbumId = null,
            )
        }
        val mappedAlbums = customAlbumSummaries + autoAlbums
        val sortedAlbums = when (controls.sortField) {
            PhotoSortField.DATE -> if (controls.sortDirection == PhotoSortDirection.DESCENDING) {
                mappedAlbums.sortedWith(
                    compareByDescending<AlbumSummary> { it.isCustom }
                        .thenByDescending { it.photos.maxOfOrNull(PhotoResult::dateTaken) ?: Long.MAX_VALUE },
                )
            } else {
                mappedAlbums.sortedWith(
                    compareByDescending<AlbumSummary> { it.isCustom }
                        .thenBy { it.photos.minOfOrNull(PhotoResult::dateTaken) ?: 0L },
                )
            }
            PhotoSortField.NAME -> if (controls.sortDirection == PhotoSortDirection.ASCENDING) {
                mappedAlbums.sortedBy { it.name.lowercase() }
            } else {
                mappedAlbums.sortedByDescending { it.name.lowercase() }
            }
        }
        // Keep sortedById referenced cleanly if needed
        sortedById.size

        PhotosUiState(
            category = controls.category,
            sortField = controls.sortField,
            sortDirection = controls.sortDirection,
            sortNewestFirst = controls.sortField == PhotoSortField.DATE && controls.sortDirection == PhotoSortDirection.DESCENDING,
            onlyWithPlace = controls.onlyWithPlace,
            selectedPlace = controls.selectedPlace,
            availablePlaces = availablePlaces,
            dateFilter = controls.dateFilter,
            selectedYear = controls.selectedYear,
            availableYears = availableYears,
            onlyWithNamedPeople = controls.onlyWithNamedPeople,
            selectedPersonName = controls.selectedPersonName,
            availablePeopleNames = availablePeopleNames,
            gridColumns = controls.gridColumns,
            sections = sections,
            albums = sortedAlbums,
            selectedAlbumId = controls.selectedAlbumId,
            totalCount = sorted.size,
            hasMediaLocation = hasLocation,
            canReadVideos = controls.canReadVideos,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PhotosUiState(),
    )

    fun refreshPermissions() {
        val snap = PermissionChecker.readSnapshot(container.appContext)
        _controls.update {
            it.copy(
                hasLocation = snap.hasMediaLocation,
                canReadVideos = snap.canReadVideos,
                refreshToken = it.refreshToken + 1,
            )
        }
    }

    fun setCategory(category: PhotoCategoryFilter) {
        _controls.update { it.copy(category = category, selectedAlbumId = null) }
    }

    fun selectAlbum(albumId: String?) {
        _controls.update { it.copy(selectedAlbumId = albumId) }
    }

    fun createAlbum(name: String, initialPhotoIds: Collection<Long> = emptyList()) {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val albumId = container.database.albumDao().insertAlbum(
                AlbumEntity(name = cleaned, createdAt = now),
            )
            if (initialPhotoIds.isNotEmpty()) {
                container.database.albumDao().movePhotosToAlbum(
                    photoIds = initialPhotoIds.toList(),
                    targetAlbumId = albumId,
                    nowMillis = now,
                )
            }
        }
    }

    fun renameAlbum(album: AlbumSummary, newName: String) {
        val cleaned = newName.trim()
        if (cleaned.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val existingId = album.customAlbumId
            if (existingId != null) {
                container.database.albumDao().renameAlbum(existingId, cleaned)
            } else {
                val now = System.currentTimeMillis()
                val newId = container.database.albumDao().insertAlbum(
                    AlbumEntity(name = cleaned, createdAt = now),
                )
                val memberIds = album.photos.map { it.id }
                if (memberIds.isNotEmpty()) {
                    container.database.albumDao().movePhotosToAlbum(
                        photoIds = memberIds,
                        targetAlbumId = newId,
                        nowMillis = now,
                    )
                }
                if (_controls.value.selectedAlbumId == album.id) {
                    _controls.update { it.copy(selectedAlbumId = "custom_$newId") }
                }
            }
        }
    }

    fun movePhotosToAlbum(photoIds: Collection<Long>, targetAlbum: AlbumSummary) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val targetId = targetAlbum.customAlbumId ?: run {
                val createdId = container.database.albumDao().insertAlbum(
                    AlbumEntity(name = targetAlbum.name, createdAt = now),
                )
                val existingIds = targetAlbum.photos.map { it.id }
                if (existingIds.isNotEmpty()) {
                    container.database.albumDao().movePhotosToAlbum(existingIds, createdId, now)
                }
                createdId
            }
            container.database.albumDao().movePhotosToAlbum(
                photoIds = photoIds.toList(),
                targetAlbumId = targetId,
                nowMillis = now,
            )
        }
    }

    fun deletePhotos(photoIds: Collection<Long>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            container.database.photoDao().deleteByIds(photoIds.toList())
            container.database.faceDao().deleteEmptyGroups()
        }
    }

    fun setSortField(field: PhotoSortField) {
        _controls.update { current ->
            val defaultDir = if (field == PhotoSortField.NAME) {
                PhotoSortDirection.ASCENDING
            } else {
                PhotoSortDirection.DESCENDING
            }
            current.copy(sortField = field, sortDirection = defaultDir)
        }
    }

    fun setSortDirection(direction: PhotoSortDirection) {
        _controls.update { it.copy(sortDirection = direction) }
    }

    fun setOnlyWithPlace(enabled: Boolean) {
        if (enabled && !_controls.value.hasLocation) return
        _controls.update { it.copy(onlyWithPlace = enabled, selectedPlace = null) }
    }

    fun setSelectedPlace(place: String?) {
        if (place != null && !_controls.value.hasLocation) return
        _controls.update { it.copy(selectedPlace = place, onlyWithPlace = false) }
    }

    fun setDateFilter(filter: PhotoDateFilter, year: Int? = null) {
        _controls.update {
            it.copy(
                dateFilter = filter,
                selectedYear = if (filter == PhotoDateFilter.YEAR) year else null,
            )
        }
    }

    fun setOnlyWithNamedPeople(enabled: Boolean) {
        _controls.update { it.copy(onlyWithNamedPeople = enabled, selectedPersonName = null) }
    }

    fun setSelectedPersonName(name: String?) {
        _controls.update { it.copy(selectedPersonName = name, onlyWithNamedPeople = false) }
    }

    fun clearAllFilters() {
        _controls.update {
            it.copy(
                onlyWithPlace = false,
                selectedPlace = null,
                dateFilter = PhotoDateFilter.ALL,
                selectedYear = null,
                onlyWithNamedPeople = false,
                selectedPersonName = null,
            )
        }
    }

    fun setGridColumns(columns: Int) {
        _controls.update { it.copy(gridColumns = columns.coerceIn(2, 4)) }
    }

    fun toggleSortOrder() {
        _controls.update {
            val nextDir = if (it.sortDirection == PhotoSortDirection.DESCENDING) {
                PhotoSortDirection.ASCENDING
            } else {
                PhotoSortDirection.DESCENDING
            }
            it.copy(sortDirection = nextDir)
        }
    }

    fun togglePlaceFilter() {
        if (!_controls.value.hasLocation) return
        _controls.update {
            val enableHasPlace = !it.onlyWithPlace || it.selectedPlace != null
            it.copy(onlyWithPlace = enableHasPlace, selectedPlace = null)
        }
    }

    fun cycleGridColumns() {
        _controls.update {
            val next = when (it.gridColumns) {
                4 -> 3
                3 -> 2
                else -> 4
            }
            it.copy(gridColumns = next)
        }
    }
}

class IndexingViewModel(
    private val container: AppContainer,
) : ViewModel() {

    val state: StateFlow<IndexingUiState> = combine(
        container.database.indexStateDao().observeState(),
        container.settingsStore.settingsFlow,
        container.indexingScheduler.observeOneTimeWork(),
        container.perfMetrics.snapshot,
    ) { dbState, settings, workInfo, perf ->
        val workRunning = workInfo?.state == WorkInfo.State.RUNNING
        val workWaiting = workInfo?.state == WorkInfo.State.ENQUEUED && settings.chargingOnlyIndexing
        val phase = when {
            settings.indexingPaused -> IndexingPhase.PAUSED
            workRunning -> IndexingPhase.RUNNING
            workWaiting -> IndexingPhase.WAITING_FOR_CHARGER
            else -> IndexingPhase.IDLE
        }

        val liveIndexed = workInfo?.progress?.getInt(IndexingWorker.KEY_INDEXED, -1) ?: -1
        val liveTotal = workInfo?.progress?.getInt(IndexingWorker.KEY_TOTAL, -1) ?: -1
        val liveRate = workInfo?.progress?.getDouble(IndexingWorker.KEY_PHOTOS_PER_SEC, -1.0) ?: -1.0

        IndexingUiState(
            phase = phase,
            indexedCount = if (liveIndexed >= 0) liveIndexed else (dbState?.indexedCount ?: 0),
            totalCount = if (liveTotal >= 0) liveTotal else (dbState?.totalCount ?: 0),
            photosPerSec = if (liveRate >= 0.0) liveRate else perf.indexingPhotosPerSec,
            lastScanAt = dbState?.lastScanAt ?: 0L,
            chargingOnly = settings.chargingOnlyIndexing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = IndexingUiState(),
    )

    fun togglePause() {
        viewModelScope.launch {
            val current = container.settingsStore.current()
            val nextPaused = !current.indexingPaused
            container.settingsStore.setIndexingPaused(nextPaused)
            if (nextPaused) {
                container.indexingScheduler.cancelActiveIndexing()
            } else {
                container.indexingScheduler.schedulePeriodic(current.chargingOnlyIndexing)
                container.indexingScheduler.triggerImmediateScan(
                    chargingOnly = false,
                    ignorePause = true,
                    replaceExisting = true,
                )
            }
        }
    }

    fun scanNow() {
        viewModelScope.launch {
            val current = container.settingsStore.current()
            container.settingsStore.setIndexingPaused(false)
            container.indexingScheduler.schedulePeriodic(current.chargingOnlyIndexing)
            container.indexingScheduler.triggerImmediateScan(
                chargingOnly = false,
                ignorePause = true,
                replaceExisting = true,
            )
        }
    }

    fun setChargingOnly(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsStore.setChargingOnlyIndexing(enabled)
            val paused = container.settingsStore.current().indexingPaused
            if (!paused) {
                container.indexingScheduler.schedulePeriodic(enabled)
            }
        }
    }
}

class PhotoViewerViewModel(
    initialPhotoId: Long,
    private val container: AppContainer,
    scopedPhotoIds: List<Long>? = null,
) : ViewModel() {

    private var activePhotoIds: List<Long>? = scopedPhotoIds
        ?.distinct()
        ?.takeIf { it.isNotEmpty() }

    private val _detail = MutableStateFlow<PhotoDetail?>(null)
    val detail: StateFlow<PhotoDetail?> = _detail.asStateFlow()

    private val _prevPhotoId = MutableStateFlow<Long?>(null)
    val prevPhotoId: StateFlow<Long?> = _prevPhotoId.asStateFlow()

    private val _nextPhotoId = MutableStateFlow<Long?>(null)
    val nextPhotoId: StateFlow<Long?> = _nextPhotoId.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(
        PermissionChecker.readSnapshot(container.appContext).hasMediaLocation,
    )
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    init {
        loadPhoto(initialPhotoId)
    }

    fun loadPhoto(photoId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val allIds = activePhotoIds ?: container.database.photoDao().getAllPhotoIdsDesc()
            val idx = allIds.indexOf(photoId)
            _prevPhotoId.value = if (idx > 0) allIds[idx - 1] else null
            _nextPhotoId.value = if (idx in 0 until allIds.lastIndex) allIds[idx + 1] else null

            if (photoId < 0L) {
                val video = container.mediaStoreRepository.queryVideoByMediaStoreId(-photoId)
                if (video == null) {
                    _detail.value = null
                    return@launch
                }
                _detail.value = PhotoDetail(
                    id = photoId,
                    uri = video.uri.toString(),
                    dateTaken = video.dateTakenMillis,
                    placeName = video.folderName,
                    city = video.displayName.ifBlank { null },
                    people = emptyList(),
                    mimeType = video.mimeType,
                    durationMillis = video.durationMillis,
                    isVideo = true,
                )
                return@launch
            }

            val photo = container.database.photoDao().getById(photoId)
            if (photo == null) {
                _detail.value = null
                return@launch
            }
            val groups = container.database.faceDao().getGroupsForPhoto(photoId)
            _detail.value = PhotoDetail(
                id = photo.id,
                uri = photo.uri,
                dateTaken = photo.dateTaken,
                placeName = photo.placeName,
                city = photo.city,
                people = groups.map { PersonTag(it.id, it.name) },
                mimeType = photo.mimeType,
            )
        }
    }

    fun deletePhotoFromIndex(photoId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            activePhotoIds = activePhotoIds?.filterNot { it == photoId }
            if (photoId >= 0L) {
                container.database.photoDao().deleteById(photoId)
                container.database.faceDao().deleteEmptyGroups()
            }
            withContext(Dispatchers.Main) {
                onDeleted()
            }
        }
    }
}

data class PeopleUiState(
    val groups: List<FaceGroupSummary> = emptyList(),
    val selectedPersonGroupId: Long? = null,
    val selectedPersonFaces: List<FaceItem> = emptyList(),
    val selectedGroupFaces: List<FaceItem> = emptyList(),
    val activeSplitGroup: FaceGroupSummary? = null,
) {
    val selectedPersonGroup: FaceGroupSummary?
        get() = selectedPersonGroupId?.let { id -> groups.firstOrNull { it.id == id } }
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PeopleViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _selectedPersonGroupId = MutableStateFlow<Long?>(null)
    private val _selectedGroupFaces = MutableStateFlow<List<FaceItem>>(emptyList())
    private val _activeSplitGroup = MutableStateFlow<FaceGroupSummary?>(null)

    private val selectedPersonFacesFlow = _selectedPersonGroupId.flatMapLatest { groupId ->
        if (groupId == null) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            container.database.faceDao().observeFacesInGroup(groupId).map { rows ->
                rows.map { FaceItem(it.faceId, it.photoId, it.photoUri, it.bbox) }
            }
        }
    }

    val state: StateFlow<PeopleUiState> = combine(
        container.database.faceDao().observeGroupSummaries(),
        _selectedPersonGroupId,
        selectedPersonFacesFlow,
        _selectedGroupFaces,
        _activeSplitGroup,
    ) { rows, selectedPersonId, personFaces, splitFaces, splitGroup ->
        val mappedGroups = rows.map {
            FaceGroupSummary(
                id = it.id,
                name = it.name,
                photoCount = it.faceCount,
                samplePhotoUri = it.samplePhotoUri,
                sampleFaceBbox = it.sampleFaceBbox,
            )
        }
        val validSelectedId = selectedPersonId?.takeIf { id -> mappedGroups.any { it.id == id } }
        PeopleUiState(
            groups = mappedGroups,
            selectedPersonGroupId = validSelectedId,
            selectedPersonFaces = if (validSelectedId != null) personFaces else emptyList(),
            selectedGroupFaces = splitFaces,
            activeSplitGroup = splitGroup,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PeopleUiState(),
    )

    fun openPersonGroup(groupId: Long) {
        _selectedPersonGroupId.value = groupId
    }

    fun closePersonGroup() {
        _selectedPersonGroupId.value = null
    }

    fun renameGroup(groupId: Long, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleaned = newName.trim().ifEmpty { null }
            container.database.faceDao().renameGroup(groupId, cleaned)
        }
    }

    fun mergeGroups(sourceGroupId: Long, targetGroupId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            container.database.faceDao().mergeGroups(sourceGroupId, targetGroupId)
            if (_selectedPersonGroupId.value == sourceGroupId) {
                _selectedPersonGroupId.value = targetGroupId
            }
        }
    }

    fun openSplitDialog(group: FaceGroupSummary) {
        _activeSplitGroup.value = group
        viewModelScope.launch(Dispatchers.IO) {
            val rows = container.database.faceDao().getFacesInGroup(group.id)
            _selectedGroupFaces.value = rows.map {
                FaceItem(it.faceId, it.photoId, it.photoUri, it.bbox)
            }
        }
    }

    fun dismissSplitDialog() {
        _activeSplitGroup.value = null
        _selectedGroupFaces.value = emptyList()
    }

    fun splitFaceOut(faceId: Long) {
        val currentGroup = _activeSplitGroup.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            container.database.faceDao().splitFaceOut(faceId, System.currentTimeMillis())
            val remaining = container.database.faceDao().getFacesInGroup(currentGroup.id)
            _selectedGroupFaces.value = remaining.map {
                FaceItem(it.faceId, it.photoId, it.photoUri, it.bbox)
            }
            if (remaining.isEmpty()) {
                _activeSplitGroup.value = null
            }
        }
    }

    fun deleteAllFaceData() {
        viewModelScope.launch(Dispatchers.IO) {
            container.database.faceDao().clearAllFaceData()
            _selectedPersonGroupId.value = null
            _activeSplitGroup.value = null
            _selectedGroupFaces.value = emptyList()
        }
    }
}

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isDemoMode: Boolean = false,
    val assets: AssetAvailability = AssetAvailability(false, false, false, false, false, false),
    val perf: PerfSnapshot = PerfSnapshot(),
    val lastScanAt: Long = 0L,
    val debugVisible: Boolean = false,
)

class SettingsViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _debugVisible = MutableStateFlow(false)

    val state: StateFlow<SettingsUiState> = combine(
        container.settingsStore.settingsFlow,
        container.perfMetrics.snapshot,
        container.database.indexStateDao().observeState(),
        _debugVisible,
    ) { settings, perf, indexState, debug ->
        SettingsUiState(
            settings = settings,
            isDemoMode = container.isDemoMode,
            assets = container.assetLoader.availability,
            perf = perf,
            lastScanAt = indexState?.lastScanAt ?: 0L,
            debugVisible = debug,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SettingsUiState(
            isDemoMode = container.isDemoMode,
            assets = container.assetLoader.availability,
        ),
    )

    fun setChargingOnly(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsStore.setChargingOnlyIndexing(enabled)
            if (!container.settingsStore.current().indexingPaused) {
                container.indexingScheduler.schedulePeriodic(enabled)
            }
        }
    }

    fun setCompanionVoiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsStore.setCompanionVoiceEnabled(enabled)
            if (!enabled) {
                container.voiceLinePlayer.stopCurrent()
            }
        }
    }

    fun setUserDisplayName(name: String) {
        viewModelScope.launch {
            container.settingsStore.setUserDisplayName(name)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            container.settingsStore.setThemeMode(mode)
        }
    }

    fun setAutoSendVoice(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsStore.setAutoSendVoice(enabled)
        }
    }

    fun triggerReindex() {
        viewModelScope.launch(Dispatchers.IO) {
            container.indexingScheduler.cancelActiveIndexing()
            container.database.faceDao().clearAllFaceData()
            container.database.photoDao().deleteAll()
            container.database.indexStateDao().clear()
            container.settingsStore.setIndexingPaused(false)
            val charging = container.settingsStore.current().chargingOnlyIndexing
            container.indexingScheduler.schedulePeriodic(charging)
            container.indexingScheduler.triggerImmediateScan(
                chargingOnly = false,
                ignorePause = true,
                replaceExisting = true,
            )
        }
    }

    fun deleteAllLocalData() {
        viewModelScope.launch(Dispatchers.IO) {
            container.indexingScheduler.cancelActiveIndexing()
            container.database.albumDao().clearAll()
            container.database.faceDao().clearAllFaceData()
            container.database.photoDao().deleteAll()
            container.database.indexStateDao().clear()
            container.perfMetrics.reset()
        }
    }

    fun toggleDebugPanel() {
        _debugVisible.update { !it }
    }
}
