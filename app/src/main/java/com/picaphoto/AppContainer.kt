package com.picaphoto

import android.content.Context
import com.picaphoto.data.AssetLoader
import com.picaphoto.data.ExifReader
import com.picaphoto.data.MediaStoreRepository
import com.picaphoto.data.PerfMetrics
import com.picaphoto.data.PicaphotoDatabase
import com.picaphoto.data.SettingsStore
import com.picaphoto.domain.FaceClusterer
import com.picaphoto.domain.OfflineGeocoder
import com.picaphoto.domain.QueryParser
import com.picaphoto.domain.Ranker
import com.picaphoto.ml.ClipTokenizer
import com.picaphoto.ml.FaceDetectorEngine
import com.picaphoto.ml.FaceEmbedder
import com.picaphoto.ml.FakeFaceEmbedder
import com.picaphoto.ml.FakeImageEncoder
import com.picaphoto.ml.FakeTextEncoder
import com.picaphoto.ml.ImageEncoder
import com.picaphoto.ml.LiteRtFaceEmbedder
import com.picaphoto.ml.LiteRtImageEncoder
import com.picaphoto.ml.LiteRtTextEncoder
import com.picaphoto.ml.MlKitFaceDetector
import com.picaphoto.ml.TextEncoder
import com.picaphoto.ui.companion.CompanionSkin
import com.picaphoto.ui.companion.CompanionSkinProvider
import com.picaphoto.voice.AudioRecorder
import com.picaphoto.voice.CompanionLogic
import com.picaphoto.voice.SpeechRecognizerEngine
import com.picaphoto.voice.StubSpeechRecognizerEngine
import com.picaphoto.voice.TtsSpeaker
import com.picaphoto.voice.VoiceLinePlayer
import com.picaphoto.voice.VoskSpeechRecognizerEngine
import com.picaphoto.work.IndexingScheduler

/**
 * Single manual Dependency Injection container for Picaphoto (no Hilt/Dagger).
 */
class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    val assetLoader: AssetLoader = AssetLoader(appContext)
    val settingsStore: SettingsStore = SettingsStore(appContext)
    val perfMetrics: PerfMetrics = PerfMetrics()
    val database: PicaphotoDatabase = PicaphotoDatabase.create(appContext)
    val mediaStoreRepository: MediaStoreRepository = MediaStoreRepository(appContext)
    val exifReader: ExifReader = ExifReader(appContext)

    val clipTokenizer: ClipTokenizer by lazy { ClipTokenizer.fromAssets(assetLoader) }

    val imageEncoder: ImageEncoder by lazy {
        val mapped = assetLoader.memoryMapAsset(AssetLoader.IMAGE_ENCODER_PATH)
        if (mapped != null) {
            runCatching { LiteRtImageEncoder(mapped) }.getOrElse { FakeImageEncoder() }
        } else {
            FakeImageEncoder()
        }
    }

    val textEncoder: TextEncoder by lazy {
        val mapped = assetLoader.memoryMapAsset(AssetLoader.TEXT_ENCODER_PATH)
        if (mapped != null) {
            runCatching { LiteRtTextEncoder(mapped, clipTokenizer) }.getOrElse { FakeTextEncoder() }
        } else {
            FakeTextEncoder()
        }
    }

    val faceEmbedder: FaceEmbedder by lazy {
        val mapped = assetLoader.memoryMapAsset(AssetLoader.FACE_EMBEDDER_PATH)
        if (mapped != null) {
            runCatching { LiteRtFaceEmbedder(mapped) }.getOrElse { FakeFaceEmbedder() }
        } else {
            FakeFaceEmbedder()
        }
    }

    val faceDetector: FaceDetectorEngine by lazy { MlKitFaceDetector() }

    val geocoder: OfflineGeocoder by lazy { OfflineGeocoder.fromAssets(assetLoader) }
    val queryParser: QueryParser = QueryParser()
    val faceClusterer: FaceClusterer = FaceClusterer()

    val ranker: Ranker by lazy {
        Ranker(
            photoDao = database.photoDao(),
            faceDao = database.faceDao(),
            textEncoder = textEncoder,
            perfMetrics = perfMetrics,
        )
    }

    val audioRecorder: AudioRecorder = AudioRecorder()

    val speechRecognizerEngine: SpeechRecognizerEngine by lazy {
        if (assetLoader.availability.hasVoskModel) {
            VoskSpeechRecognizerEngine(assetLoader)
        } else {
            StubSpeechRecognizerEngine()
        }
    }

    val ttsSpeaker: TtsSpeaker by lazy { TtsSpeaker(appContext) }
    val voiceLinePlayer: VoiceLinePlayer by lazy {
        VoiceLinePlayer(appContext, ttsSpeaker, perfMetrics)
    }
    val companionLogic: CompanionLogic = CompanionLogic(appContext)
    val companionSkin: CompanionSkin by lazy { CompanionSkinProvider.resolve(appContext) }
    val indexingScheduler: IndexingScheduler by lazy { IndexingScheduler(appContext) }

    val isDemoMode: Boolean
        get() = assetLoader.availability.isDemoMode
}
