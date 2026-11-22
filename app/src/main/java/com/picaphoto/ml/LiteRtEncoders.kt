package com.picaphoto.ml

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.CompatibilityList
import org.tensorflow.lite.gpu.GpuDelegate
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import kotlin.math.roundToInt

/**
 * Helper for creating a LiteRT Interpreter backed by a memory-mapped .tflite asset,
 * attempting GPU delegation first and safely falling back to multi-threaded CPU.
 */
internal class LiteRtSession(modelBuffer: MappedByteBuffer, preferGpu: Boolean = true) {
    val interpreter: Interpreter
    private var gpuDelegate: GpuDelegate? = null
    val mutex = Mutex()

    init {
        var created: Interpreter? = null
        if (preferGpu) {
            try {
                val compatList = CompatibilityList()
                if (compatList.isDelegateSupportedOnThisDevice) {
                    val delegate = GpuDelegate(compatList.bestOptionsForThisDevice)
                    val gpuOpts = Interpreter.Options().apply {
                        addDelegate(delegate)
                    }
                    created = Interpreter(modelBuffer, gpuOpts)
                    gpuDelegate = delegate
                }
            } catch (_: Throwable) {
                gpuDelegate?.close()
                gpuDelegate = null
                created = null
            }
        }
        interpreter = created ?: Interpreter(
            modelBuffer,
            Interpreter.Options().apply {
                setNumThreads(Runtime.getRuntime().availableProcessors().coerceIn(2, 4))
            },
        )
    }

    fun close() {
        runCatching { interpreter.close() }
        runCatching { gpuDelegate?.close() }
        gpuDelegate = null
    }
}

class LiteRtImageEncoder(
    modelBuffer: MappedByteBuffer,
) : ImageEncoder {

    private val session = LiteRtSession(modelBuffer, preferGpu = true)
    private val inputShape = session.interpreter.getInputTensor(0).shape()
    private val inputType = session.interpreter.getInputTensor(0).dataType()
    private val inputQuant = session.interpreter.getInputTensor(0).quantizationParams()
    private val outputShape = session.interpreter.getOutputTensor(0).shape()
    private val outputType = session.interpreter.getOutputTensor(0).dataType()
    private val outputQuant = session.interpreter.getOutputTensor(0).quantizationParams()

    private val inputHeight = inputShape.getOrElse(1) { 256 }.coerceAtLeast(1)
    private val inputWidth = inputShape.getOrElse(2) { 256 }.coerceAtLeast(1)

    override val embeddingDim: Int =
        outputShape.lastOrNull()?.coerceAtLeast(1) ?: EmbeddingCodec.IMAGE_EMBEDDING_DIM
    override val isFallback: Boolean = false

    private val pixelScratch = IntArray(inputWidth * inputHeight)
    private val inputBuffer: ByteBuffer = ByteBuffer.allocateDirect(
        inputWidth * inputHeight * 3 * if (inputType == DataType.FLOAT32) 4 else 1,
    ).order(ByteOrder.nativeOrder())

    override suspend fun encode(bitmap: Bitmap): ByteArray = withContext(Dispatchers.Default) {
        session.mutex.withLock {
            val scaled = if (bitmap.width != inputWidth || bitmap.height != inputHeight) {
                Bitmap.createScaledBitmap(bitmap, inputWidth, inputHeight, true)
            } else {
                bitmap
            }
            try {
                scaled.getPixels(pixelScratch, 0, inputWidth, 0, 0, inputWidth, inputHeight)
                writeImagePixelsToBuffer(pixelScratch, inputBuffer, inputType, inputQuant.scale, inputQuant.zeroPoint)
                val floats = runAndExtractFloatOutput(session.interpreter, inputBuffer, embeddingDim, outputType, outputQuant.scale, outputQuant.zeroPoint)
                EmbeddingCodec.quantizeToInt8(floats)
            } finally {
                if (scaled !== bitmap && !scaled.isRecycled) {
                    scaled.recycle()
                }
            }
        }
    }

    override fun close() = session.close()
}

class LiteRtTextEncoder(
    modelBuffer: MappedByteBuffer,
    private val tokenizer: ClipTokenizer,
) : TextEncoder {

    private val session = LiteRtSession(modelBuffer, preferGpu = false)
    private val inputShape = session.interpreter.getInputTensor(0).shape()
    private val outputShape = session.interpreter.getOutputTensor(0).shape()
    private val outputType = session.interpreter.getOutputTensor(0).dataType()
    private val outputQuant = session.interpreter.getOutputTensor(0).quantizationParams()

    private val contextLength = inputShape.lastOrNull()?.coerceAtLeast(1) ?: ClipTokenizer.CONTEXT_LENGTH
    override val embeddingDim: Int =
        outputShape.lastOrNull()?.coerceAtLeast(1) ?: EmbeddingCodec.IMAGE_EMBEDDING_DIM
    override val isFallback: Boolean = false

    override suspend fun encode(text: String): FloatArray = withContext(Dispatchers.Default) {
        session.mutex.withLock {
            val tokenIds = tokenizer.tokenize(text, contextLength)
            val input = arrayOf(tokenIds)
            val floats = runAndExtractFloatOutput(
                session.interpreter,
                input,
                embeddingDim,
                outputType,
                outputQuant.scale,
                outputQuant.zeroPoint,
            )
            EmbeddingCodec.l2Normalize(floats)
        }
    }

    override fun close() = session.close()
}

class LiteRtFaceEmbedder(
    modelBuffer: MappedByteBuffer,
) : FaceEmbedder {

    private val session = LiteRtSession(modelBuffer, preferGpu = true)
    private val inputShape = session.interpreter.getInputTensor(0).shape()
    private val inputType = session.interpreter.getInputTensor(0).dataType()
    private val inputQuant = session.interpreter.getInputTensor(0).quantizationParams()
    private val outputShape = session.interpreter.getOutputTensor(0).shape()
    private val outputType = session.interpreter.getOutputTensor(0).dataType()
    private val outputQuant = session.interpreter.getOutputTensor(0).quantizationParams()

    private val inputHeight = inputShape.getOrElse(1) { 112 }.coerceAtLeast(1)
    private val inputWidth = inputShape.getOrElse(2) { 112 }.coerceAtLeast(1)

    override val embeddingDim: Int =
        outputShape.lastOrNull()?.coerceAtLeast(1) ?: EmbeddingCodec.FACE_EMBEDDING_DIM
    override val isFallback: Boolean = false

    private val pixelScratch = IntArray(inputWidth * inputHeight)
    private val inputBuffer: ByteBuffer = ByteBuffer.allocateDirect(
        inputWidth * inputHeight * 3 * if (inputType == DataType.FLOAT32) 4 else 1,
    ).order(ByteOrder.nativeOrder())

    override suspend fun embed(faceBitmap: Bitmap): ByteArray = withContext(Dispatchers.Default) {
        session.mutex.withLock {
            val scaled = if (faceBitmap.width != inputWidth || faceBitmap.height != inputHeight) {
                Bitmap.createScaledBitmap(faceBitmap, inputWidth, inputHeight, true)
            } else {
                faceBitmap
            }
            try {
                scaled.getPixels(pixelScratch, 0, inputWidth, 0, 0, inputWidth, inputHeight)
                writeFacePixelsToBuffer(pixelScratch, inputBuffer, inputType, inputQuant.scale, inputQuant.zeroPoint)
                val floats = runAndExtractFloatOutput(
                    session.interpreter,
                    inputBuffer,
                    embeddingDim,
                    outputType,
                    outputQuant.scale,
                    outputQuant.zeroPoint,
                )
                EmbeddingCodec.quantizeToInt8(floats)
            } finally {
                if (scaled !== faceBitmap && !scaled.isRecycled) {
                    scaled.recycle()
                }
            }
        }
    }

    override fun close() = session.close()
}

private fun writeImagePixelsToBuffer(
    pixels: IntArray,
    buffer: ByteBuffer,
    dataType: DataType,
    scale: Float,
    zeroPoint: Int,
) {
    buffer.rewind()
    val safeScale = if (scale > 0f) scale else 1f / 255f
    for (argb in pixels) {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        when (dataType) {
            DataType.FLOAT32 -> {
                buffer.putFloat(r)
                buffer.putFloat(g)
                buffer.putFloat(b)
            }
            DataType.INT8 -> {
                buffer.put((r / safeScale + zeroPoint).roundToInt().coerceIn(-128, 127).toByte())
                buffer.put((g / safeScale + zeroPoint).roundToInt().coerceIn(-128, 127).toByte())
                buffer.put((b / safeScale + zeroPoint).roundToInt().coerceIn(-128, 127).toByte())
            }
            else -> {
                buffer.put(((argb ushr 16) and 0xFF).toByte())
                buffer.put(((argb ushr 8) and 0xFF).toByte())
                buffer.put((argb and 0xFF).toByte())
            }
        }
    }
    buffer.rewind()
}

private fun writeFacePixelsToBuffer(
    pixels: IntArray,
    buffer: ByteBuffer,
    dataType: DataType,
    scale: Float,
    zeroPoint: Int,
) {
    buffer.rewind()
    val safeScale = if (scale > 0f) scale else 1f / 128f
    for (argb in pixels) {
        val r = (((argb ushr 16) and 0xFF) - 127.5f) / 128f
        val g = (((argb ushr 8) and 0xFF) - 127.5f) / 128f
        val b = ((argb and 0xFF) - 127.5f) / 128f
        when (dataType) {
            DataType.FLOAT32 -> {
                buffer.putFloat(r)
                buffer.putFloat(g)
                buffer.putFloat(b)
            }
            DataType.INT8 -> {
                buffer.put((r / safeScale + zeroPoint).roundToInt().coerceIn(-128, 127).toByte())
                buffer.put((g / safeScale + zeroPoint).roundToInt().coerceIn(-128, 127).toByte())
                buffer.put((b / safeScale + zeroPoint).roundToInt().coerceIn(-128, 127).toByte())
            }
            else -> {
                buffer.put(((argb ushr 16) and 0xFF).toByte())
                buffer.put(((argb ushr 8) and 0xFF).toByte())
                buffer.put((argb and 0xFF).toByte())
            }
        }
    }
    buffer.rewind()
}

private fun runAndExtractFloatOutput(
    interpreter: Interpreter,
    input: Any,
    dim: Int,
    outputType: DataType,
    scale: Float,
    zeroPoint: Int,
): FloatArray {
    return when (outputType) {
        DataType.INT8 -> {
            val out = Array(1) { ByteArray(dim) }
            interpreter.run(input, out)
            val safeScale = if (scale > 0f) scale else 1f / 127f
            FloatArray(dim) { i -> (out[0][i].toInt() - zeroPoint) * safeScale }
        }
        DataType.UINT8 -> {
            val out = Array(1) { ByteArray(dim) }
            interpreter.run(input, out)
            val safeScale = if (scale > 0f) scale else 1f / 255f
            FloatArray(dim) { i -> ((out[0][i].toInt() and 0xFF) - zeroPoint) * safeScale }
        }
        else -> {
            val out = Array(1) { FloatArray(dim) }
            interpreter.run(input, out)
            out[0]
        }
    }
}
