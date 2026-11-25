package com.picaphoto.domain

data class DateRange(
    val startMillis: Long,
    val endMillis: Long,
)

data class ParsedQuery(
    val rawQuery: String,
    val visualDescription: String,
    val dateRange: DateRange?,
    val placeQuery: String?,
    val personNames: List<String>,
)

data class PhotoResult(
    val id: Long,
    val uri: String,
    val dateTaken: Long,
    val placeName: String?,
    val city: String?,
    val score: Float,
    val mimeType: String? = null,
    val durationMillis: Long = 0L,
    val isVideo: Boolean = false,
)

data class PhotoDetail(
    val id: Long,
    val uri: String,
    val dateTaken: Long,
    val placeName: String?,
    val city: String?,
    val people: List<PersonTag>,
    val mimeType: String? = null,
    val durationMillis: Long = 0L,
    val isVideo: Boolean = false,
)

data class PersonTag(
    val groupId: Long,
    val name: String?,
)

data class FaceGroupSummary(
    val id: Long,
    val name: String?,
    val photoCount: Int,
    val samplePhotoUri: String?,
    val sampleFaceBbox: String? = null,
)

data class FaceItem(
    val faceId: Long,
    val photoId: Long,
    val photoUri: String,
    val bbox: String,
)

data class PlaceLocation(
    val city: String,
    val placeName: String,
    val countryCode: String,
    val distanceKm: Double,
)

enum class PhotoAccessLevel {
    NONE,
    PARTIAL,
    FULL,
}

data class PermissionSnapshot(
    val photoAccess: PhotoAccessLevel = PhotoAccessLevel.NONE,
    val hasMediaLocation: Boolean = false,
    val hasRecordAudio: Boolean = false,
    val canReadVideos: Boolean = false,
    val hasCamera: Boolean = false,
) {
    val canReadPhotos: Boolean
        get() = photoAccess != PhotoAccessLevel.NONE
}

enum class IndexingPhase {
    IDLE,
    RUNNING,
    PAUSED,
    WAITING_FOR_CHARGER,
}

data class IndexingUiState(
    val phase: IndexingPhase = IndexingPhase.IDLE,
    val indexedCount: Int = 0,
    val totalCount: Int = 0,
    val photosPerSec: Double = 0.0,
    val lastScanAt: Long = 0L,
    val chargingOnly: Boolean = true,
) {
    val progressFraction: Float
        get() = if (totalCount <= 0) 0f else (indexedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
}
