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
import com.picaphoto.ui.viewmodel.PeopleUiState
import com.picaphoto.ui.viewmodel.SearchUiState
import com.picaphoto.ui.viewmodel.SettingsUiState

/** Fake data exclusively for @Preview composables so designers can review screens in Android Studio. */
object PreviewFixtures {
    val samplePermissions = PermissionSnapshot(
        photoAccess = PhotoAccessLevel.FULL,
        hasMediaLocation = true,
        hasRecordAudio = true,
    )

    val sampleResults = listOf(
        PhotoResult(1L, "", 1742000000000L, "Boracay, Aklan", "Boracay", 0.91f),
        PhotoResult(2L, "", 1741500000000L, "Cebu City, Cebu", "Cebu City", 0.87f),
        PhotoResult(3L, "", 1741000000000L, "Baguio, Benguet", "Baguio", 0.81f),
        PhotoResult(4L, "", 1740500000000L, "Tagaytay, Cavite", "Tagaytay", 0.78f),
    )

    val sampleSearchState = SearchUiState(
        query = "sunset at the beach with Ana",
        results = sampleResults,
        hasSearched = true,
        indexedPhotoCount = 420,
        voiceTranscript = "sunset at the beach with Ana",
        companionExpression = CompanionExpression.HAPPY,
        companionBubble = "Here are 4 photos I found with Ana in Boracay.",
        mouthOpen = 0.25f,
        isDemoMode = true,
        permissions = samplePermissions,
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
        placeName = "Boracay, Aklan",
        city = "Boracay",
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
        isDemoMode = true,
        assets = AssetAvailability(false, false, false, false, false, false),
        perf = PerfSnapshot(
            lastSearchMs = 24.5,
            lastIndexPhotoMs = 188.2,
            indexingPhotosPerSec = 5.3,
            lastTranscriptDelayMs = 62.0,
            lastVoiceLineDelayMs = 14.1,
        ),
        debugVisible = true,
    )
}
