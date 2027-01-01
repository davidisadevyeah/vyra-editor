package com.example.studio

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.model.ScreenRecordingItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID

/**
 * Play-Policy compliant foreground service (mediaProjection) for Screen Recording Studio.
 */
class ScreenRecordingService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var mediaRecorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startTimeMs: Long = 0L
    private var configWidth = 1080
    private var configHeight = 1920
    private var configFps = 30
    private var configAudio = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val dataIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                configWidth = intent.getIntExtra(EXTRA_WIDTH, 720).coerceIn(480, 1440)
                configHeight = intent.getIntExtra(EXTRA_HEIGHT, 1280).coerceIn(720, 2560)
                configFps = intent.getIntExtra(EXTRA_FPS, 30).coerceIn(24, 60)
                configAudio = intent.getBooleanExtra(EXTRA_AUDIO, false)

                if (resultCode != Activity.RESULT_OK || dataIntent == null) {
                    _statusError.value = "Screen capture permission was not granted."
                    stopSelf()
                    return START_NOT_STICKY
                }
                startForegroundSafe()
                beginCapture(resultCode, dataIntent)
            }
            ACTION_STOP -> {
                finishCapture()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundSafe() {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "VYRA Screen Recorder", NotificationManager.IMPORTANCE_LOW)
            nm.createNotificationChannel(ch)
        }
        val notif: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("VYRA Screen Recording Active")
            .setContentText("Recording display to VYRA Library")
            .setSmallIcon(android.R.drawable.presence_video_online)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun beginCapture(resultCode: Int, dataIntent: Intent) {
        runCatching {
            val dir = File(getExternalFilesDir(null) ?: filesDir, "vyra_recordings").apply { mkdirs() }
            val file = File(dir, "vyra_rec_${System.currentTimeMillis()}.mp4")
            currentFile = file

            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mpm.getMediaProjection(resultCode, dataIntent)
                ?: error("MediaProjection unavailable on this device.")
            mediaProjection = projection

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            if (configAudio) {
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            }
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setOutputFile(file.absolutePath)
            recorder.setVideoSize(configWidth, configHeight)
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            if (configAudio) {
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioEncodingBitRate(128_000)
                recorder.setAudioSamplingRate(44_100)
            }
            recorder.setVideoEncodingBitRate(6_000_000)
            recorder.setVideoFrameRate(configFps)
            recorder.prepare()

            val dpi = resources.displayMetrics.densityDpi
            virtualDisplay = projection.createVirtualDisplay(
                "VyraRecorder",
                configWidth, configHeight, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                recorder.surface,
                null, null
            )
            recorder.start()
            mediaRecorder = recorder
            startTimeMs = System.currentTimeMillis()
            _isRecording.value = true
            _statusError.value = null
        }.onFailure { e ->
            _statusError.value = e.message ?: "Failed to start screen recording."
            cleanup()
            stopSelf()
        }
    }

    private fun finishCapture() {
        val elapsed = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(1000L)
        val file = currentFile
        runCatching { mediaRecorder?.stop() }
        cleanup()
        if (file != null && file.exists() && file.length() > 0L) {
            _lastCompleted.value = ScreenRecordingItem(
                id = UUID.randomUUID().toString(),
                fileName = file.name,
                filePath = file.absolutePath,
                durationMs = elapsed,
                width = configWidth,
                height = configHeight,
                fps = configFps,
                sizeBytes = file.length(),
                hasAudio = configAudio
            )
        }
        _isRecording.value = false
    }

    private fun cleanup() {
        runCatching { mediaRecorder?.reset() }
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
    }

    override fun onDestroy() {
        cleanup()
        _isRecording.value = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.studio.ACTION_START_RECORD"
        const val ACTION_STOP = "com.example.studio.ACTION_STOP_RECORD"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        const val EXTRA_WIDTH = "width"
        const val EXTRA_HEIGHT = "height"
        const val EXTRA_FPS = "fps"
        const val EXTRA_AUDIO = "audio"
        private const val CHANNEL_ID = "vyra_screen_record"
        private const val NOTIF_ID = 4107

        private val _isRecording = MutableStateFlow(false)
        val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

        private val _lastCompleted = MutableStateFlow<ScreenRecordingItem?>(null)
        val lastCompleted: StateFlow<ScreenRecordingItem?> = _lastCompleted.asStateFlow()

        private val _statusError = MutableStateFlow<String?>(null)
        val statusError: StateFlow<String?> = _statusError.asStateFlow()

        fun clearCompleted() { _lastCompleted.value = null }
        fun clearError() { _statusError.value = null }
    }
}
