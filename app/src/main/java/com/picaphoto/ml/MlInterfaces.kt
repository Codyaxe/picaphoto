package com.picaphoto.ml

import android.graphics.Bitmap
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class DetectedFace(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    fun toBboxString(): String = "$left,$top,$right,$bottom"

    companion object {
        fun fromBboxString(raw: String): DetectedFace? {
            val parts = raw.split(",")
            if (parts.size != 4) return null
            val l = parts[0].toIntOrNull() ?: return null
            val t = parts[1].toIntOrNull() ?: return null
            val r = parts[2].toIntOrNull() ?: return null
            val b = parts[3].toIntOrNull() ?: return null
            return DetectedFace(l, t, r, b)
        }
    }
}

interface ImageEncoder {
    val embeddingDim: Int
    val isFallback: Boolean
    suspend fun encode(bitmap: Bitmap): ByteArray
    fun close()
}

interface TextEncoder {
    val embeddingDim: Int
    val isFallback: Boolean
    suspend fun encode(text: String): FloatArray
    fun close()
}

interface FaceEmbedder {
    val embeddingDim: Int
    val isFallback: Boolean
    suspend fun embed(faceBitmap: Bitmap): ByteArray
    fun close()
}

interface FaceDetectorEngine {
    suspend fun detect(bitmap: Bitmap): List<DetectedFace>
    fun close()
}

object EmbeddingCodec {
    const val IMAGE_EMBEDDING_DIM = 512
    const val FACE_EMBEDDING_DIM = 192

    fun l2Normalize(vector: FloatArray): FloatArray {
        var sumSq = 0.0
        for (v in vector) sumSq += v.toDouble() * v.toDouble()
        val norm = sqrt(sumSq).toFloat()
        if (norm <= 1e-8f) return FloatArray(vector.size)
        return FloatArray(vector.size) { i -> vector[i] / norm }
    }

    /** Quantizes an L2-normalized float vector [-1, 1] into int8 [-127, 127]. */
    fun quantizeToInt8(vector: FloatArray): ByteArray {
        val norm = l2Normalize(vector)
        return ByteArray(norm.size) { i ->
            (norm[i] * 127f).roundToInt().coerceIn(-127, 127).toByte()
        }
    }

    fun dequantizeToFloat(bytes: ByteArray): FloatArray {
        val raw = FloatArray(bytes.size) { i -> bytes[i].toFloat() / 127f }
        return l2Normalize(raw)
    }
}
