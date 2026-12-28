package com.movtery.zalithlauncher.feature.recorder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class KzScreenRecorderService : Service() {
    private var recorder: MediaRecorder? = null
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var floatingView: View? = null
    private var timerView: TextView? = null
    private var toggleView: TextView? = null
    private var startedAt = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val timerTask = object : Runnable {
        override fun run() {
            if (recorder == null) return
            val seconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt()
            timerView?.text = String.format(Locale.US, "● %02d:%02d", seconds / 60, seconds % 60)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { stopRecording(); return START_NOT_STICKY }
            ACTION_SHOW_FLOATING -> { showFloatingButton(); return START_NOT_STICKY }
            ACTION_HIDE_FLOATING -> { hideFloatingButton(); return START_NOT_STICKY }
            ACTION_START -> Unit
            else -> return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else startForeground(NOTIFICATION_ID, notification)

        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_DATA)
        } ?: run { stopSelf(); return START_NOT_STICKY }

        try { startRecording(resultCode, data) }
        catch (_: Exception) {
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_RECORDING, false).putLong(KEY_STARTED_AT, 0L).apply()
            stopRecording()
        }
        return START_NOT_STICKY
    }

    private fun startRecording(resultCode: Int, data: Intent) {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(resultCode, data)
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_RECORDING, false).apply()
        if (getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_FLOATING_ENABLED, false)) {
            showFloatingButton()
        } else {
            startCapture()
        }
    }

    private fun startCapture() {
        if (recorder != null || projection == null) return
        try {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        val quality = prefs.getString(KEY_QUALITY, "1080p") ?: "1080p"
        val maxDimension = if (quality == "720p") 720 else 1080
        val scale = minOf(1f, maxDimension.toFloat() / maxOf(metrics.widthPixels, metrics.heightPixels))
        val width = ((metrics.widthPixels * scale).toInt() / 2) * 2
        val height = ((metrics.heightPixels * scale).toInt() / 2) * 2
        val fps = prefs.getInt(KEY_FPS, 30).coerceIn(24, 60)
        val bitrate = if (quality == "720p") 4_000_000 else 8_000_000
        val outputDir = File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), "KZLauncher").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val output = File(outputDir, "KZ_$stamp.mp4")
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else {
            @Suppress("DEPRECATION") MediaRecorder()
        }
        recorder = mediaRecorder
        val recordMicrophone = prefs.getBoolean(KEY_RECORD_MIC, false)
        val noiseSuppression = prefs.getBoolean(KEY_NOISE_SUPPRESSION, true)
        mediaRecorder.apply {
            if (recordMicrophone) {
                setAudioSource(
                    if (noiseSuppression) MediaRecorder.AudioSource.VOICE_COMMUNICATION
                    else MediaRecorder.AudioSource.MIC
                )
            }
            setVideoSource(MediaRecorder.VideoSource.SURFACE)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            if (recordMicrophone) {
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setAudioChannels(1)
            }
            setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            setVideoSize(width, height)
            setVideoFrameRate(fps)
            setVideoEncodingBitRate(bitrate)
            setOutputFile(output.absolutePath)
            prepare()
        }
        display = projection?.createVirtualDisplay(
            "KZ Screen Recorder", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, mediaRecorder.surface, null, null
        )
        mediaRecorder.start()
        startedAt = System.currentTimeMillis()
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_RECORDING, true)
            .putLong(KEY_STARTED_AT, startedAt)
            .putString(KEY_LAST_FILE, output.absolutePath).apply()
        timerView?.text = "● 00:00"
        toggleView?.text = "DỪNG & LƯU"
        handler.removeCallbacks(timerTask)
        handler.post(timerTask)
        } catch (error: Exception) {
            try { display?.release() } catch (_: Exception) { }
            display = null
            try { recorder?.reset() } catch (_: Exception) { }
            try { recorder?.release() } catch (_: Exception) { }
            recorder = null
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_RECORDING, false).apply()
            timerView?.text = "Không thể bắt đầu quay"
            toggleView?.text = "THỬ LẠI"
            android.util.Log.e("KZRecorder", "Unable to start screen capture", error)
        }
    }

    private fun showFloatingButton() {
        if (floatingView != null || projection == null || !Settings.canDrawOverlays(this)) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(12, 8, 12, 8)
            background = GradientDrawable().apply {
                setColor(0xE622142E.toInt())
                cornerRadius = 28f
                setStroke(2, 0xFFB66CFF.toInt())
            }
        }
        timerView = TextView(this).apply {
            text = "● 00:00"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(3, 2, 3, 2)
        }
        toggleView = TextView(this).apply {
            text = if (recorder == null) "● BẮT ĐẦU QUAY" else "DỪNG & LƯU"
            textSize = 10f
            setTextColor(0xFFFFD7D7.toInt())
            setPadding(3, 5, 3, 2)
            isClickable = true
            setOnClickListener {
                if (recorder == null) startCapture() else stopRecording()
            }
        }
        root.addView(timerView)
        root.addView(toggleView)
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            type, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 18; y = 110 }
        try {
            wm.addView(root, params)
            floatingView = root
            handler.removeCallbacks(timerTask)
            handler.post(timerTask)
        } catch (_: Exception) { floatingView = null }
    }

    private fun hideFloatingButton() {
        val view = floatingView ?: return
        try { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(view) } catch (_: Exception) { }
        floatingView = null
        timerView = null
        toggleView = null
    }

    private fun stopRecording() {
        handler.removeCallbacks(timerTask)
        hideFloatingButton()
        try { recorder?.stop() } catch (_: Exception) { }
        try { recorder?.reset() } catch (_: Exception) { }
        try { recorder?.release() } catch (_: Exception) { }
        recorder = null
        toggleView?.text = "● BẮT ĐẦU QUAY"
        display?.release(); display = null
        try { projection?.stop() } catch (_: Exception) { }
        projection = null
        getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_RECORDING, false).apply()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "KZ Screen Recorder", NotificationManager.IMPORTANCE_LOW))
        val stopIntent = Intent(this, KzScreenRecorderService::class.java).setAction(ACTION_STOP)
        val stopPending = android.app.PendingIntent.getService(
            this, 1, stopIntent, android.app.PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 23) android.app.PendingIntent.FLAG_IMMUTABLE else 0)
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setContentTitle("KZ Screen Recorder").setContentText("Đang quay màn hình")
            .setOngoing(true).addAction(android.R.drawable.ic_media_pause, "Dừng & lưu", stopPending).build()
    }

    override fun onDestroy() {
        if (recorder != null || projection != null) stopRecording()
        hideFloatingButton()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.movtery.kz.recorder.START"
        const val ACTION_STOP = "com.movtery.kz.recorder.STOP"
        const val ACTION_SHOW_FLOATING = "com.movtery.kz.recorder.SHOW_FLOATING"
        const val ACTION_HIDE_FLOATING = "com.movtery.kz.recorder.HIDE_FLOATING"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
        const val PREFS = "kz_screen_recorder"
        const val KEY_RECORDING = "recording"
        const val KEY_STARTED_AT = "started_at"
        const val KEY_LAST_FILE = "last_file"
        const val KEY_FLOATING_ENABLED = "floating_enabled"
        const val KEY_QUALITY = "record_quality"
        const val KEY_FPS = "record_fps"
        const val KEY_RECORD_MIC = "record_microphone"
        const val KEY_NOISE_SUPPRESSION = "noise_suppression"
        private const val CHANNEL_ID = "kz_screen_recording"
        private const val NOTIFICATION_ID = 7301
    }
}
