package frqme.isa.nori.audio

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import frqme.isa.nori.MainActivity
import frqme.isa.nori.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Reads system playback as PCM through AudioPlaybackCapture.
 *
 * The platform Visualizer is a dead end on locked-down HALs (Nothing OS blocks
 * session 0 outright, and per-app session ids are not obtainable), but
 * MediaProjection still hands us USAGE_MEDIA streams whose owner allows
 * capture — which is what Spotify's `flags=0x0` means.
 *
 * Startup order matters on Android 14+: the service must already be in the
 * foreground with [ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION] before
 * [MediaProjectionManager.getMediaProjection] is called, or the platform hands
 * back a muted projection. The consent token is therefore passed through the
 * intent and only redeemed here, never in the activity.
 */
class PlaybackCaptureService : Service() {

    companion object {
        private const val TAG = "VisualizerEngine"
        private const val NOTIFICATION_ID = 41
        private const val CHANNEL_ID = "nori_visualizer"
        private const val EXTRA_RESULT_CODE = "resultCode"
        private const val EXTRA_RESULT_DATA = "resultData"
        private const val SAMPLE_RATE = 44_100
        private const val FFT_SIZE = 1024

        /** Called with a granted MediaProjection consent result. */
        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, PlaybackCaptureService::class.java)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, data)
            runCatching { ContextCompat.startForegroundService(context, intent) }
                .onFailure { Log.e(TAG, "Could not start capture service", it) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, PlaybackCaptureService::class.java)) }
                .onFailure { Log.e(TAG, "Could not stop capture service", it) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var captureJob: Job? = null
    private var record: AudioRecord? = null
    private var projection: MediaProjection? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 1. Enter the foreground with the mediaProjection type first. This is
        //    the ordering Android 14+ enforces; doing it after getMediaProjection
        //    yields a silent projection.
        val promoted = runCatching {
            val notification = buildNotification()
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
            )
        }
        if (promoted.isFailure) {
            Log.e(TAG, "Could not enter the foreground for projection", promoted.exceptionOrNull())
            stopSelf()
            return START_NOT_STICKY
        }

        // 2. Only now is the consent token redeemable.
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        @Suppress("DEPRECATION")
        val resultData = intent?.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            Log.w(TAG, "Projection consent missing (resultCode=$resultCode)")
            stopSelf()
            return START_NOT_STICKY
        }
        begin(resultCode, resultData)
        return START_NOT_STICKY
    }

    private fun buildNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Visualizer capture",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = "Reads system audio while the Visualizer widget is active" },
            )
        }
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_widget_visualizer)
            .setContentTitle("Visualizer is reading system audio")
            .setContentText("System audio capture is on for the Nori visualizer")
            .setOngoing(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun begin(resultCode: Int, data: Intent) {
        val manager = getSystemService(MediaProjectionManager::class.java)
        val mediaProjection = runCatching { manager.getMediaProjection(resultCode, data) }
            .onFailure { Log.e(TAG, "MediaProjection refused", it) }
            .getOrNull()
        if (mediaProjection == null) {
            stopSelf()
            return
        }
        projection = mediaProjection
        mediaProjection.registerCallback(
            object : MediaProjection.Callback() {
                override fun onStop() = stopSelf()
            },
            Handler(Looper.getMainLooper()),
        )

        // Audio only: no virtual display, no video capture.
        val configuration = AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
            .build()
        val minimum = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val recorder = runCatching {
            AudioRecord.Builder()
                .setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(minimum, FFT_SIZE * 2 * 8))
                .setAudioPlaybackCaptureConfig(configuration)
                .build()
        }.onFailure { Log.e(TAG, "AudioRecord refused playback capture", it) }
            .getOrNull()
        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord not initialized (state=${recorder?.state})")
            recorder?.release()
            stopSelf()
            return
        }
        record = recorder
        val started = runCatching { recorder.startRecording() }
        if (started.isFailure) {
            Log.e(TAG, "Could not start recording", started.exceptionOrNull())
            recorder.release()
            record = null
            stopSelf()
            return
        }
        ProjectionAudio.markRunning(true)
        captureJob = scope.launch { readLoop(recorder) }
    }

    private suspend fun readLoop(recorder: AudioRecord) {
        val chunk = ShortArray(FFT_SIZE)
        val samples = FloatArray(FFT_SIZE)
        val bands = FloatArray(VISUALIZER_BANDS)
        while (scope.isActive) {
            var filled = 0
            while (filled < FFT_SIZE && scope.isActive) {
                val read = recorder.read(chunk, filled, FFT_SIZE - filled)
                if (read <= 0) break
                filled += read
            }
            if (filled <= 0) {
                delay(20L)
                continue
            }
            for (i in 0 until filled) samples[i] = chunk[i] / 32_768f
            for (i in filled until FFT_SIZE) samples[i] = 0f
            if (BandAnalyzer.fromPcm(samples, SAMPLE_RATE, bands)) {
                ProjectionAudio.publish(bands)
            }
        }
    }

    override fun onDestroy() {
        ProjectionAudio.markRunning(false)
        captureJob?.cancel()
        captureJob = null
        record?.let { recorder ->
            runCatching { recorder.stop() }
                .onFailure { Log.e(TAG, "Could not stop recorder", it) }
            runCatching { recorder.release() }
                .onFailure { Log.e(TAG, "Could not release recorder", it) }
        }
        record = null
        runCatching { projection?.stop() }
            .onFailure { Log.e(TAG, "Could not stop projection", it) }
        projection = null
        scope.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
