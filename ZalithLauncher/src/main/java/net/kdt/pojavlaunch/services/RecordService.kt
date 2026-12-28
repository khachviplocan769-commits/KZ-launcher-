package net.kdt.pojavlaunch.services

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.feature.log.Logging
import java.io.File

/** Records the screen (and the microphone, if allowed) to Movies/KZLauncher. */
class RecordService : Service() {
    private var projection: MediaProjection? = null
    private var recorder: MediaRecorder? = null
    private var display: VirtualDisplay? = null
    private var file: ParcelFileDescriptor? = null
    private var uri: Uri? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP || isRecording) {
            stopSelf()
            return START_NOT_STICKY
        }
        runCatching { startRecording(intent) }.onFailure {
            Logging.e("RecordService", it.toString())
            Toast.makeText(this, R.string.kz_record_failed, Toast.LENGTH_LONG).show()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startRecording(intent: Intent) {
        val mic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        startInForeground(mic)

        val code = intent.getIntExtra(EXTRA_CODE, Activity.RESULT_CANCELED)
        @Suppress("DEPRECATION")
        val data = intent.getParcelableExtra<Intent>(EXTRA_DATA)!!
        val manager = getSystemService(MediaProjectionManager::class.java)
        val newProjection = manager.getMediaProjection(code, data)!!
        projection = newProjection
        newProjection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = stopSelf()
        }, Handler(Looper.getMainLooper()))

        //keep the screen shape, limit the short side to 720 and use even numbers
        val metrics = resources.displayMetrics
        val scale = minOf(1f, 720f / minOf(metrics.widthPixels, metrics.heightPixels))
        val width = (metrics.widthPixels * scale).toInt() / 2 * 2
        val height = (metrics.heightPixels * scale).toInt() / 2 * 2

        @Suppress("DEPRECATION")
        val newRecorder = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(this) else MediaRecorder()
        recorder = newRecorder
        if (mic) newRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
        newRecorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
        newRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        newRecorder.setOutputFile(createOutput().fileDescriptor)
        newRecorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
        newRecorder.setVideoSize(width, height)
        newRecorder.setVideoFrameRate(30)
        newRecorder.setVideoEncodingBitRate(8_000_000)
        if (mic) {
            newRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            newRecorder.setAudioSamplingRate(44100)
            newRecorder.setAudioEncodingBitRate(128_000)
        }
        newRecorder.prepare()
        display = newProjection.createVirtualDisplay(
            "KZRecord", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, newRecorder.surface, null, null
        )
        newRecorder.start()
        isRecording = true
        Toast.makeText(this, R.string.kz_record_started, Toast.LENGTH_SHORT).show()
    }

    private fun createOutput(): ParcelFileDescriptor {
        val name = "KZ_${System.currentTimeMillis()}.mp4"
        val descriptor = if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KZLauncher")
            }
            val newUri = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)!!
            uri = newUri
            contentResolver.openFileDescriptor(newUri, "rw")!!
        } else {
            ParcelFileDescriptor.open(
                File(getExternalFilesDir(Environment.DIRECTORY_MOVIES), name),
                ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_READ_WRITE
            )
        }
        file = descriptor
        return descriptor
    }

    private fun startInForeground(mic: Boolean) {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.kz_record), NotificationManager.IMPORTANCE_LOW)
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setContentTitle(getString(R.string.kz_record_started))
            .setSmallIcon(R.drawable.ic_kz_record)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            if (mic && Build.VERSION.SDK_INT >= 30) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            startForeground(NOTIFICATION_ID, notification, type)
        } else startForeground(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        if (isRecording) {
            isRecording = false
            val saved = runCatching { recorder?.stop() }.isSuccess
            if (saved) Toast.makeText(this, R.string.kz_record_saved, Toast.LENGTH_LONG).show()
            else uri?.let { contentResolver.delete(it, null, null) }
        }
        recorder?.release()
        display?.release()
        runCatching { file?.close() }
        projection?.stop()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "kz_record"
        private const val NOTIFICATION_ID = 7701
        private const val ACTION_STOP = "kz.record.STOP"
        private const val EXTRA_CODE = "code"
        private const val EXTRA_DATA = "data"

        @JvmStatic
        var isRecording = false
            private set

        @JvmStatic
        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, RecordService::class.java)
                .putExtra(EXTRA_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
            ContextCompat.startForegroundService(context, intent)
        }

        @JvmStatic
        fun stop(context: Context) {
            context.stopService(Intent(context, RecordService::class.java))
        }
    }
}
