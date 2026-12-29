package com.abamitbala.abbot.capture

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.util.DisplayMetrics
import android.view.WindowManager
import java.util.concurrent.atomic.AtomicBoolean
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class ScreenCaptureService : Service() {

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var thread: HandlerThread? = null
    private var captureHandler: Handler? = null

    @Volatile
    private var captureStarted = false

    private val captureRequested = AtomicBoolean(false)
    private val processing = AtomicBoolean(false)

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"

        const val CHANNEL_ID = "ab_bot_capture"
        const val NOTIFICATION_ID = 10

        const val ACTION_CAPTURED = "com.abamitbala.abbot.CAPTURE_COMPLETED"
        const val ACTION_RESULT =
            "com.abamitbala.abbot.CAPTURE_RESULT"

        const val ACTION_START =
            "com.abamitbala.abbot.ACTION_START_CAPTURE"

        const val ACTION_CAPTURE =
            "com.abamitbala.abbot.ACTION_CAPTURE_NOW"

        const val ACTION_STOP =
            "com.abamitbala.abbot.ACTION_STOP_CAPTURE"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AB BOT Screen Analysis",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun startCaptureForeground() {
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("AB BOT Screen Capture")
            .setContentText("Ready. Open Quotex and press ANALYZE.")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_CAPTURE -> {
                if (!captureStarted || projection == null) {
                    sendResult("Capture session is not active. Enable screen capture first.")
                } else if (processing.get()) {
                    sendResult("Please wait. Previous OCR is still processing.")
                } else {
                    captureRequested.set(true)
                    sendResult("Capture requested. Waiting for a fresh screen frame...")
                }
                return START_NOT_STICKY
            }

            ACTION_STOP -> {
                stopCaptureSession()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (captureStarted) {
            sendResult("Screen capture session is already active.")
            return START_NOT_STICKY
        }

        val code = intent?.getIntExtra(
            EXTRA_RESULT_CODE,
            Activity.RESULT_CANCELED
        ) ?: Activity.RESULT_CANCELED

        @Suppress("DEPRECATION")
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(
                EXTRA_RESULT_DATA,
                Intent::class.java
            )
        } else {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (code != Activity.RESULT_OK || data == null) {
            sendResult("Capture permission missing or cancelled.")
            stopSelf()
            return START_NOT_STICKY
        }

        startCaptureForeground()
        beginCapture(code, data)

        return START_NOT_STICKY
    }

    private fun beginCapture(code: Int, data: Intent) {
        try {
            val manager = getSystemService(
                Context.MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            projection = manager.getMediaProjection(code, data)

            val metrics = DisplayMetrics()

            @Suppress("DEPRECATION")
            (getSystemService(WINDOW_SERVICE) as WindowManager)
                .defaultDisplay.getRealMetrics(metrics)

            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val density = metrics.densityDpi

            thread = HandlerThread("ABBotCapture").also {
                it.start()
            }

            captureHandler = Handler(thread!!.looper)

            reader = ImageReader.newInstance(
                width,
                height,
                PixelFormat.RGBA_8888,
                2
            )

            projection?.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        captureStarted = false
                        releaseCapture()
                        sendResult("Screen capture session stopped.")
                    }
                },
                captureHandler!!
            )

            virtualDisplay = projection?.createVirtualDisplay(
                "AB BOT Screen Capture",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader!!.surface,
                null,
                captureHandler
            )

            reader?.setOnImageAvailableListener(
                { imageReader ->

                    val image = imageReader.acquireLatestImage()
                        ?: return@setOnImageAvailableListener

                    if (!processing.compareAndSet(false, true)) {
                        image.close()
                        return@setOnImageAvailableListener
                    }

                    if (!captureRequested.compareAndSet(true, false)) {
                        processing.set(false)
                        image.close()
                        return@setOnImageAvailableListener
                    }

                    var bitmap: Bitmap? = null

                    try {
                        val plane = image.planes[0]
                        val buffer = plane.buffer
                        val pixelStride = plane.pixelStride
                        val rowStride = plane.rowStride
                        val rowPadding =
                            rowStride - pixelStride * width

                        val fullBitmap = Bitmap.createBitmap(
                            width + rowPadding / pixelStride,
                            height,
                            Bitmap.Config.ARGB_8888
                        )

                        fullBitmap.copyPixelsFromBuffer(buffer)

                        bitmap = Bitmap.createBitmap(
                            fullBitmap,
                            0,
                            0,
                            width,
                            height
                        )

                        fullBitmap.recycle()

                        sendCaptureComplete()
                        runOcr(bitmap)

                    } catch (e: Exception) {
                        bitmap?.recycle()
                        sendCaptureComplete()
                        processing.set(false)
                        sendResult(
                            "Image processing error: ${e.message}"
                        )
                    } finally {
                        image.close()
                    }
                },
                captureHandler
            )

            captureStarted = true
            sendResult(
                "Screen capture is ready. Switch to Quotex and press ANALYZE."
            )

        } catch (e: Exception) {
            captureStarted = false
            sendResult("Capture failed: ${e.message}")
            stopCaptureSession()
            stopSelf()
        }
    }

    private fun runOcr(bitmap: Bitmap) {
        val image = InputImage.fromBitmap(bitmap, 0)

        val recognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        )

        recognizer.process(image)
            .addOnSuccessListener { result ->

                val extracted = result.text

                val message = if (extracted.isBlank()) {
                    "Screenshot captured.\nOCR: No readable text found."
                } else {
                    "Screenshot captured.\nOCR successful.\n" +
                        extracted.take(1200)
                }

                sendResult(message)
            }
            .addOnFailureListener { error ->
                sendResult("OCR failed: ${error.message}")
            }
            .addOnCompleteListener {
                recognizer.close()
                bitmap.recycle()
                processing.set(false)
            }
    }

    private fun sendCaptureComplete() {
        val intent = Intent(ACTION_CAPTURED).apply {
            setPackage(packageName)
        }
        sendBroadcast(intent)
    }

    private fun sendResult(message: String) {
        val resultIntent = Intent(ACTION_RESULT).apply {
            setPackage(packageName)
            putExtra("result", message)
        }

        sendBroadcast(resultIntent)
    }

    private fun releaseCapture() {
        virtualDisplay?.release()
        virtualDisplay = null

        reader?.setOnImageAvailableListener(null, null)
        reader?.close()
        reader = null

        projection = null
        captureRequested.set(false)
    }

    private fun stopCaptureSession() {
        captureStarted = false

        val currentProjection = projection

        releaseCapture()

        currentProjection?.stop()
    }

    override fun onDestroy() {
        stopCaptureSession()

        thread?.quitSafely()
        thread = null
        captureHandler = null

        stopForeground(STOP_FOREGROUND_REMOVE)

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
