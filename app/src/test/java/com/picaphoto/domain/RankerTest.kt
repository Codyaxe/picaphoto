package com.picaphoto.domain

import com.picaphoto.data.PhotoVectorRow
import com.picaphoto.ml.EmbeddingCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RankerTest {

    @Test
    fun ranksHighestCosineSimilarityFirst() {
        val query = FloatArray(EmbeddingCodec.IMAGE_EMBEDDING_DIM)
        query[0] = 1f

        val exact = FloatArray(EmbeddingCodec.IMAGE_EMBEDDING_DIM).apply { this[0] = 1f }
        val partial = FloatArray(EmbeddingCodec.IMAGE_EMBEDDING_DIM).apply {
            this[0] = 0.6f
            this[1] = 0.8f
        }
        val orthogonal = FloatArray(EmbeddingCodec.IMAGE_EMBEDDING_DIM).apply { this[2] = 1f }

        val candidates = listOf(
            PhotoVectorRow(10L, "content://10", 100L, null, null, EmbeddingCodec.quantizeToInt8(orthogonal)),
            PhotoVectorRow(20L, "content://20", 200L, null, null, EmbeddingCodec.quantizeToInt8(partial)),
            PhotoVectorRow(30L, "content://30", 300L, null, null, EmbeddingCodec.quantizeToInt8(exact)),
        )

        val ranked = Ranker.scoreCandidates(candidates, query, limit = 10)
        assertEquals(listOf(30L, 20L, 10L), ranked.map { it.id })
        assertTrue(ranked[0].score > ranked[1].score)
        assertTrue(ranked[1].score > ranked[2].score)
    }

    @Test
    fun scoresTenThousandVectorsWithinLatencyBudget() {
        val dim = EmbeddingCodec.IMAGE_EMBEDDING_DIM
        val query = FloatArray(dim) { i -> if (i % 7 == 0) 1f else 0f }
        val baseEmbedding = EmbeddingCodec.quantizeToInt8(FloatArray(dim) { i -> if (i % 5 == 0) 1f else 0f })

        val candidates = List(10_000) { idx ->
            PhotoVectorRow(
                id = idx.toLong(),
                uri = "content://$idx",
                dateTaken = idx.toLong(),
                placeName = null,
                city = null,
                embedding = baseEmbedding,
            )
        }

        val startNanos = System.nanoTime()
        val ranked = Ranker.scoreCandidates(candidates, query, limit = 50)
        val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0

        assertEquals(50, ranked.size)
        assertTrue("Expected <= 1000 ms for 10k scan, got $elapsedMs ms", elapsedMs <= 1000.0)
    }
}
