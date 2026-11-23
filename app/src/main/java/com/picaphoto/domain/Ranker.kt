package com.picaphoto.domain

import com.picaphoto.data.FaceDao
import com.picaphoto.data.PerfMetrics
import com.picaphoto.data.PhotoDao
import com.picaphoto.data.PhotoVectorRow
import com.picaphoto.ml.EmbeddingCodec
import com.picaphoto.ml.TextEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

/**
 * Applies structured Room filters first, then packs candidate int8 embeddings into a
 * flat contiguous matrix in RAM and scores by cosine similarity.
 */
class Ranker(
    private val photoDao: PhotoDao,
    private val faceDao: FaceDao,
    private val textEncoder: TextEncoder,
    private val perfMetrics: PerfMetrics,
) {
    suspend fun search(
        parsedQuery: ParsedQuery,
        limit: Int = 100,
    ): List<PhotoResult> = withContext(Dispatchers.Default) {
        val startNanos = System.nanoTime()

        val placeLike = parsedQuery.placeQuery
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.lowercase()
            ?.let { "%$it%" }

        val candidates: List<PhotoVectorRow> = if (parsedQuery.personNames.isNotEmpty()) {
            val lowerNames = parsedQuery.personNames.map { it.lowercase() }
            val groupIds = faceDao.findGroupIdsByNames(lowerNames)
            if (groupIds.isEmpty()) {
                perfMetrics.recordSearchNanos(System.nanoTime() - startNanos)
                return@withContext emptyList()
            }
            photoDao.queryCandidatesWithPeople(
                groupIds = groupIds,
                startMillis = parsedQuery.dateRange?.startMillis,
                endMillis = parsedQuery.dateRange?.endMillis,
                placeLike = placeLike,
            )
        } else {
            photoDao.queryCandidates(
                startMillis = parsedQuery.dateRange?.startMillis,
                endMillis = parsedQuery.dateRange?.endMillis,
                placeLike = placeLike,
            )
        }

        if (candidates.isEmpty()) {
            perfMetrics.recordSearchNanos(System.nanoTime() - startNanos)
            return@withContext emptyList()
        }

        // Metadata-only query (e.g., "yesterday" or "with Ana"): preserve chronological order
        if (parsedQuery.visualDescription.isBlank()) {
            val ordered = candidates.take(limit).map { row ->
                PhotoResult(
                    id = row.id,
                    uri = row.uri,
                    dateTaken = row.dateTaken,
                    placeName = row.placeName,
                    city = row.city,
                    score = 1.0f,
                )
            }
            perfMetrics.recordSearchNanos(System.nanoTime() - startNanos)
            return@withContext ordered
        }

        val queryVec = textEncoder.encode(parsedQuery.visualDescription)
        val ranked = scoreCandidates(
            candidates = candidates,
            queryVector = queryVec,
            limit = limit,
            minScore = DEFAULT_MIN_VISUAL_SIMILARITY,
        )
        perfMetrics.recordSearchNanos(System.nanoTime() - startNanos)
        ranked
    }

    companion object {
        const val DEFAULT_MIN_VISUAL_SIMILARITY: Float = 0.20f

        /**
         * Pure in-memory scoring over a flat contiguous int8 matrix.
         * Separately testable and fast enough for <= 1s median on 10,000 photos.
         */
        fun scoreCandidates(
            candidates: List<PhotoVectorRow>,
            queryVector: FloatArray,
            limit: Int = 100,
            dim: Int = EmbeddingCodec.IMAGE_EMBEDDING_DIM,
            minScore: Float = -1f,
        ): List<PhotoResult> {
            val n = candidates.size
            if (n == 0) return emptyList()
            val normQuery = EmbeddingCodec.l2Normalize(queryVector)
            val effectiveDim = minOf(dim, normQuery.size)

            // Pack int8 embeddings into a contiguous matrix for cache-friendly scanning
            val matrix = ByteArray(n * effectiveDim)
            for (rowIdx in 0 until n) {
                val emb = candidates[rowIdx].embedding
                val copyLen = minOf(emb.size, effectiveDim)
                System.arraycopy(emb, 0, matrix, rowIdx * effectiveDim, copyLen)
            }

            val scores = FloatArray(n)
            for (rowIdx in 0 until n) {
                val base = rowIdx * effectiveDim
                var dot = 0f
                var rowSq = 0f
                for (d in 0 until effectiveDim) {
                    val v = matrix[base + d].toFloat()
                    dot += v * normQuery[d]
                    rowSq += v * v
                }
                val denom = sqrt(rowSq)
                scores[rowIdx] = if (denom > 1e-6f) dot / denom else -1f
            }

            val indices = Array(n) { it }
            indices.sortWith(
                compareByDescending<Int> { scores[it] }
                    .thenByDescending { candidates[it].dateTaken },
            )

            val results = ArrayList<PhotoResult>(minOf(limit, n))
            for (i in 0 until n) {
                if (results.size >= limit) break
                val idx = indices[i]
                val score = scores[idx]
                if (score < minScore) break
                val row = candidates[idx]
                results += PhotoResult(
                    id = row.id,
                    uri = row.uri,
                    dateTaken = row.dateTaken,
                    placeName = row.placeName,
                    city = row.city,
                    score = score,
                )
            }
            return results
        }
    }
}
