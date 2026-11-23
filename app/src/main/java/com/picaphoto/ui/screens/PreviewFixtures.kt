package com.picaphoto.ui.screens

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
import com.picaphoto.ui.viewmodel.AlbumSummary
import com.picaphoto.ui.viewmodel.ChatMessage
import com.picaphoto.ui.viewmodel.PeopleUiState
import com.picaphoto.ui.viewmodel.PhotoCategoryFilter
import com.picaphoto.ui.viewmodel.PhotoYearSection
import com.picaphoto.ui.viewmodel.PhotosUiState
import com.picaphoto.ui.viewmodel.SearchUiState
import com.picaphoto.ui.viewmodel.SettingsUiState

/** Fake data exclusively for @Preview composables so designers can review all screens in Android Studio. */
object PreviewFixtures {
    val samplePermissions = PermissionSnapshot(
        photoAccess = PhotoAccessLevel.FULL,
        hasMediaLocation = true,
        hasRecordAudio = true,
    )

    val sampleResults = List(19) { idx ->
        PhotoResult(
            id = (idx + 1).toLong(),
            uri = "",
            dateTaken = 1742000000000L - idx * 86_400_000L,
            placeName = "Tokyo, JP",
            city = "Tokyo",
            score = 0.95f - idx * 0.02f,
        )
    }

    val sampleHomeState = SearchUiState(
        query = "",
        results = emptyList(),
        recentPhotos = sampleResults.take(5),
        isChatMode = false,
        companionExpression = CompanionExpression.HAPPY,
        companionBubble = "Hello! I’m Pica, your offline AI Companion.\n\nTell me a memory and I’ll find the photos for you!",
        isDemoMode = false,
        permissions = samplePermissions,
    )

    val sampleChatModeState = SearchUiState(
        query = "",
        isChatMode = true,
        isChatExpanded = false,
        isSearching = true,
        companionExpression = CompanionExpression.IDLE,
        companionBubble = "*rummaging through your albums*",
        chatMessages = listOf(
            ChatMessage.CompanionPrompt("1", "Describe me the image you are looking for and I will search for it"),
            ChatMessage.UserQuery("2", "I am looking for my photo where I was in Japan. UwU"),
        ),
        permissions = samplePermissions,
    )

    val sampleSearchResultsState = SearchUiState(
        query = "",
        results = sampleResults.take(10),
        isChatMode = true,
        isChatExpanded = true,
        hasSearched = true,
        companionExpression = CompanionExpression.HAPPY,
        companionBubble = "Found 10 matching photos!",
        chatMessages = listOf(
            ChatMessage.CompanionPrompt("1", "Describe me the image you are looking for and I will search for it"),
            ChatMessage.UserQuery("2", "I am looking for my photo where I was in Japan. UwU"),
            ChatMessage.PhotoResults("3", sampleResults.take(10)),
        ),
        permissions = samplePermissions,
    )

    val samplePhotosState = PhotosUiState(
        category = PhotoCategoryFilter.ALL,
        sections = listOf(
            PhotoYearSection("2026", sampleResults.take(19)),
            PhotoYearSection("2025", sampleResults.take(8)),
        ),
        totalCount = 27,
        hasMediaLocation = true,
    )

    val sampleAlbumsState = PhotosUiState(
        category = PhotoCategoryFilter.ALBUMS,
        albums = List(8) { idx ->
            AlbumSummary("album_$idx", "Album Name", "", sampleResults.take(4))
        },
        totalCount = 32,
        hasMediaLocation = true,
    )

    val sampleIndexingState = IndexingUiState(
        phase = IndexingPhase.RUNNING,
        indexedCount = 318,
        totalCount = 500,
        photosPerSec = 4.6,
        lastScanAt = 1742000000000L,
        chargingOnly = true,
    )

    val samplePhotoDetail = PhotoDetail(
        id = 1L,
        uri = "",
        dateTaken = 1742000000000L,
        placeName = "Tokyo, JP",
        city = "Tokyo",
        people = listOf(
            PersonTag(1L, "Ana"),
            PersonTag(2L, null),
        ),
    )

    val samplePeopleState = PeopleUiState(
        groups = listOf(
            FaceGroupSummary(1L, "Ana", 24, null),
            FaceGroupSummary(2L, "Ben", 15, null),
            FaceGroupSummary(3L, null, 7, null),
        ),
        selectedGroupFaces = listOf(
            FaceItem(11L, 1L, "", "10,10,90,90"),
            FaceItem(12L, 2L, "", "20,20,100,100"),
        ),
    )

    val sampleSettingsState = SettingsUiState(
        settings = AppSettings(
            onboardingCompleted = true,
            chargingOnlyIndexing = true,
            companionVoiceEnabled = true,
        ),
        isDemoMode = false,
        assets = AssetAvailability(true, true, true, true, true, true),
        perf = PerfSnapshot(
            lastSearchMs = 24.5,
            lastIndexPhotoMs = 188.2,
            indexingPhotosPerSec = 5.3,
            lastTranscriptDelayMs = 62.0,
            lastVoiceLineDelayMs = 14.1,
        ),
        lastScanAt = 1793671920000L,
        debugVisible = false,
    )
}
