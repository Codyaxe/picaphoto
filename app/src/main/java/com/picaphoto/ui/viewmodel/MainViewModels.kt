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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

data class SearchUiState(
    val query: String = "",
    val results: List<PhotoResult> = emptyList(),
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

    private val _state = MutableStateFlow(
        SearchUiState(
            isDemoMode = container.isDemoMode,
            permissions = PermissionChecker.readSnapshot(container.appContext),
            companionBubble = container.companionLogic.greet().bubbleText,
        ),
    )
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var voiceJob: Job? = null
    private var searchJob: Job? = null
    private var voiceEnabled: Boolean = true
    private var warnedTtsMissing: Boolean = false

    init {
        viewModelScope.launch {
            container.database.photoDao().observePhotoCount().collect { count ->
                _state.update { it.copy(indexedPhotoCount = count) }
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
                companionExpression = greet.expression,
                companionBubble = greet.bubbleText,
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
        if (raw.isEmpty()) return

        searchJob?.cancel()
        val thinkingReply = container.companionLogic.thinking()
        applyCompanionReply(thinkingReply, speak = false)

        searchJob = viewModelScope.launch {
            _state.update { it.copy(isSearching = true, hasSearched = true) }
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
                _state.update {
                    it.copy(
                        results = results,
                        isSearching = false,
                    )
                }

                val reply = if (results.isEmpty()) {
                    container.companionLogic.notFound()
                } else {
                    container.companionLogic.found(
                        count = results.size,
                        personName = parsed.personNames.firstOrNull(),
                        placeName = parsed.placeQuery,
                    )
                }
                applyCompanionReply(reply, speak = true)
            } catch (_: Throwable) {
                _state.update { it.copy(isSearching = false) }
                applyCompanionReply(container.companionLogic.error(), speak = true)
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
                // Demo mode stub engine: allow mic button feedback without crashing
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
    private val photoId: Long,
    private val container: AppContainer,
) : ViewModel() {

    private val _detail = MutableStateFlow<PhotoDetail?>(null)
    val detail: StateFlow<PhotoDetail?> = _detail.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(
        PermissionChecker.readSnapshot(container.appContext).hasMediaLocation,
    )
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val photo = container.database.photoDao().getById(photoId) ?: return@launch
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
    val debugVisible: Boolean = false,
)

class SettingsViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _debugVisible = MutableStateFlow(false)

    val state: StateFlow<SettingsUiState> = combine(
        container.settingsStore.settingsFlow,
        container.perfMetrics.snapshot,
        _debugVisible,
    ) { settings, perf, debug ->
        SettingsUiState(
            settings = settings,
            isDemoMode = container.isDemoMode,
            assets = container.assetLoader.availability,
            perf = perf,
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
