package com.picaphoto.domain

import com.picaphoto.ml.EmbeddingCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FaceClustererTest {

    private val clusterer = FaceClusterer(eps = 0.25f, minPts = 2)

    private fun unitVec(hotIndex: Int, jitter: Float = 0f, dim: Int = 32): ByteArray {
        val v = FloatArray(dim)
        v[hotIndex] = 1f
        v[(hotIndex + 1) % dim] = jitter
        return EmbeddingCodec.quantizeToInt8(v)
    }

    @Test
    fun separatesDistinctClustersAndMarksOutlierAsNoise() {
        val inputs = listOf(
            FaceVectorInput(1L, unitVec(0, 0.02f)),
            FaceVectorInput(2L, unitVec(0, 0.05f)),
            FaceVectorInput(3L, unitVec(0, -0.03f)),
            FaceVectorInput(4L, unitVec(10, 0.01f)),
            FaceVectorInput(5L, unitVec(10, -0.02f)),
            FaceVectorInput(6L, unitVec(25, 0.0f)), // isolated outlier
        )

        val result = clusterer.cluster(inputs)

        assertEquals(result[1L], result[2L])
        assertEquals(result[1L], result[3L])
        assertEquals(result[4L], result[5L])
        assertNotEquals(result[1L], result[4L])
        assertEquals(FaceClusterer.NOISE, result[6L])
    }

    @Test
    fun handlesEmptyInputGracefully() {
        assertEquals(emptyMap<Long, Int>(), clusterer.cluster(emptyList()))
    }
}
