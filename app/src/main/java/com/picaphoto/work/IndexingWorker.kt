package com.picaphoto.work

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.picaphoto.AppContainer
import com.picaphoto.data.FaceEntity
import com.picaphoto.data.FaceGroupEntity
import com.picaphoto.data.IndexStateEntity
import com.picaphoto.data.PhotoEntity
import com.picaphoto.domain.FaceVectorInput
import com.picaphoto.ml.DetectedFace
import com.picaphoto.ml.EmbeddingCodec
import kotlin.math.max

class IndexingWorker(
    appContext: Context,
    params: WorkerParameters,
    private val container: AppContainer,
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_INDEXED = "indexed_count"
        const val KEY_TOTAL = "total_count"
        const val KEY_PHOTOS_PER_SEC = "photos_per_sec"
        const val KEY_FORCE_IGNORE_PAUSE = "force_ignore_pause"
        private const val TARGET_BITMAP_MAX_DIM = 512
    }

    override suspend fun doWork(): Result {
        val settings = container.settingsStore.current()
        val force = inputData.getBoolean(KEY_FORCE_IGNORE_PAUSE, false)
        if (settings.indexingPaused && !force) {
            return Result.success()
        }

        if (!hasAnyPhotoPermission(applicationContext)) {
            return Result.success()
        }

        val hasLocationPermission = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.ACCESS_MEDIA_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

        val photoDao = container.database.photoDao()
        val faceDao = container.database.faceDao()
        val indexStateDao = container.database.indexStateDao()

        val devicePhotos = container.mediaStoreRepository.queryAllPhotos()
        val currentDeviceIds = devicePhotos.map { it.mediaStoreId }.toHashSet()
        val alreadyIndexedIds = photoDao.getAllIndexedMediaStoreIds().toHashSet()

        // Reconcile photos deleted from gallery since last scan
        val deletedIds = alreadyIndexedIds.filter { it !in currentDeviceIds }
        if (deletedIds.isNotEmpty()) {
            deletedIds.chunked(200).forEach { chunk ->
                photoDao.deleteByMediaStoreIds(chunk)
            }
            faceDao.deleteEmptyGroups()
        }

        val totalCount = devicePhotos.size
        // Backfill DCIM/MediaStore folder names & mime types for already-indexed photos upgraded from earlier schemas
        for (dp in devicePhotos) {
            if (dp.mediaStoreId in alreadyIndexedIds) {
                if (!dp.folderName.isNullOrBlank()) {
                    photoDao.backfillFolderName(dp.mediaStoreId, dp.folderName)
                }
                if (dp.mimeType.isNotBlank()) {
                    photoDao.backfillMimeType(dp.mediaStoreId, dp.mimeType)
                }
            }
        }
        val remaining = devicePhotos.filter { it.mediaStoreId !in alreadyIndexedIds }
        var indexedCount = photoDao.countPhotos()

        val now = System.currentTimeMillis()
        indexStateDao.upsert(
            IndexStateEntity(
                lastScanAt = now,
                totalCount = totalCount,
                indexedCount = indexedCount,
            ),
        )

        if (remaining.isEmpty()) {
            setProgress(
                workDataOf(
                    KEY_INDEXED to indexedCount,
                    KEY_TOTAL to totalCount,
                    KEY_PHOTOS_PER_SEC to 0.0,
                ),
            )
            return Result.success()
        }

        val batchSize = settings.indexingBatchSize.coerceIn(4, 32)
        val runStartNanos = System.nanoTime()
        var processedInRun = 0
        var newFacesAdded = false

        for (batch in remaining.chunked(batchSize)) {
            if (isStopped) break
            if (!force && container.settingsStore.current().indexingPaused) break

            for (devicePhoto in batch) {
                if (isStopped) break
                val itemStart = System.nanoTime()

                val bitmap = container.mediaStoreRepository.decodeDownsampledBitmap(
                    uri = devicePhoto.uri,
                    maxDimension = TARGET_BITMAP_MAX_DIM,
                ) ?: continue

                try {
                    val exif = container.exifReader.read(
                        uri = devicePhoto.uri,
                        hasMediaLocationPermission = hasLocationPermission,
                    )
                    val dateTaken = exif.dateTakenMillis ?: devicePhoto.dateTakenMillis
                    val place = if (hasLocationPermission && exif.lat != null && exif.lng != null) {
                        container.geocoder.reverseGeocode(exif.lat, exif.lng)
                    } else {
                        null
                    }

                    val imageEmbedding = container.imageEncoder.encode(bitmap)
                    val detectedFaces = container.faceDetector.detect(bitmap)

                    val photoId = photoDao.insertPhoto(
                        PhotoEntity(
                            mediaStoreId = devicePhoto.mediaStoreId,
                            uri = devicePhoto.uri.toString(),
                            dateTaken = dateTaken,
                            lat = if (hasLocationPermission) exif.lat else null,
                            lng = if (hasLocationPermission) exif.lng else null,
                            placeName = place?.placeName,
                            city = place?.city,
                            folderName = devicePhoto.folderName,
                            mimeType = devicePhoto.mimeType.ifBlank { null },
                            embedding = imageEmbedding,
                            indexedAt = System.currentTimeMillis(),
                        ),
                    )

                    if (detectedFaces.isNotEmpty()) {
                        val faceEntities = encodeFaces(bitmap, photoId, detectedFaces)
                        if (faceEntities.isNotEmpty()) {
                            faceDao.insertFaces(faceEntities)
                            newFacesAdded = true
                        }
                    }

                    indexedCount++
                    processedInRun++
                    val itemElapsed = System.nanoTime() - itemStart
                    val totalElapsedSec = max((System.nanoTime() - runStartNanos) / 1_000_000_000.0, 0.001)
                    val rate = processedInRun / totalElapsedSec
                    container.perfMetrics.recordIndexPhotoNanos(itemElapsed, rate)
                } finally {
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                }
            }

            // Checkpoint after every batch so process death resumes cleanly
            val elapsedSec = max((System.nanoTime() - runStartNanos) / 1_000_000_000.0, 0.001)
            val rate = processedInRun / elapsedSec
            indexStateDao.upsert(
                IndexStateEntity(
                    lastScanAt = System.currentTimeMillis(),
                    totalCount = totalCount,
                    indexedCount = indexedCount.coerceAtMost(totalCount),
                ),
            )
            setProgress(
                workDataOf(
                    KEY_INDEXED to indexedCount.coerceAtMost(totalCount),
                    KEY_TOTAL to totalCount,
                    KEY_PHOTOS_PER_SEC to rate,
                ),
            )
        }

        if (newFacesAdded && !isStopped) {
            clusterUngroupedFaces()
        }

        return Result.success()
    }

    private suspend fun encodeFaces(
        sourceBitmap: Bitmap,
        photoId: Long,
        boxes: List<DetectedFace>,
    ): List<FaceEntity> {
        val entities = ArrayList<FaceEntity>(boxes.size)
        for (box in boxes) {
            val cropW = (box.right - box.left).coerceAtLeast(1)
            val cropH = (box.bottom - box.top).coerceAtLeast(1)
            if (box.left + cropW > sourceBitmap.width || box.top + cropH > sourceBitmap.height) continue
            val crop = runCatching {
                Bitmap.createBitmap(sourceBitmap, box.left, box.top, cropW, cropH)
            }.getOrNull() ?: continue
            try {
                val embedding = container.faceEmbedder.embed(crop)
                entities += FaceEntity(
                    photoId = photoId,
                    embedding = embedding,
                    bbox = box.toBboxString(),
                    groupId = null,
                )
            } finally {
                if (!crop.isRecycled) crop.recycle()
            }
        }
        return entities
    }

    /**
     * Groups unclustered faces via DBSCAN while preserving existing user-named groups.
     */
    private suspend fun clusterUngroupedFaces() {
        val faceDao = container.database.faceDao()
        val allFaces = faceDao.getAllFaces()
        if (allFaces.isEmpty()) return

        val ungrouped = allFaces.filter { it.groupId == null }
        if (ungrouped.isEmpty()) return

        // First try matching ungrouped faces to existing group centroids
        val groupedByGroupId = allFaces.filter { it.groupId != null }.groupBy { it.groupId!! }
        val groupCentroids = groupedByGroupId.mapValues { (_, faces) -> computeCentroid(faces) }
        val stillUngrouped = mutableListOf<FaceEntity>()

        for (face in ungrouped) {
            val vec = EmbeddingCodec.dequantizeToFloat(face.embedding)
            var bestGroupId: Long? = null
            var bestDist = 0.42f
            for ((gid, centroid) in groupCentroids) {
                val dist = container.faceClusterer.cosineDistance(vec, centroid)
                if (dist <= bestDist) {
                    bestDist = dist
                    bestGroupId = gid
                }
            }
            if (bestGroupId != null) {
                faceDao.updateFaceGroup(face.id, bestGroupId)
            } else {
                stillUngrouped += face
            }
        }

        if (stillUngrouped.isEmpty()) return

        // Cluster remaining ungrouped faces with DBSCAN
        val clusters = container.faceClusterer.cluster(
            stillUngrouped.map { FaceVectorInput(it.id, it.embedding) },
        )
        val clusterToGroupId = HashMap<Int, Long>()
        val now = System.currentTimeMillis()
        for (face in stillUngrouped) {
            val cluster = clusters[face.id] ?: -1
            if (cluster >= 0) {
                val groupId = clusterToGroupId.getOrPut(cluster) {
                    faceDao.insertGroup(FaceGroupEntity(name = null, createdAt = now))
                }
                faceDao.updateFaceGroup(face.id, groupId)
            } else {
                // Keep isolated faces discoverable in their own singleton group so users can name/merge them
                val singletonGroup = faceDao.insertGroup(FaceGroupEntity(name = null, createdAt = now))
                faceDao.updateFaceGroup(face.id, singletonGroup)
            }
        }
    }

    private fun computeCentroid(faces: List<FaceEntity>): FloatArray {
        val dim = faces.firstOrNull()?.embedding?.size ?: container.faceEmbedder.embeddingDim
        val sum = FloatArray(dim)
        for (face in faces) {
            val v = EmbeddingCodec.dequantizeToFloat(face.embedding)
            for (i in 0 until minOf(dim, v.size)) {
                sum[i] += v[i]
            }
        }
        return EmbeddingCodec.l2Normalize(sum)
    }

    private fun hasAnyPhotoPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val full = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES,
            ) == PackageManager.PERMISSION_GRANTED
            val partial = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                ) == PackageManager.PERMISSION_GRANTED
            full || partial
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
}
