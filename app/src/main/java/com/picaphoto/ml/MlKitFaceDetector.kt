package com.picaphoto.ml

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Bundled on-device ML Kit Face Detection wrapper (no Play Services runtime downloads).
 */
class MlKitFaceDetector : FaceDetectorEngine {

    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setMinFaceSize(0.12f)
        .build()

    private val detector: FaceDetector = FaceDetection.getClient(options)

    override suspend fun detect(bitmap: Bitmap): List<DetectedFace> = withContext(Dispatchers.Default) {
        val input = InputImage.fromBitmap(bitmap, 0)
        suspendCancellableCoroutine { cont ->
            detector.process(input)
                .addOnSuccessListener { faces ->
                    val mapped = faces.mapNotNull { face ->
                        val box = face.boundingBox
                        val left = box.left.coerceIn(0, bitmap.width - 1)
                        val top = box.top.coerceIn(0, bitmap.height - 1)
                        val right = box.right.coerceIn(left + 1, bitmap.width)
                        val bottom = box.bottom.coerceIn(top + 1, bitmap.height)
                        if (right - left >= 16 && bottom - top >= 16) {
                            DetectedFace(left, top, right, bottom)
                        } else {
                            null
                        }
                    }
                    if (cont.isActive) cont.resume(mapped)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyList())
                }
        }
    }

    override fun close() {
        runCatching { detector.close() }
    }
}
