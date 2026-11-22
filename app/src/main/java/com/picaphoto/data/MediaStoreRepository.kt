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

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val dateTaken = cursor.getLong(dateTakenCol)
                    val dateAddedSec = cursor.getLong(dateAddedCol)
                    val effectiveDate = if (dateTaken > 0L) dateTaken else dateAddedSec * 1000L
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id,
                    )
                    result += DevicePhoto(
                        mediaStoreId = id,
                        uri = uri,
                        dateTakenMillis = effectiveDate,
                        mimeType = mime,
                    )
                }
            }
        } catch (_: SecurityException) {
            return@withContext emptyList()
        }
        result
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

    /** Emits Unit whenever MediaStore image content changes. */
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
        } catch (_: SecurityException) {
            close()
            return@callbackFlow
        }
        awaitClose {
            resolver.unregisterContentObserver(observer)
        }
    }
}
