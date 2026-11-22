package com.picaphoto.domain

import com.picaphoto.ml.EmbeddingCodec

data class FaceVectorInput(
    val faceId: Long,
    val embedding: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FaceVectorInput) return false
        return faceId == other.faceId && embedding.contentEquals(other.embedding)
    }

    override fun hashCode(): Int = 31 * faceId.hashCode() + embedding.contentHashCode()
}

/**
 * On-device DBSCAN clustering over cosine distance of normalized face embeddings.
 * Performs grouping only (no identity recognition); all names are user-assigned.
 */
class FaceClusterer(
    private val eps: Float = 0.42f,
    private val minPts: Int = 2,
) {
    companion object {
        const val NOISE = -1
    }

    /**
     * Returns a map of faceId -> clusterId (0, 1, 2, ...) or [NOISE] (-1) for unclustered outliers.
     */
    fun cluster(faces: List<FaceVectorInput>): Map<Long, Int> {
        if (faces.isEmpty()) return emptyMap()
        val n = faces.size
        val vectors = Array(n) { i -> EmbeddingCodec.dequantizeToFloat(faces[i].embedding) }
        val labels = IntArray(n) { UNVISITED }
        var clusterId = 0

        for (i in 0 until n) {
            if (labels[i] != UNVISITED) continue
            val neighbors = regionQuery(vectors, i)
            if (neighbors.size < minPts) {
                labels[i] = NOISE
                continue
            }

            labels[i] = clusterId
            val queue = ArrayDeque<Int>(neighbors)
            val inQueue = BooleanArray(n)
            for (idx in neighbors) inQueue[idx] = true

            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                if (labels[current] == NOISE) {
                    labels[current] = clusterId
                }
                if (labels[current] != UNVISITED) continue

                labels[current] = clusterId
                val currentNeighbors = regionQuery(vectors, current)
                if (currentNeighbors.size >= minPts) {
                    for (nb in currentNeighbors) {
                        if (!inQueue[nb] && (labels[nb] == UNVISITED || labels[nb] == NOISE)) {
                            inQueue[nb] = true
                            queue.addLast(nb)
                        }
                    }
                }
            }
            clusterId++
        }

        val result = LinkedHashMap<Long, Int>(n)
        for (i in 0 until n) {
            result[faces[i].faceId] = labels[i]
        }
        return result
    }

    private fun regionQuery(vectors: Array<FloatArray>, targetIdx: Int): List<Int> {
        val target = vectors[targetIdx]
        val neighbors = mutableListOf<Int>()
        for (i in vectors.indices) {
            if (cosineDistance(target, vectors[i]) <= eps) {
                neighbors += i
            }
        }
        return neighbors
    }

    internal fun cosineDistance(a: FloatArray, b: FloatArray): Float {
        val len = minOf(a.size, b.size)
        if (len == 0) return 1f
        var dot = 0f
        for (i in 0 until len) {
            dot += a[i] * b[i]
        }
        return (1f - dot.coerceIn(-1f, 1f)).coerceIn(0f, 2f)
    }

    private object Sentinel {
        const val UNVISITED = -2
    }

    private val UNVISITED = Sentinel.UNVISITED
}
