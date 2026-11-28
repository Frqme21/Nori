package frqme.isa.nori.audio

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.audiofx.Visualizer
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.delay

private const val TAG = "VisualizerEngine"

/** Cava-style gravity: a transient snaps up, silence eases back down. */
private const val ATTACK = 0.62f
private const val DECAY = 0.13f
private const val PEAK_FALL = 0.0085f
private const val SNAP_EPSILON = 0.004f

/** -38 dBFS: below this the waveform is silence, not an FFT the HAL refuses. */
private const val WAVEFORM_SILENCE_POWER = 1.4e-4f

/** Music playing with flat bars for this long means the session is dead. */
private const val DEAD_SESSION_MS = 3_000L

enum class VisualizerStatus {
    /** No visualizer widget on the home screen, or the launcher is stopped. */
    IDLE,

    /** RECORD_AUDIO has not been granted yet. */
    NO_PERMISSION,

    /** The platform effect refused to start (in use by another app, no output mix). */
    UNAVAILABLE,
    RUNNING,
}

/**
 * Bands, peaks and status for the Visualizer widget.
 *
 * One instance is shared by every visualizer widget on the home screen: the
 * capture session is global, so a second one would only fight the first.
 */
@Stable
class VisualizerState internal constructor() {

    /** 0f..1f per band, low frequencies on the left. Exactly 0f when silent. */
    var bands by mutableStateOf(FloatArray(VISUALIZER_BANDS))
        internal set

    /** Slowly falling copy of [bands], drawn as peak-hold dots. */
    var peaks by mutableStateOf(FloatArray(VISUALIZER_BANDS))
        internal set

    /** Smoothed 20-120 Hz energy, drives the GLOW background. */
    var bass by mutableFloatStateOf(0f)
        internal set

    var status by mutableStateOf(VisualizerStatus.IDLE)
        internal set

    /** True when the FFT is dead on this device and bands come from PCM instead. */
    var waveformFallback by mutableStateOf(false)
        internal set

    /** MediaProjection capture is running and feeding the bands. */
    var projectionActive by mutableStateOf(false)
        internal set

    /** Session capture produced nothing while music plays: offer projection. */
    var projectionNeeded by mutableStateOf(false)
        internal set

    /** Requests RECORD_AUDIO; wired up by [rememberVisualizerState]. */
    internal var requestAudio: () -> Unit = {}

    /** Requests MediaProjection consent; wired up by [rememberVisualizerState]. */
    internal var requestProjection: () -> Unit = {}

    fun enableAudio() = requestAudio()

    fun enableSystemAudio() = requestProjection()

    internal fun reset() {
        bands = FloatArray(VISUALIZER_BANDS)
        peaks = FloatArray(VISUALIZER_BANDS)
        bass = 0f
    }
}

private val MEDIA_USAGES = intArrayOf(
    AudioAttributes.USAGE_MEDIA,
    AudioAttributes.USAGE_GAME,
)

/** `AudioPlaybackConfiguration.PLAYER_STATE_STARTED`, hidden in the public SDK. */
private const val PLAYER_STATE_STARTED = 2

/**
 * Reads playback through the platform [Visualizer].
 *
 * Session 0 (the global output mix) works on stock Android but is blocked
 * outright on Nothing OS, where players render through AAudio on their own
 * dynamic session. So a playback callback watches for a STARTED USAGE_MEDIA
 * player and re-attaches the effect to that player's session id, falling back
 * to a PCM read of the waveform if the FFT stays silent.
 */
private class SessionCapture(private val context: Context) {

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val targets = FloatArray(VISUALIZER_BANDS)

    private var visualizer: Visualizer? = null
    private var attachedSession = 0
    private var waveform = ByteArray(0)
    private var waveformSize = 0

    @Volatile
    private var lastFrameNanos = 0L

    @Volatile
    private var lastWaveformNanos = 0L

    @Volatile
    private var listening = false

    @Volatile
    var waveformFallback = false
        private set

    @Volatile
    var attachedToApp = false
        private set

    private val playbackCallback = object : AudioManager.AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) {
            val media = configs.firstOrNull(::isPlayingMedia)
            if (media == null) {
                // Nothing is playing: drop a dead app session and go back to the
                // output mix so the next track is picked up again.
                if (attachedToApp) openSession(0)
                return
            }
            val sessionId = sessionIdOf(media) ?: return
            if (sessionId != attachedSession) attach(sessionId)
        }
    }

    private val fftListener = object : Visualizer.OnDataCaptureListener {
        override fun onWaveFormDataCapture(
            visualizer: Visualizer?,
            waveform: ByteArray?,
            samplingRate: Int,
        ) {
            if (waveform != null) storeWaveform(waveform)
        }

        override fun onFftDataCapture(
            visualizer: Visualizer?,
            fft: ByteArray?,
            samplingRate: Int,
        ) {
            if (fft == null || fft.size < 32) return
            update(fft, samplingRate)
        }
    }

    @Synchronized
    fun start(): VisualizerStatus {
        release()
        if (!hasAudioPermission(context)) return VisualizerStatus.NO_PERMISSION
        val opened = openSession(0)
        // Prefer a real app session when one is readable. A failed attach leaves
        // the output-mix attachment untouched.
        attachToActiveMedia()
        if (!listening && audioManager != null) {
            val handler = Handler(Looper.getMainLooper())
            listening = runCatching {
                audioManager.registerAudioPlaybackCallback(playbackCallback, handler)
            }.isSuccess
        }
        return if (opened || visualizer != null) VisualizerStatus.RUNNING else VisualizerStatus.UNAVAILABLE
    }

    @Synchronized
    fun stop() {
        release()
        if (listening && audioManager != null) {
            runCatching { audioManager.unregisterAudioPlaybackCallback(playbackCallback) }
        }
        listening = false
    }

    /** Copies the newest bands, or silence when no frame is recent. */
    @Synchronized
    fun copyInto(out: FloatArray) {
        val last = lastFrameNanos
        if (last == 0L || System.nanoTime() - last > CAPTURE_STALE_NANOS) {
            out.fill(0f)
        } else {
            targets.copyInto(out)
        }
    }

    private fun release() {
        val session = visualizer
        visualizer = null
        attachedSession = -1
        attachedToApp = false
        targets.fill(0f)
        waveformSize = 0
        lastFrameNanos = 0L
        lastWaveformNanos = 0L
        waveformFallback = false
        if (session != null) {
            runCatching { session.setEnabled(false) }
            runCatching { session.release() }
        }
    }

    /** Session 0 first: it needs no per-app lookup and works on stock Android. */
    @Synchronized
    private fun attachToActiveMedia(): Boolean {
        val manager = audioManager ?: return false
        val configs = runCatching { manager.activePlaybackConfigurations }.getOrNull() ?: return false
        for (config in configs) {
            if (!isPlayingMedia(config)) continue
            val sessionId = sessionIdOf(config) ?: continue
            if (openSession(sessionId)) return true
        }
        return false
    }

    @Synchronized
    private fun attach(sessionId: Int) {
        if (sessionId <= 0 || sessionId == attachedSession) return
        openSession(sessionId)
    }

    @Synchronized
    private fun openSession(sessionId: Int): Boolean {
        val session = runCatching { Visualizer(sessionId) }.onFailure {
            Log.e(TAG, "Visualizer($sessionId) refused", it)
        }.getOrNull() ?: return false
        if (!configure(session)) {
            runCatching { session.release() }
            return false
        }
        val previous = visualizer
        visualizer = session
        attachedSession = sessionId
        attachedToApp = sessionId != 0
        lastFrameNanos = 0L
        if (previous != null && previous !== session) {
            runCatching { previous.setEnabled(false) }
            runCatching { previous.release() }
        }
        return true
    }

    private fun configure(session: Visualizer): Boolean = try {
        val size = Visualizer.getCaptureSizeRange().last()
        session.setCaptureSize(size)
        // Without normalized scaling a lot of devices report tiny raw
        // magnitudes that sit under any sane dB floor and look flat.
        runCatching { session.setScalingMode(Visualizer.SCALING_MODE_NORMALIZED) }
        runCatching { session.setMeasurementMode(Visualizer.MEASUREMENT_MODE_NONE) }
        waveform = ByteArray(size)
        waveformSize = 0
        session.setDataCaptureListener(
            // The platform caps capture near 20 Hz; the frame loop interpolates
            // between frames at the display refresh rate.
            fftListener,
            Visualizer.getMaxCaptureRate(),
            true,
            true,
        )
        val enabled = session.setEnabled(true)
        if (enabled != Visualizer.SUCCESS) {
            Log.e(TAG, "Visualizer refused to enable: $enabled")
            false
        } else {
            true
        }
    } catch (e: Exception) {
        Log.e(TAG, "Visualizer failed to configure", e)
        false
    }

    @Synchronized
    private fun storeWaveform(samples: ByteArray) {
        val size = minOf(samples.size, waveform.size)
        if (size <= 0) return
        samples.copyInto(waveform, 0, 0, size)
        waveformSize = size
        lastWaveformNanos = System.nanoTime()
    }

    @Synchronized
    private fun update(fft: ByteArray, samplingRate: Int) {
        val rate = if (samplingRate > 0) samplingRate else 44_100
        // Some HALs report a clean all-zero FFT while audio plays; the waveform
        // still carries PCM, so run it through the same band analyzer.
        if (fft.all { it == 0.toByte() }) {
            if (updateFromWaveform(rate)) {
                waveformFallback = true
                lastFrameNanos = System.nanoTime()
            }
            return
        }
        waveformFallback = false
        if (BandAnalyzer.fromVisualizerFft(fft, rate, targets)) {
            lastFrameNanos = System.nanoTime()
        }
    }

    private fun updateFromWaveform(rate: Int): Boolean {
        val size = waveformSize
        if (size < 64 || Integer.bitCount(size) != 1) return false
        if (System.nanoTime() - lastWaveformNanos > CAPTURE_STALE_NANOS) return false
        val samples = FloatArray(size)
        var power = 0f
        for (i in 0 until size) {
            // 8-bit unsigned PCM centred on 128.
            val sample = ((waveform[i].toInt() and 0xFF) - 128) / 128f
            samples[i] = sample
            power += sample * sample
        }
        if (power / size < WAVEFORM_SILENCE_POWER) return false
        // The waveform is a mono mix, so mirror its bands into both halves.
        val half = FloatArray(HALF_BANDS)
        if (!BandAnalyzer.fromPcmChannel(samples, rate, half, offset = 0, reversed = false)) {
            return false
        }
        BandAnalyzer.mirrorCenterOut(half, targets)
        return true
    }
}

/**
 * Whether the configuration is a started media player.
 *
 * `getPlayerState()` is stripped from the public SDK, so it is probed
 * reflectively; an unknown state counts as playing because the callback only
 * fires on player transitions.
 */
private fun isPlayingMedia(config: AudioPlaybackConfiguration): Boolean {
    if (config.audioAttributes.usage !in MEDIA_USAGES) return false
    val state = runCatching {
        config.javaClass.getMethod("getPlayerState").invoke(config) as? Int
    }.getOrNull()
    return state == null || state == PLAYER_STATE_STARTED
}

/**
 * A player's audio session id.
 *
 * The public [AudioPlaybackConfiguration] surface has no accessor at all —
 * audio session ids are not part of the app SDK — so the hidden accessor and
 * field are probed and simply fail closed when the platform hides them.
 * Nothing here is load-bearing: when it returns null the engine keeps session 0
 * and the projection path takes over.
 */
private fun sessionIdOf(config: AudioPlaybackConfiguration): Int? {
    runCatching {
        val value = config.javaClass.getMethod("getAudioSessionId").invoke(config) as? Int
        if (value != null && value > 0) return value
    }
    for (name in arrayOf("mAudioSessionId", "audioSessionId")) {
        runCatching {
            val field = config.javaClass.getDeclaredField(name)
            field.isAccessible = true
            val value = field.get(config) as? Int
            if (value != null && value > 0) return value
        }
    }
    return null
}

internal fun hasAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}

/**
 * Drives the shared [VisualizerState].
 *
 * [enabled] should be true only while a visualizer widget is on the home grid.
 * The capture session is created on ON_START and released on ON_STOP, which is
 * also what happens when the screen turns off, so the widget costs nothing in
 * the background.
 */
@Composable
fun rememberVisualizerState(enabled: Boolean): VisualizerState {
    val context = LocalContext.current
    val state = remember { VisualizerState() }
    val capture = remember { SessionCapture(context) }
    val owner = remember(context) { context.findLifecycleOwner() }

    var permissionTick by remember { mutableIntStateOf(0) }
    var granted by remember { mutableStateOf(hasAudioPermission(context)) }
    var resumed by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { permissionTick++ }
    state.requestAudio = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }

    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            PlaybackCaptureService.start(context, result.resultCode, data)
        }
    }
    state.requestProjection = {
        val manager = context.getSystemService(MediaProjectionManager::class.java)
        val intent = runCatching { manager?.createScreenCaptureIntent() }.getOrNull()
        if (intent != null) projectionLauncher.launch(intent)
    }

    // Arm the engine the moment RECORD_AUDIO lands instead of waiting for the
    // next ON_START, which a permission dialog does not always produce.
    LaunchedEffect(permissionTick) {
        granted = hasAudioPermission(context)
    }

    DisposableEffect(owner) {
        if (owner == null) {
            resumed = true
            return@DisposableEffect onDispose {}
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> resumed = true
                Lifecycle.Event.ON_STOP -> resumed = false
                Lifecycle.Event.ON_RESUME -> permissionTick++
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val capturing = enabled && resumed && granted

    DisposableEffect(enabled, resumed, granted) {
        val status = when {
            !enabled -> VisualizerStatus.IDLE
            !granted -> VisualizerStatus.NO_PERMISSION
            !resumed -> VisualizerStatus.IDLE
            else -> capture.start()
        }
        state.status = status
        if (status != VisualizerStatus.RUNNING) state.reset()
        onDispose {
            capture.stop()
            state.waveformFallback = false
            state.reset()
        }
    }

    // The projection service outlives the widget unless it is torn down here.
    DisposableEffect(enabled) {
        if (!enabled) {
            PlaybackCaptureService.stop(context)
            ProjectionAudio.markRunning(false)
        }
        onDispose {}
    }

    // Decides when system capture is worth offering: the session is dead but
    // something is actually playing.
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        val audioManager = context.getSystemService(AudioManager::class.java)
        var silentSince = 0L
        while (true) {
            delay(1_000L)
            state.projectionActive = ProjectionAudio.running
            val musicActive = audioManager?.isMusicActive == true
            val hasSignal = state.bands.any { it > 0.02f }
            if (!musicActive || hasSignal) {
                silentSince = 0L
            } else if (silentSince == 0L) {
                silentSince = System.currentTimeMillis()
            }
            val deadSession = silentSince != 0L &&
                System.currentTimeMillis() - silentSince > DEAD_SESSION_MS
            state.projectionNeeded = !state.projectionActive &&
                (state.status == VisualizerStatus.UNAVAILABLE || deadSession)
        }
    }

    LaunchedEffect(capturing) {
        if (!capturing) return@LaunchedEffect
        val targets = FloatArray(VISUALIZER_BANDS)
        val current = FloatArray(VISUALIZER_BANDS)
        val peaks = FloatArray(VISUALIZER_BANDS)
        while (true) {
            withFrameNanos {
                // Projection capture wins when it has a fresh frame.
                if (!ProjectionAudio.copyInto(targets)) capture.copyInto(targets)
                for (i in 0 until VISUALIZER_BANDS) {
                    val now = current[i]
                    val target = targets[i]
                    val step = if (target > now) ATTACK else DECAY
                    val next = now + (target - now) * step
                    current[i] = if (next < SNAP_EPSILON) 0f else next
                    peaks[i] = if (current[i] >= peaks[i]) {
                        current[i]
                    } else {
                        (peaks[i] - PEAK_FALL).coerceAtLeast(0f)
                    }
                }
                state.bands = current.copyOf()
                state.peaks = peaks.copyOf()
                // Stereo layout is treble at the edges, bass in the middle:
                // the two centre bass bands of each channel.
                var lowSum = 0f
                for (i in 18..21) lowSum += current[i]
                state.bass = lowSum / 4f
            }
            state.waveformFallback = capture.waveformFallback
        }
    }

    DisposableEffect(Unit) {
        onDispose { capture.stop() }
    }

    return state
}
