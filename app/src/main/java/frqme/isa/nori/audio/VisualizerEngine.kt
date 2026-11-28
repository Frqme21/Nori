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
import kotlin.math.abs
import kotlinx.coroutines.delay

private const val TAG = "VisualizerEngine"

/** Cava-style gravity: a transient snaps up, silence eases back down. */
private const val ATTACK = 0.62f
private const val DECAY = 0.13f
private const val PEAK_FALL = 0.0085f
private const val SNAP_EPSILON = 0.004f

/** Auto-gain (cava "autosens"): quiet signals are boosted, clipping is tamed. */
private const val AGC_TARGET = 0.9f
private const val AGC_GATE = 0.03f
private const val AGC_RELEASE = 0.9985f
private const val AGC_MIN_GAIN = 0.8f
private const val AGC_MAX_GAIN = 4f

/** -38 dBFS: below this the waveform is silence, not an FFT the HAL refuses. */
private const val WAVEFORM_SILENCE_POWER = 1.4e-4f

/** Music playing with flat bars for this long means the effect went dead. */
private const val RECOVER_AFTER_MS = 2_000L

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
    /** 0f..1f per band: treble at both edges, bass in the centre. Exactly 0f when silent. */
    var bands by mutableStateOf(FloatArray(VISUALIZER_BANDS))
    internal set

    /** Slowly falling copy of [bands], drawn as peak-hold dots. */
    var peaks by mutableStateOf(FloatArray(VISUALIZER_BANDS))
    internal set

    /** Smoothed bass energy, drives the GLOW background. */
    var bass by mutableFloatStateOf(0f)
    internal set

    var status by mutableStateOf(VisualizerStatus.IDLE)
    internal set

    /** True when the FFT is dead on this device and bands come from PCM instead. */
    var waveformFallback by mutableStateOf(false)
    internal set

    /** MediaProjection capture is running and feeding the bands (opt-in, unused by default). */
    var projectionActive by mutableStateOf(false)
    internal set

    /** Never set: the share-screen prompt is no longer offered automatically. */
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
 * Session 0 (the global output mix) is the primary source. If it goes quiet
 * while music is playing, [recover] re-opens the effect and rotates through
 * session 0 and any per-app session ids the platform exposes, so a dead effect
 * heals itself instead of staying flat until the app restarts.
 */
private class SessionCapture(private val context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
        private val targets = FloatArray(VISUALIZER_BANDS)
        private var visualizer: Visualizer? = null
            private var attachedSession = -1
            private var rotation = 0
            private var waveform = ByteArray(0)
            private var waveformSize = 0

            @Volatile
            private var lastFrameNanos = 0L

            @Volatile
            private var lastWaveformNanos = 0L

            @Volatile
            private var lastLogMs = 0L

            @Volatile
            var waveformFallback = false
            private set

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
                    var opened = openSession(0)
                    if (!opened) {
                        for (id in activeSessionIds()) {
                            if (openSession(id)) {
                                opened = true
                                break
                            }
                        }
                    }
                    return if (opened) VisualizerStatus.RUNNING else VisualizerStatus.UNAVAILABLE
            }

            @Synchronized
            fun stop() {
                release()
            }

            /**
             * Re-opens the effect, rotating through candidate sessions. Returns true
             * when an effect is attached afterwards.
             */
            @Synchronized
            fun recover(): Boolean {
                if (!hasAudioPermission(context)) return false
                    val candidates = (listOf(0) + activeSessionIds()).distinct()
                    rotation = (rotation + 1) % candidates.size
                    val session = candidates[rotation]
                    Log.i(TAG, "Recovering: re-opening session $session (candidates=$candidates)")
                    openSession(session)
                    return visualizer != null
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

            private fun activeSessionIds(): List<Int> {
                val manager = audioManager ?: return emptyList()
                val configs = runCatching { manager.activePlaybackConfigurations }.getOrNull()
                ?: return emptyList()
                return configs.filter(::isPlayingMedia).mapNotNull(::sessionIdOf).distinct()
            }

            /** Releases whatever is attached first, then opens [sessionId] from a clean slate. */
            @Synchronized
            private fun openSession(sessionId: Int): Boolean {
                release()
                val session = runCatching { Visualizer(sessionId) }.onFailure {
                    Log.e(TAG, "Visualizer($sessionId) refused", it)
                }.getOrNull() ?: return false
                if (!configure(session)) {
                    runCatching { session.release() }
                    return false
                }
                visualizer = session
                attachedSession = sessionId
                Log.i(TAG, "Visualizer attached to session $sessionId")
                return true
            }

            private fun configure(session: Visualizer): Boolean = try {
                // Session 0 is a shared effect: a fresh handle can already report
                // STATE_ENABLED, and setCaptureSize() throws unless it is INITIALIZED.
                if (session.enabled) {
                    val result = session.setEnabled(false)
                    Log.i(TAG, "Effect was already enabled, disable -> $result")
                }
                // A failed resize must not abort setup: use whatever size the effect has.
                runCatching { session.setCaptureSize(Visualizer.getCaptureSizeRange().last()) }
                .onFailure { Log.w(TAG, "setCaptureSize failed, keeping current size", it) }
                val size = session.captureSize
                runCatching { session.setScalingMode(Visualizer.SCALING_MODE_NORMALIZED) }
                runCatching { session.setMeasurementMode(Visualizer.MEASUREMENT_MODE_NONE) }
                waveform = ByteArray(size)
                waveformSize = 0
                session.setDataCaptureListener(fftListener, Visualizer.getMaxCaptureRate(), true, true)
                val enabled = session.setEnabled(true)
                Log.i(TAG, "setEnabled(true) -> $enabled (0=ok, -2=already exists, -3=invalid op), captureSize=$size")
                enabled == Visualizer.SUCCESS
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
                // BandAnalyzer normalizes the milliHertz rate the Visualizer reports.
                val allZero = fft.all { it == 0.toByte() }
                if (allZero) {
                    if (updateFromWaveform(samplingRate)) {
                        waveformFallback = true
                        lastFrameNanos = System.nanoTime()
                    }
                } else {
                    waveformFallback = false
                    if (BandAnalyzer.fromVisualizerFft(fft, samplingRate, targets)) {
                        lastFrameNanos = System.nanoTime()
                    }
                }
                logStats(fft, samplingRate, allZero)
            }

            private fun logStats(fft: ByteArray, samplingRate: Int, allZero: Boolean) {
                val now = System.currentTimeMillis()
                if (now - lastLogMs < 2_000L) return
                    lastLogMs = now
                    var peak = 0
                    for (b in fft) peak = maxOf(peak, abs(b.toInt()))
                        var maxBand = 0f
                        for (t in targets) if (t > maxBand) maxBand = t
                            Log.i(
                                TAG,
                                "session=$attachedSession rate=$samplingRate fftBytes=${fft.size} " +
                                "fftPeak=$peak allZero=$allZero maxBand=$maxBand fallback=$waveformFallback",
                            )
            }

            private fun updateFromWaveform(samplingRate: Int): Boolean {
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
                            if (!BandAnalyzer.fromPcmChannel(samples, samplingRate, half, offset = 0, reversed = false)) {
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
 * reflectively; an unknown state counts as playing.
 */
private fun isPlayingMedia(config: AudioPlaybackConfiguration): Boolean {
    if (config.audioAttributes.usage !in MEDIA_USAGES) return false
        val state = runCatching {
            config.javaClass.getMethod("getPlayerState").invoke(config) as? Int
        }.getOrNull()
        return state == null || state == PLAYER_STATE_STARTED
}

/**
 * A player's audio session id, probed through hidden accessors that simply
 * fail closed when the platform hides them. Only used as a recovery candidate.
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

    // Opt-in only: nothing in the widget offers this automatically any more.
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

    // A leftover projection service (from an earlier opt-in) is torn down with the widget.
    DisposableEffect(enabled) {
        if (!enabled) {
            PlaybackCaptureService.stop(context)
            ProjectionAudio.markRunning(false)
        }
        onDispose {}
    }

    // Watchdog: music is playing but the bars have been flat, so the effect is
    // probably dead (route change, focus change, HAL hiccup). Re-open it.
    LaunchedEffect(capturing) {
        if (!capturing) return@LaunchedEffect
            val audioManager = context.getSystemService(AudioManager::class.java)
            var silentSince = 0L
            while (true) {
                delay(1_000L)
                state.projectionActive = ProjectionAudio.running
                val musicActive = audioManager?.isMusicActive == true
                val hasSignal = state.bands.any { it > 0.02f }
                if (!musicActive || hasSignal) {
                    silentSince = 0L
                    continue
                }
                val now = System.currentTimeMillis()
                if (silentSince == 0L) {
                    silentSince = now
                } else if (now - silentSince > RECOVER_AFTER_MS) {
                    val attached = capture.recover()
                    if (attached && state.status == VisualizerStatus.UNAVAILABLE) {
                        state.status = VisualizerStatus.RUNNING
                    }
                    silentSince = now
                }
            }
    }

    LaunchedEffect(capturing) {
        if (!capturing) return@LaunchedEffect
            val targets = FloatArray(VISUALIZER_BANDS)
            val current = FloatArray(VISUALIZER_BANDS)
            val peaks = FloatArray(VISUALIZER_BANDS)
            var autoPeak = 0f
            while (true) {
                withFrameNanos {
                    // Projection capture wins when it has a fresh frame (opt-in only).
                    if (!ProjectionAudio.copyInto(targets)) capture.copyInto(targets)

                        // Auto-gain: track the recent loudest band and scale to it.
                        var frameMax = 0f
                        for (t in targets) if (t > frameMax) frameMax = t
                            autoPeak = if (frameMax > autoPeak) frameMax else autoPeak * AGC_RELEASE
                            val gain = if (autoPeak > AGC_GATE) {
                                (AGC_TARGET / autoPeak).coerceIn(AGC_MIN_GAIN, AGC_MAX_GAIN)
                            } else {
                                1f
                            }

                            for (i in 0 until VISUALIZER_BANDS) {
                                val now = current[i]
                                val target = (targets[i] * gain).coerceIn(0f, 1f)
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
                            // Treble at the edges, bass in the middle: the four centre bands.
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
