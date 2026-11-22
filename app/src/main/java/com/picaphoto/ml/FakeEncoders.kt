package com.picaphoto.ml

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Random

/**
 * Deterministic hash-based fallback encoders used automatically when .tflite assets are absent.
 */
class FakeImageEncoder(
    override val embeddingDim: Int = EmbeddingCodec.IMAGE_EMBEDDING_DIM,
) : ImageEncoder {
    override val isFallback: Boolean = true

    override suspend fun encode(bitmap: Bitmap): ByteArray = withContext(Dispatchers.Default) {
        val sampleW = 16
        val sampleH = 16
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, false)
        val pixels = IntArray(sampleW * sampleH)
        try {
            scaled.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
        } finally {
            if (scaled !== bitmap && !scaled.isRecycled) scaled.recycle()
        }

        // Combine coarse RGB histogram statistics with deterministic projection for repeatable demo vectors
        val vec = FloatArray(embeddingDim)
        var hash = 1125899906842597L
        for (i in pixels.indices) {
            val argb = pixels[i]
            val r = ((argb ushr 16) and 0xFF) / 255f - 0.5f
            val g = ((argb ushr 8) and 0xFF) / 255f - 0.5f
            val b = (argb and 0xFF) / 255f - 0.5f
            val base = (i * 3) % embeddingDim
            vec[base] += r
            vec[(base + 1) % embeddingDim] += g
            vec[(base + 2) % embeddingDim] += b
            hash = 31L * hash + argb
        }
        val rng = Random(hash)
        for (i in vec.indices) {
            vec[i] = vec[i] * 0.65f + (rng.nextFloat() * 2f - 1f) * 0.35f
        }
        EmbeddingCodec.quantizeToInt8(vec)
    }

    override fun close() = Unit
}

class FakeTextEncoder(
    override val embeddingDim: Int = EmbeddingCodec.IMAGE_EMBEDDING_DIM,
) : TextEncoder {
    override val isFallback: Boolean = true

    override suspend fun encode(text: String): FloatArray = withContext(Dispatchers.Default) {
        val vec = FloatArray(embeddingDim)
        val tokens = text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotBlank() }

        if (tokens.isEmpty()) {
            val rng = Random(42L)
            for (i in vec.indices) vec[i] = rng.nextFloat() * 2f - 1f
            return@withContext EmbeddingCodec.l2Normalize(vec)
        }

        for (token in tokens) {
            val rng = Random(token.hashCode().toLong() * 2654435761L)
            for (i in vec.indices) {
                vec[i] += rng.nextFloat() * 2f - 1f
            }
        }
        EmbeddingCodec.l2Normalize(vec)
    }

    override fun close() = Unit
}

class FakeFaceEmbedder(
    override val embeddingDim: Int = EmbeddingCodec.FACE_EMBEDDING_DIM,
) : FaceEmbedder {
    override val isFallback: Boolean = true

    override suspend fun embed(faceBitmap: Bitmap): ByteArray = withContext(Dispatchers.Default) {
        val sample = 12
        val scaled = Bitmap.createScaledBitmap(faceBitmap, sample, sample, false)
        val pixels = IntArray(sample * sample)
        try {
            scaled.getPixels(pixels, 0, sample, 0, 0, sample, sample)
        } finally {
            if (scaled !== faceBitmap && !scaled.isRecycled) scaled.recycle()
        }

        val vec = FloatArray(embeddingDim)
        for (i in pixels.indices) {
            val argb = pixels[i]
            val lum = (
                0.299f * ((argb ushr 16) and 0xFF) +
                    0.587f * ((argb ushr 8) and 0xFF) +
                    0.114f * (argb and 0xFF)
                ) / 255f - 0.5f
            vec[i % embeddingDim] += lum
        }
        EmbeddingCodec.quantizeToInt8(vec)
    }

    override fun close() = Unit
}
