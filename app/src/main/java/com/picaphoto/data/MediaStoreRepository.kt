package com.picaphoto.data

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

data class DevicePhoto(
    val mediaStoreId: Long,
    val uri: Uri,
    val dateTakenMillis: Long,
    val mimeType: String,
    val folderName: String? = null,
)

data class DeviceVideo(
    val mediaStoreId: Long,
    val uri: Uri,
    val dateTakenMillis: Long,
    val mimeType: String,
    val durationMillis: Long,
    val displayName: String,
    val folderName: String? = null,
)

class MediaStoreRepository(private val context: Context) {

    private val resolver: ContentResolver get() = context.contentResolver

    suspend fun queryAllPhotos(): List<DevicePhoto> = withContext(Dispatchers.IO) {
        val result = mutableListOf<DevicePhoto>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH,
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media.DATE_ADDED} DESC"

        try {
            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val relPathCol = cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val dateTaken = cursor.getLong(dateTakenCol)
                    val dateAddedSec = cursor.getLong(dateAddedCol)
                    val effectiveDate = if (dateTaken > 0L) dateTaken else dateAddedSec * 1000L
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val bucket = if (bucketCol >= 0) cursor.getString(bucketCol)?.trim()?.takeIf(String::isNotBlank) else null
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol)?.trim()?.trim('/') else null
                    val folder = extractDcimFolderName(relPath, bucket)
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    result += DevicePhoto(
                        mediaStoreId = id,
                        uri = uri,
                        dateTakenMillis = effectiveDate,
                        mimeType = mime,
                        folderName = folder,
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        }
        result
    }

    /** Queries MediaStore for GIF image IDs (used to match pre-migration photos as well as new scans). */
    suspend fun queryGifMediaStoreIds(): Set<Long> = withContext(Dispatchers.IO) {
        val ids = HashSet<Long>()
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.MIME_TYPE)
        val selection = "${MediaStore.Images.Media.MIME_TYPE} = ?"
        val args = arrayOf("image/gif")
        try {
            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                args,
                null,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                while (cursor.moveToNext()) {
                    ids += cursor.getLong(idCol)
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptySet()
        }
        ids
    }

    /** Queries MediaStore for device videos ordered newest first. */
    suspend fun queryAllVideos(): List<DeviceVideo> = withContext(Dispatchers.IO) {
        val result = mutableListOf<DeviceVideo>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.RELATIVE_PATH,
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_TAKEN} DESC, ${MediaStore.Video.Media.DATE_ADDED} DESC"

        try {
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_TAKEN)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val relPathCol = cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val dateTaken = cursor.getLong(dateTakenCol)
                    val dateAddedSec = cursor.getLong(dateAddedCol)
                    val effectiveDate = if (dateTaken > 0L) dateTaken else dateAddedSec * 1000L
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                    val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val bucket = if (bucketCol >= 0) cursor.getString(bucketCol)?.trim()?.takeIf(String::isNotBlank) else null
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol)?.trim()?.trim('/') else null
                    val folder = extractDcimFolderName(relPath, bucket)
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    result += DeviceVideo(
                        mediaStoreId = id,
                        uri = uri,
                        dateTakenMillis = effectiveDate,
                        mimeType = mime.ifBlank { "video/mp4" },
                        durationMillis = duration,
                        displayName = displayName,
                        folderName = folder,
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        }
        result
    }

    /** Looks up a single video by MediaStore ID for in-app playback in PhotoViewerScreen. */
    suspend fun queryVideoByMediaStoreId(mediaStoreId: Long): DeviceVideo? = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.RELATIVE_PATH,
        )
        try {
            resolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Video.Media._ID} = ?",
                arrayOf(mediaStoreId.toString()),
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@withContext null
                val dateTakenCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_TAKEN)
                val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val durCol = cursor.getColumnIndex(MediaStore.Video.Media.DURATION)
                val nameCol = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
                val bucketCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val relPathCol = cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)

                val dateTaken = cursor.getLong(dateTakenCol)
                val dateAddedSec = cursor.getLong(dateAddedCol)
                val effectiveDate = if (dateTaken > 0L) dateTaken else dateAddedSec * 1000L
                val mime = cursor.getString(mimeCol).orEmpty()
                val duration = if (durCol >= 0) cursor.getLong(durCol).coerceAtLeast(0L) else 0L
                val displayName = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                val bucket = if (bucketCol >= 0) cursor.getString(bucketCol)?.trim()?.takeIf(String::isNotBlank) else null
                val relPath = if (relPathCol >= 0) cursor.getString(relPathCol)?.trim()?.trim('/') else null
                val folder = extractDcimFolderName(relPath, bucket)
                val uri = ContentUris.withAppendedId(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    mediaStoreId,
                )
                return@withContext DeviceVideo(
                    mediaStoreId = mediaStoreId,
                    uri = uri,
                    dateTakenMillis = effectiveDate,
                    mimeType = mime.ifBlank { "video/mp4" },
                    durationMillis = duration,
                    displayName = displayName,
                    folderName = folder,
                )
            }
        } catch (_: SecurityException) {
            null
        }
        null
    }

    private fun extractDcimFolderName(relativePath: String?, bucketName: String?): String? {
        if (!relativePath.isNullOrBlank()) {
            val parts = relativePath.split('/').filter { it.isNotBlank() }
            if (parts.isNotEmpty()) {
                val dcimIdx = parts.indexOfFirst { it.equals("DCIM", ignoreCase = true) }
                if (dcimIdx >= 0 && dcimIdx + 1 < parts.size) {
                    return parts[dcimIdx + 1]
                }
                return parts.last()
            }
        }
        return bucketName
    }

    /**
     * Decodes a downsampled RGB/ARGB_8888 bitmap bounded by [maxDimension] to keep indexing RAM low.
     * Supports JPEG, PNG, WebP, and HEIC via ImageDecoder (API 29+) with BitmapFactory fallback.
     */
    suspend fun decodeDownsampledBitmap(uri: Uri, maxDimension: Int = 512): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val source = ImageDecoder.createSource(resolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val width = info.size.width
                    val height = info.size.height
                    val longest = maxOf(width, height)
                    if (longest > maxDimension && maxDimension > 0) {
                        val scale = maxDimension.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (width * scale).toInt().coerceAtLeast(1),
                            (height * scale).toInt().coerceAtLeast(1),
                        )
                    }
                }
            } catch (_: Throwable) {
                decodeWithBitmapFactory(uri, maxDimension)
            }
        }

    private fun decodeWithBitmapFactory(uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > maxDimension) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (_: Throwable) {
            null
        }
    }

    /** Emits Unit whenever MediaStore image or video content changes. */
    fun observeGalleryChanges(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        try {
            resolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
            resolver.registerContentObserver(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                true,
                observer,
            )
        } catch (_: SecurityException) {
            close()
            return@callbackFlow
        }
        awaitClose {
            resolver.unregisterContentObserver(observer)
        }
    }
}
