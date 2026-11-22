package com.picaphoto.data

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

data class AssetAvailability(
    val hasImageEncoder: Boolean,
    val hasTextEncoder: Boolean,
    val hasClipVocab: Boolean,
    val hasFaceEmbedder: Boolean,
    val hasVoskModel: Boolean,
    val hasGazetteer: Boolean,
) {
    val isDemoMode: Boolean
        get() = !hasImageEncoder || !hasTextEncoder || !hasFaceEmbedder || !hasVoskModel
}

class AssetLoader(private val context: Context) {

    companion object {
        const val IMAGE_ENCODER_PATH = "models/image_encoder_int8.tflite"
        const val TEXT_ENCODER_PATH = "models/text_encoder_int8.tflite"
        const val CLIP_VOCAB_PATH = "models/clip_vocab.json"
        const val CLIP_MERGES_PATH = "models/clip_merges.txt"
        const val FACE_EMBEDDER_PATH = "models/mobilefacenet.tflite"
        const val VOSK_MODEL_DIR = "models/vosk-model-small-en-us"
        const val GAZETTEER_PATH = "geo/cities.bin"
    }

    val availability: AssetAvailability by lazy {
        AssetAvailability(
            hasImageEncoder = assetFileExists(IMAGE_ENCODER_PATH),
            hasTextEncoder = assetFileExists(TEXT_ENCODER_PATH),
            hasClipVocab = assetFileExists(CLIP_VOCAB_PATH) && assetFileExists(CLIP_MERGES_PATH),
            hasFaceEmbedder = assetFileExists(FACE_EMBEDDER_PATH),
            hasVoskModel = assetDirHasFiles(VOSK_MODEL_DIR),
            hasGazetteer = assetFileExists(GAZETTEER_PATH),
        )
    }

    fun assetFileExists(path: String): Boolean = try {
        context.assets.open(path).use { true }
    } catch (_: Throwable) {
        false
    }

    fun assetDirHasFiles(dirPath: String): Boolean = try {
        val entries = context.assets.list(dirPath)
        !entries.isNullOrEmpty()
    } catch (_: Throwable) {
        false
    }

    fun openAsset(path: String): InputStream? = try {
        context.assets.open(path)
    } catch (_: Throwable) {
        null
    }

    /** Memory-maps an uncompressed asset file (such as .tflite) directly from APK assets. */
    fun memoryMapAsset(path: String): MappedByteBuffer? = try {
        context.assets.openFd(path).use { afd ->
            FileInputStream(afd.fileDescriptor).use { fis ->
                fis.channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    afd.startOffset,
                    afd.declaredLength,
                )
            }
        }
    } catch (_: Throwable) {
        null
    }

    /** Extracts a nested asset directory (e.g. Vosk model) into app internal storage once. */
    fun extractAssetDirectory(assetDir: String, destDirName: String): File? {
        if (!assetDirHasFiles(assetDir)) return null
        val targetRoot = File(context.filesDir, destDirName)
        val marker = File(targetRoot, ".extracted_ok")
        if (marker.exists()) return targetRoot

        return try {
            targetRoot.deleteRecursively()
            targetRoot.mkdirs()
            copyAssetTree(assetDir, targetRoot)
            marker.writeText("ok")
            targetRoot
        } catch (_: Throwable) {
            targetRoot.deleteRecursively()
            null
        }
    }

    private fun copyAssetTree(assetPath: String, target: File) {
        val children = context.assets.list(assetPath).orEmpty()
        if (children.isEmpty()) {
            target.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
        } else {
            target.mkdirs()
            for (child in children) {
                copyAssetTree("$assetPath/$child", File(target, child))
            }
        }
    }
}
