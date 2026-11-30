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

        /** 2048 points at 44.1 kHz is ~21.5 Hz per bin, so low bass resolves. */
        private const val FFT_SIZE = 2048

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
                    getString(R.string.visualizer_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = getString(R.string.visualizer_channel_description) },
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
            .setContentTitle(getString(R.string.visualizer_notification_title))
            .setContentText(getString(R.string.toast_audio_capture_on))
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
        // Stereo first: two channels give the widget a real left/right split.
        var stereo = true
        var recorder = buildRecorder(configuration, AudioFormat.CHANNEL_IN_STEREO)
        if (recorder == null) {
            Log.w(TAG, "Stereo capture refused, falling back to mono")
            stereo = false
            recorder = buildRecorder(configuration, AudioFormat.CHANNEL_IN_MONO)
        }
        if (recorder == null) {
            Log.e(TAG, "AudioRecord not initialized for playback capture")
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
        captureJob = scope.launch { readLoop(recorder, stereo) }
    }

    private fun buildRecorder(
        configuration: AudioPlaybackCaptureConfiguration,
        channelMask: Int,
    ): AudioRecord? {
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(channelMask)
            .build()
        val minimum = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            channelMask,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val built = runCatching {
            AudioRecord.Builder()
                .setAudioFormat(format)
                .setBufferSizeInBytes(maxOf(minimum, FFT_SIZE * 2 * 8))
                .setAudioPlaybackCaptureConfig(configuration)
                .build()
        }.onFailure { Log.e(TAG, "AudioRecord refused playback capture (mask=$channelMask)", it) }
            .getOrNull()
        if (built == null || built.state != AudioRecord.STATE_INITIALIZED) {
            built?.release()
            return null
        }
        return built
    }

    private suspend fun readLoop(recorder: AudioRecord, stereo: Boolean) {
        val channels = if (stereo) 2 else 1
        val chunk = ShortArray(FFT_SIZE * channels)
        val left = FloatArray(FFT_SIZE)
        val right = FloatArray(FFT_SIZE)
        val bands = FloatArray(VISUALIZER_BANDS)
        // Count shorts, never frames: read() may return an odd number, and
        // dividing that by the channel count would shift every later sample by
        // one slot, swapping left and right and spraying treble noise.
        var totalShorts = 0
        while (scope.isActive) {
            val read = recorder.read(chunk, totalShorts, chunk.size - totalShorts)
            if (read <= 0) {
                delay(20L)
                continue
            }
            totalShorts += read
            if (totalShorts < chunk.size) continue
            totalShorts = 0
            for (i in 0 until FFT_SIZE) {
                val base = i * channels
                left[i] = chunk[base] / 32_768f
                right[i] = if (stereo) chunk[base + 1] / 32_768f else left[i]
            }
            // Treble on the outsides, bass meeting in the middle.
            val leftOk = BandAnalyzer.fromPcmChannel(
                left,
                SAMPLE_RATE,
                bands,
                offset = 0,
                reversed = true,
            )
            val rightOk = BandAnalyzer.fromPcmChannel(
                right,
                SAMPLE_RATE,
                bands,
                offset = HALF_BANDS,
                reversed = false,
            )
            if (leftOk && rightOk) ProjectionAudio.publish(bands)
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
