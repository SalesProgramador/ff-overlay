package com.fox.gameoverlay

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val running = AtomicBoolean(false)
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var tflite: TFLiteHelper
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(2, n)
        if (intent == null) return START_NOT_STICKY
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mgr.getMediaProjection(intent.getIntExtra("resultCode", 0),
            intent.getParcelableExtra("data")!!)
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { stopSelf() }
        }, null)
        tflite = TFLiteHelper(this)
        val dm = resources.displayMetrics
        Config.screenW = dm.widthPixels; Config.screenH = dm.heightPixels
        val w = Config.screenW / 2; val h = Config.screenH / 2
        imageReader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        virtualDisplay = projection?.createVirtualDisplay("cap", w, h, dm.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, imageReader?.surface, null, null)
        running.set(true); executor.execute { loop() }
        return START_STICKY
    }
    private fun loop() {
        while (running.get()) {
            val image = imageReader?.acquireLatestImage() ?: continue
            try {
                val plane = image.planes[0]; val buffer: ByteBuffer = plane.buffer
                val ps = plane.pixelStride; val rs = plane.rowStride
                val rp = rs - ps * image.width
                val bmp = Bitmap.createBitmap(image.width + rp / ps, image.height, Bitmap.Config.ARGB_8888)
                bmp.copyPixelsFromBuffer(buffer)
                val c = Bitmap.createBitmap(bmp, 0, 0, image.width, image.height)
                val det = tflite.detect(c)
                OverlayView.updateDetections(det)
                if (Config.aimbotEnabled) AimAccessibilityService.instance?.aim(det)
                c.recycle(); bmp.recycle()
            } catch (_: Exception) {} finally { image.close() }
        }
    }
    private fun buildNotification(): Notification {
        val ch = NotificationChannel("cap", "System Helper", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        return NotificationCompat.Builder(this, "cap")
            .setContentTitle("System Helper").setContentText("Servico em execucao")
            .setSmallIcon(android.R.drawable.ic_menu_compass).build()
    }
    override fun onDestroy() {
        running.set(false); virtualDisplay?.release(); imageReader?.close()
        projection?.stop(); executor.shutdown(); super.onDestroy()
    }
}
