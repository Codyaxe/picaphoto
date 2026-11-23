package com.picaphoto.camera

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.util.Size
import android.view.Surface
import android.view.TextureView
import java.util.concurrent.Executor
import kotlin.math.abs

/**
 * Self-contained Camera2 controller providing live TextureView preview and in-app
 * MediaStore JPEG still capture without leaving PicaPhoto.
 */
class CameraController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null
    private val bgExecutor = Executor { runnable ->
        val h = bgHandler
        if (h != null) h.post(runnable) else runnable.run()
    }

    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var previewSurface: Surface? = null
    private var attachedTextureView: TextureView? = null

    private var currentPreviewSize: Size = Size(1280, 960)
    private var sensorOrientation: Int = 90
    private var lensFacing: Int = CameraCharacteristics.LENS_FACING_BACK
    private var useFrontCamera: Boolean = false
    private var pendingCaptureCallback: ((Uri?) -> Unit)? = null

    @Volatile
    private var isStarted = false

    fun attachAndStart(textureView: TextureView, frontCamera: Boolean) {
        useFrontCamera = frontCamera
        attachedTextureView = textureView
        ensureBackgroundThread()

        if (textureView.isAvailable) {
            openCameraInternal(textureView)
        } else {
            textureView.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                    if (isStarted) {
                        openCameraInternal(textureView)
                    }
                }

                override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                    configureTransform(textureView, width, height)
                }

                override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                    closeSessionAndDevice()
                    return true
                }

                override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
            }
        }
        isStarted = true
        if (textureView.isAvailable && cameraDevice == null) {
            openCameraInternal(textureView)
        }
    }

    fun switchCamera(frontCamera: Boolean) {
        if (useFrontCamera == frontCamera && cameraDevice != null) return
        useFrontCamera = frontCamera
        val tv = attachedTextureView ?: return
        closeSessionAndDevice()
        if (tv.isAvailable) {
            openCameraInternal(tv)
        }
    }

    fun captureStillPhoto(onSaved: (Uri?) -> Unit) {
        val device = cameraDevice
        val session = captureSession
        val reader = imageReader
        val tv = attachedTextureView
        if (device == null || session == null || reader == null) {
            onSaved(null)
            return
        }

        val displayRotation = tv?.display?.rotation ?: Surface.ROTATION_0
        val jpegOrientation = computeJpegOrientation(displayRotation)
        pendingCaptureCallback = onSaved

        runCatching {
            val captureBuilder = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(reader.surface)
                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation)
            }
            session.capture(
                captureBuilder.build(),
                object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureCompleted(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        result: TotalCaptureResult,
                    ) = Unit
                },
                bgHandler,
            )
        }.onFailure {
            pendingCaptureCallback = null
            onSaved(null)
        }
    }

    fun release() {
        isStarted = false
        attachedTextureView = null
        closeSessionAndDevice()
        stopBackgroundThread()
    }

    private fun ensureBackgroundThread() {
        if (bgThread == null) {
            bgThread = HandlerThread("PicaCamera2").apply { start() }
            bgHandler = Handler(bgThread!!.looper)
        }
    }

    private fun stopBackgroundThread() {
        bgThread?.quitSafely()
        runCatching { bgThread?.join(500L) }
        bgThread = null
        bgHandler = null
    }

    @SuppressLint("MissingPermission")
    private fun openCameraInternal(textureView: TextureView) {
        closeSessionAndDevice()
        val cameraId = selectCameraId(useFrontCamera) ?: return
        val chars = runCatching { cameraManager.getCameraCharacteristics(cameraId) }.getOrNull() ?: return

        sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
        lensFacing = chars.get(CameraCharacteristics.LENS_FACING) ?: CameraCharacteristics.LENS_FACING_BACK

        val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return
        val jpegSizes = map.getOutputSizes(ImageFormat.JPEG).orEmpty()
        val captureSize = chooseBestSize(jpegSizes, maxWidth = 3840, maxHeight = 2880, targetRatio = 4f / 3f)
        val previewSizes = map.getOutputSizes(SurfaceTexture::class.java).orEmpty()
        currentPreviewSize = chooseBestSize(previewSizes, maxWidth = 1920, maxHeight = 1440, targetRatio = 4f / 3f)

        val reader = ImageReader.newInstance(captureSize.width, captureSize.height, ImageFormat.JPEG, 2)
        reader.setOnImageAvailableListener({ ir ->
            val img = ir.acquireLatestImage() ?: return@setOnImageAvailableListener
            val savedUri = img.use { image ->
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                saveJpegToMediaStore(bytes)
            }
            val cb = pendingCaptureCallback
            pendingCaptureCallback = null
            textureView.post { cb?.invoke(savedUri) }
        }, bgHandler)
        imageReader = reader

        runCatching {
            cameraManager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        createPreviewSession(camera, textureView, reader)
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                        if (cameraDevice === camera) cameraDevice = null
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        camera.close()
                        if (cameraDevice === camera) cameraDevice = null
                    }
                },
                bgHandler,
            )
        }
    }

    private fun createPreviewSession(
        camera: CameraDevice,
        textureView: TextureView,
        reader: ImageReader,
    ) {
        val surfaceTexture = textureView.surfaceTexture ?: return
        surfaceTexture.setDefaultBufferSize(currentPreviewSize.width, currentPreviewSize.height)
        textureView.post { configureTransform(textureView, textureView.width, textureView.height) }

        val surface = Surface(surfaceTexture)
        previewSurface = surface

        val outputs = listOf(
            OutputConfiguration(surface),
            OutputConfiguration(reader.surface),
        )
        val config = SessionConfiguration(
            SessionConfiguration.SESSION_REGULAR,
            outputs,
            bgExecutor,
            object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(session: CameraCaptureSession) {
                    if (cameraDevice !== camera) return
                    captureSession = session
                    runCatching {
                        val previewRequest = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                            addTarget(surface)
                            set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                            set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                            set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                        }.build()
                        session.setRepeatingRequest(previewRequest, null, bgHandler)
                    }
                }

                override fun onConfigureFailed(session: CameraCaptureSession) = Unit
            },
        )
        runCatching { camera.createCaptureSession(config) }
    }

    private fun configureTransform(textureView: TextureView, viewWidth: Int, viewHeight: Int) {
        if (viewWidth <= 0 || viewHeight <= 0) return
        val matrix = Matrix()
        val viewRect = RectF(0f, 0f, viewWidth.toFloat(), viewHeight.toFloat())
        val rotation = textureView.display?.rotation ?: Surface.ROTATION_0
        val centerX = viewRect.centerX()
        val centerY = viewRect.centerY()

        val swapped = (rotation == Surface.ROTATION_0 || rotation == Surface.ROTATION_180) &&
            (sensorOrientation == 90 || sensorOrientation == 270) ||
            (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) &&
            (sensorOrientation == 0 || sensorOrientation == 180)

        val bufW = if (swapped) currentPreviewSize.height.toFloat() else currentPreviewSize.width.toFloat()
        val bufH = if (swapped) currentPreviewSize.width.toFloat() else currentPreviewSize.height.toFloat()
        val scale = maxOf(viewWidth / bufW, viewHeight / bufH)

        // TextureView naturally stretches buffer to view bounds; restore aspect ratio cleanly
        matrix.postScale((bufW * scale) / viewWidth, (bufH * scale) / viewHeight, centerX, centerY)
        if (rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270) {
            matrix.postRotate(90f * (rotation - 2), centerX, centerY)
        } else if (rotation == Surface.ROTATION_180) {
            matrix.postRotate(180f, centerX, centerY)
        }
        textureView.setTransform(matrix)
    }

    private fun closeSessionAndDevice() {
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { previewSurface?.release() }
        previewSurface = null
        runCatching { imageReader?.close() }
        imageReader = null
    }

    private fun selectCameraId(front: Boolean): String? {
        val ids = runCatching { cameraManager.cameraIdList }.getOrNull().orEmpty()
        if (ids.isEmpty()) return null
        val desiredFacing = if (front) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        return ids.firstOrNull { id ->
            val facing = runCatching {
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)
            }.getOrNull()
            facing == desiredFacing
        } ?: ids.firstOrNull()
    }

    private fun chooseBestSize(sizes: Array<out Size>, maxWidth: Int, maxHeight: Int, targetRatio: Float): Size {
        val bounded = sizes.filter { it.width <= maxWidth && it.height <= maxHeight }
        val pool = if (bounded.isNotEmpty()) bounded else sizes.toList()
        return pool.minWithOrNull(
            compareBy<Size> { abs((it.width.toFloat() / it.height.toFloat()) - targetRatio) }
                .thenByDescending { it.width.toLong() * it.height.toLong() },
        ) ?: Size(1280, 960)
    }

    private fun computeJpegOrientation(displayRotation: Int): Int {
        val degrees = when (displayRotation) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            (sensorOrientation + degrees) % 360
        } else {
            (sensorOrientation - degrees + 360) % 360
        }
    }

    private fun saveJpegToMediaStore(bytes: ByteArray): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "PicaPhoto_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PicaPhoto")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: return null
            val readyValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, readyValues, null, null)
            uri
        }.getOrElse {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }
}
