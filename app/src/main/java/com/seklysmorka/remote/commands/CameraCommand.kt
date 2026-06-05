package com.seklysmorka.remote.commands

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.*
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.coroutines.resume

class CameraCommand(private val context: Context) {

    @SuppressLint("MissingPermission")
    suspend fun takePhoto(): CommandResult {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager

        // Find front camera
        val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val characteristics = cameraManager.getCameraCharacteristics(id)
            characteristics.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
        } ?: cameraManager.cameraIdList.firstOrNull()
        ?: return CommandResult.failure("\uD83D\uDCF8 No camera available")

        val handlerThread = HandlerThread("CameraThread").apply { start() }
        val handler = Handler(handlerThread.looper)

        try {
            val characteristics = cameraManager.getCameraCharacteristics(cameraId)
            val map = characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            val jpegSizes = map?.getOutputSizes(ImageFormat.JPEG)
            val width = jpegSizes?.firstOrNull()?.width ?: 640
            val height = jpegSizes?.firstOrNull()?.height ?: 480

            val imageReader = ImageReader.newInstance(width, height, ImageFormat.JPEG, 1)
            try {
                val device = withTimeoutOrNull(10_000L) {
                    openCamera(cameraManager, cameraId, handler)
                } ?: return CommandResult.failure("\uD83D\uDCF8 Camera open timeout")

                try {
                    val filePath = withTimeoutOrNull(15_000L) {
                        captureImage(device, imageReader, handler)
                    }
                    return if (filePath != null) {
                        CommandResult.success("\uD83D\uDCF8 Photo saved: $filePath")
                    } else {
                        CommandResult.failure("\uD83D\uDCF8 Camera capture failed")
                    }
                } finally {
                    device.close()
                }
            } finally {
                imageReader.close()
            }
        } finally {
            handlerThread.quitSafely()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun openCamera(
        manager: CameraManager,
        cameraId: String,
        handler: Handler
    ): CameraDevice? = suspendCancellableCoroutine { cont ->
        var openedCamera: CameraDevice? = null
        manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                openedCamera = camera
                if (cont.isActive) cont.resume(camera)
            }
            override fun onDisconnected(camera: CameraDevice) {
                camera.close()
                if (cont.isActive) cont.resume(null)
            }
            override fun onError(camera: CameraDevice, error: Int) {
                camera.close()
                if (cont.isActive) cont.resume(null)
            }
        }, handler)
        cont.invokeOnCancellation { openedCamera?.close() }
    }

    private suspend fun captureImage(
        device: CameraDevice,
        imageReader: ImageReader,
        handler: Handler
    ): String? = suspendCancellableCoroutine { cont ->
        val surface = imageReader.surface
        var sessionRef: CameraCaptureSession? = null

        imageReader.setOnImageAvailableListener({ reader ->
            val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)

                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val dir = File(context.filesDir, "photos").apply { mkdirs() }
                val file = File(dir, "snap_$timestamp.jpg")
                FileOutputStream(file).use { it.write(bytes) }

                if (cont.isActive) cont.resume(file.absolutePath)
            } catch (e: Exception) {
                if (cont.isActive) cont.resume(null)
            } finally {
                image.close()
            }
        }, handler)

        try {
            device.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        sessionRef = session
                        val captureRequest = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                            addTarget(surface)
                            set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                        }
                        session.capture(
                            captureRequest.build(),
                            object : CameraCaptureSession.CaptureCallback() {
                                override fun onCaptureFailed(
                                    session: CameraCaptureSession,
                                    request: CaptureRequest,
                                    failure: CaptureFailure
                                ) {
                                    if (cont.isActive) cont.resume(null)
                                }
                            },
                            handler
                        )
                    }
                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        session.close()
                        if (cont.isActive) cont.resume(null)
                    }
                },
                handler
            )
        } catch (e: Exception) {
            if (cont.isActive) cont.resume(null)
        }

        cont.invokeOnCancellation {
            imageReader.setOnImageAvailableListener(null, null)
            sessionRef?.close()
        }
    }
}
