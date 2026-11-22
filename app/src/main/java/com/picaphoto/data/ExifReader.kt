package com.picaphoto.data

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class ExifMetadata(
    val dateTakenMillis: Long?,
    val lat: Double?,
    val lng: Double?,
)

class ExifReader(private val context: Context) {

    /**
     * Reads EXIF date and GPS coordinates.
     * Uses MediaStore.setRequireOriginal() when ACCESS_MEDIA_LOCATION is granted to read unredacted GPS.
     */
    suspend fun read(uri: Uri, hasMediaLocationPermission: Boolean): ExifMetadata =
        withContext(Dispatchers.IO) {
            val targetUri = if (hasMediaLocationPermission) {
                try {
                    MediaStore.setRequireOriginal(uri)
                } catch (_: UnsupportedOperationException) {
                    uri
                } catch (_: SecurityException) {
                    uri
                }
            } else {
                uri
            }

            try {
                context.contentResolver.openInputStream(targetUri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    val dateMillis = parseExifDate(
                        exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                            ?: exif.getAttribute(ExifInterface.TAG_DATETIME),
                    )
                    val latLong = if (hasMediaLocationPermission) exif.latLong else null
                    ExifMetadata(
                        dateTakenMillis = dateMillis,
                        lat = latLong?.getOrNull(0),
                        lng = latLong?.getOrNull(1),
                    )
                } ?: ExifMetadata(null, null, null)
            } catch (_: Throwable) {
                // Retry without setRequireOriginal if original stream is unavailable
                if (targetUri != uri) {
                    readFallbackDateOnly(uri)
                } else {
                    ExifMetadata(null, null, null)
                }
            }
        }

    private fun readFallbackDateOnly(uri: Uri): ExifMetadata = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            val dateMillis = parseExifDate(
                exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME),
            )
            ExifMetadata(dateTakenMillis = dateMillis, lat = null, lng = null)
        } ?: ExifMetadata(null, null, null)
    } catch (_: Throwable) {
        ExifMetadata(null, null, null)
    }

    private fun parseExifDate(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val format = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }
        return runCatching { format.parse(raw)?.time }.getOrNull()
    }
}
