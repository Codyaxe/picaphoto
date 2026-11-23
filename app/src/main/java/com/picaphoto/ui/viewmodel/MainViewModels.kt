package com.picaphoto.ui.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import com.picaphoto.AppContainer
import com.picaphoto.R
import com.picaphoto.data.AppSettings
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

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

        return PermissionSnapshot(
            photoAccess = photoAccess,
            hasMediaLocation = hasLocation,
            hasRecordAudio = hasMic,
        )
    }

    fun photoPermissionsToRequest(): Array<String> = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
        )
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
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
    private var searchJob: Job? = null
    private var voiceEnabled: Boolean = true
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
                3 -> 5
                else -> 4
            }
            it.copy(resultGridColumns = next)
        }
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
                val knownPeople = withContext(Dispatchers.IO) {
                    container.database.faceDao().getAllNamedPeople()
                }
                val parsed = container.queryParser.parse(
                    rawQuery = raw,
                    knownPeople = knownPeople,
                    knownPlaces = container.geocoder.cityNames,
                    placeFilterEnabled = _state.value.permissions.hasMediaLocation,
                )
                val results = container.ranker.search(parsed)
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

    fun startPushToTalk() {
        refreshPermissions()
        if (!_state.value.permissions.hasRecordAudio) {
            applyCompanionReply(container.companionLogic.micDenied(), speak = true)
            return
        }
        if (_state.value.isListening) return

        voiceJob?.cancel()
        val listenReply = container.companionLogic.listening()
        applyCompanionReply(listenReply, speak = false)
        _state.update { it.copy(isListening = true) }

        voiceJob = viewModelScope.launch {
            val engine = container.speechRecognizerEngine
            val ready = engine.ensureReady()
            if (!ready) {
                container.audioRecorder.recordStream { _, _ -> }
                return@launch
            }
            engine.resetSession()
            container.audioRecorder.recordStream { bytes, len ->
                val partial = engine.acceptAudio(bytes, len)
                if (!partial.isNullOrBlank()) {
                    _state.update { it.copy(voiceTranscript = partial, query = partial) }
                }
            }
        }
    }

    fun stopPushToTalk() {
        if (!_state.value.isListening) return
        val stopNanos = System.nanoTime()
        container.audioRecorder.stop()
        voiceJob?.cancel()
        voiceJob = null

        viewModelScope.launch {
            val transcript = withContext(Dispatchers.Default) {
                container.speechRecognizerEngine.finishSession()
            }
            container.perfMetrics.recordTranscriptDelayNanos(System.nanoTime() - stopNanos)
            _state.update { it.copy(isListening = false) }

            if (transcript.isNotBlank()) {
                _state.update {
                    it.copy(
                        query = transcript,
                        voiceTranscript = transcript,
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
        container.audioRecorder.stop()
        voiceJob?.cancel()
        voiceJob = null
        runCatching { container.speechRecognizerEngine.resetSession() }
        val greet = container.companionLogic.greet()
        _state.update {
            it.copy(
                isListening = false,
                companionExpression = greet.expression,
                companionBubble = greet.bubbleText,
            )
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

data class PhotoYearSection(
    val label: String,
    val photos: List<PhotoResult>,
)

data class AlbumSummary(
    val id: String,
    val name: String,
    val coverUri: String,
    val photos: List<PhotoResult>,
)

data class PhotosUiState(
    val category: PhotoCategoryFilter = PhotoCategoryFilter.ALL,
    val sortNewestFirst: Boolean = true,
    val onlyWithPlace: Boolean = false,
    val gridColumns: Int = 4,
    val sections: List<PhotoYearSection> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val selectedAlbumId: String? = null,
    val totalCount: Int = 0,
    val hasMediaLocation: Boolean = false,
)

class PhotosViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _category = MutableStateFlow(PhotoCategoryFilter.ALL)
    private val _sortNewestFirst = MutableStateFlow(true)
    private val _onlyWithPlace = MutableStateFlow(false)
    private val _gridColumns = MutableStateFlow(4)
    private val _selectedAlbumId = MutableStateFlow<String?>(null)
    private val _hasLocation = MutableStateFlow(
        PermissionChecker.readSnapshot(container.appContext).hasMediaLocation,
    )

    val state: StateFlow<PhotosUiState> = combine(
        container.database.photoDao().observeAllPhotos(),
        _category,
        _sortNewestFirst,
        _onlyWithPlace,
        _gridColumns,
    ) { entities, category, newestFirst, onlyWithPlace, columns ->
        val hasLocation = _hasLocation.value
        val filtered = entities.filter { photo ->
            val matchesPlaceFilter = !onlyWithPlace || (hasLocation && !photo.city.isNullOrBlank())
            val matchesCategory = when (category) {
                PhotoCategoryFilter.PLACES -> hasLocation && (!photo.city.isNullOrBlank() || !photo.placeName.isNullOrBlank())
                PhotoCategoryFilter.GIFS -> photo.uri.endsWith(".gif", ignoreCase = true)
                else -> true
            }
            matchesPlaceFilter && matchesCategory
        }

        val sorted = if (newestFirst) {
            filtered.sortedByDescending { it.dateTaken }
        } else {
            filtered.sortedBy { it.dateTaken }
        }

        val zone = ZoneId.systemDefault()
        val unknownLabel = container.appContext.getString(R.string.photos_unknown_year)
        val grouped = sorted.groupBy { photo ->
            if (photo.dateTaken > 0L) {
                Instant.ofEpochMilli(photo.dateTaken).atZone(zone).year.toString()
            } else {
                unknownLabel
            }
        }

        val sections = grouped.map { (yearLabel, list) ->
            PhotoYearSection(
                label = yearLabel,
                photos = list.map {
                    PhotoResult(
                        id = it.id,
                        uri = it.uri,
                        dateTaken = it.dateTaken,
                        placeName = it.placeName,
                        city = it.city,
                        score = 1f,
                    )
                },
            )
        }

        val albumBuckets = sorted.groupBy { photo ->
            when {
                hasLocation && !photo.city.isNullOrBlank() -> photo.city
                photo.dateTaken > 0L -> Instant.ofEpochMilli(photo.dateTaken).atZone(zone).year.toString()
                else -> unknownLabel
            }
        }
        val albums = albumBuckets.map { (name, list) ->
            val mapped = list.map {
                PhotoResult(
                    id = it.id,
                    uri = it.uri,
                    dateTaken = it.dateTaken,
                    placeName = it.placeName,
                    city = it.city,
                    score = 1f,
                )
            }
            AlbumSummary(
                id = name,
                name = name,
                coverUri = mapped.firstOrNull()?.uri.orEmpty(),
                photos = mapped,
            )
        }

        PhotosUiState(
            category = category,
            sortNewestFirst = newestFirst,
            onlyWithPlace = onlyWithPlace,
            gridColumns = columns,
            sections = sections,
            albums = albums,
            totalCount = sorted.size,
            hasMediaLocation = hasLocation,
        )
    }.combine(_selectedAlbumId) { ui, albumId ->
        ui.copy(selectedAlbumId = albumId)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PhotosUiState(),
    )

    fun refreshPermissions() {
        _hasLocation.value = PermissionChecker.readSnapshot(container.appContext).hasMediaLocation
    }

    fun setCategory(category: PhotoCategoryFilter) {
        _category.value = category
        _selectedAlbumId.value = null
    }

    fun selectAlbum(albumId: String?) {
        _selectedAlbumId.value = albumId
    }

    fun toggleSortOrder() {
        _sortNewestFirst.update { !it }
    }

    fun togglePlaceFilter() {
        if (!_hasLocation.value) return
        _onlyWithPlace.update { !it }
    }

    fun cycleGridColumns() {
        _gridColumns.update { cols ->
            when (cols) {
                4 -> 3
                3 -> 5
                else -> 4
            }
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
) : ViewModel() {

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
            val allIds = container.database.photoDao().getAllPhotoIdsDesc()
            val idx = allIds.indexOf(photoId)
            _prevPhotoId.value = if (idx > 0) allIds[idx - 1] else null
            _nextPhotoId.value = if (idx in 0 until allIds.lastIndex) allIds[idx + 1] else null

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
            )
        }
    }

    fun deletePhotoFromIndex(photoId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            container.database.photoDao().deleteById(photoId)
            container.database.faceDao().deleteEmptyGroups()
            withContext(Dispatchers.Main) {
                onDeleted()
            }
        }
    }
}

data class PeopleUiState(
    val groups: List<FaceGroupSummary> = emptyList(),
    val selectedGroupFaces: List<FaceItem> = emptyList(),
    val activeSplitGroup: FaceGroupSummary? = null,
)

class PeopleViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _selectedGroupFaces = MutableStateFlow<List<FaceItem>>(emptyList())
    private val _activeSplitGroup = MutableStateFlow<FaceGroupSummary?>(null)

    val state: StateFlow<PeopleUiState> = combine(
        container.database.faceDao().observeGroupSummaries(),
        _selectedGroupFaces,
        _activeSplitGroup,
    ) { rows, splitFaces, splitGroup ->
        PeopleUiState(
            groups = rows.map {
                FaceGroupSummary(
                    id = it.id,
                    name = it.name,
                    photoCount = it.faceCount,
                    samplePhotoUri = it.samplePhotoUri,
                )
            },
            selectedGroupFaces = splitFaces,
            activeSplitGroup = splitGroup,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = PeopleUiState(),
    )

    fun renameGroup(groupId: Long, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val cleaned = newName.trim().ifEmpty { null }
            container.database.faceDao().renameGroup(groupId, cleaned)
        }
    }

    fun mergeGroups(sourceGroupId: Long, targetGroupId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            container.database.faceDao().mergeGroups(sourceGroupId, targetGroupId)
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
