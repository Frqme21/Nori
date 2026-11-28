package frqme.isa.nori.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin

/** Enough resolution for a 2x4 cell widget without crowding a 2x1 strip. */
const val VISUALIZER_BANDS = 40

/** Bands are laid out logarithmically from 20 Hz on the left to 16 kHz right. */
private const val BAND_MIN_HZ = 20f
private const val BAND_MAX_HZ = 16_000f

internal val BAND_EDGES: FloatArray = FloatArray(VISUALIZER_BANDS + 1) { index ->
    BAND_MIN_HZ * (BAND_MAX_HZ / BAND_MIN_HZ).pow(index / VISUALIZER_BANDS.toFloat())
}

/** PCM maps -52 dBFS to a flat bar and -6 dBFS to full height. */
private const val PCM_FLOOR_DB = -52f
private const val PCM_TOP_DB = -6f

/** Treble tilt: +35% toward the right edge, so hi-hats are not swallowed. */
private const val TREBLE_TILT = 0.35f

/** Per-frame low-end normalization target and its ceiling. */
private const val BASS_TARGET = 0.92f
private const val BASS_MAX_GAIN = 1.6f
private const val BASS_BANDS = 6
private const val BASS_TAPER_BANDS = 10f

/**
 * The one place that turns audio into the widget's 40 bands.
 *
 * Both capture paths end up here: the platform Visualizer's FFT bytes, and raw
 * PCM from AudioPlaybackCapture. PCM is windowed and run through a real radix-2
 * FFT, then rescaled to the same 0..128 magnitude space the Visualizer bytes
 * use so a single [level] curve and one gravity pipeline serve both.
 */
internal object BandAnalyzer {

    /** Visualizer [android.media.audiofx.Visualizer.getFft] bytes to bands. */
    fun fromVisualizerFft(fft: ByteArray, sampleRate: Int, out: FloatArray): Boolean {
        val bins = fft.size / 2
        if (bins < 4) return false
        val rate = if (sampleRate > 0) sampleRate.toFloat() else 44_100f
        val binHz = rate / fft.size
        for (band in 0 until VISUALIZER_BANDS) {
            val low = (BAND_EDGES[band] / binHz).toInt().coerceIn(1, bins - 2)
            val high = (BAND_EDGES[band + 1] / binHz).toInt().coerceIn(low + 1, bins - 1)
            var peak = 0f
            var bin = low
            while (bin <= high) {
                // fft[0] is DC, fft[1] is Nyquist, then (real, imaginary) pairs.
                val magnitude = hypot(
                    fft[bin * 2].toFloat(),
                    fft[bin * 2 + 1].toFloat(),
                )
                if (magnitude > peak) peak = magnitude
                bin++
            }
            out[band] = level(peak)
        }
        return true
    }

    /**
     * Mono PCM in -1f..1f to bands. [samples] must be a power-of-two length;
     * extra trailing samples should be zeroed by the caller.
     */
    fun fromPcm(samples: FloatArray, sampleRate: Int, out: FloatArray): Boolean {
        val n = samples.size
        if (n < 64 || Integer.bitCount(n) != 1) return false
        val rate = if (sampleRate > 0) sampleRate.toFloat() else 44_100f
        val real = FloatArray(n)
        val imaginary = FloatArray(n)
        for (i in 0 until n) {
            // Hann keeps the leakage from smearing bass energy across bands.
            real[i] = samples[i] * (0.5f - 0.5f * cos(2.0 * PI * i / (n - 1)).toFloat())
        }
        fft(real, imaginary)

        // Full scale is N/2 complex bins, so a full-scale sine lands at -6 dBFS
        // once the Hann window halves it. Dividing by N/2 keeps the whole
        // spectrum well under the old saturating scale.
        val reference = n / 2f
        val bins = n / 2
        val binHz = rate / n
        for (band in 0 until VISUALIZER_BANDS) {
            val low = (BAND_EDGES[band] / binHz).toInt().coerceIn(1, bins - 2)
            val high = (BAND_EDGES[band + 1] / binHz).toInt().coerceIn(low + 1, bins - 1)
            var peak = 0f
            var bin = low
            while (bin <= high) {
                val magnitude = hypot(real[bin], imaginary[bin])
                if (magnitude > peak) peak = magnitude
                bin++
            }
            out[band] = dbfsLevel(peak / reference)
        }
        shapeBands(out)
        return true
    }

    /** dBFS against the -52..-6 window, so music sits mid-scale instead of 1.0. */
    private fun dbfsLevel(normalized: Float): Float {
        if (normalized <= 0.0001f) return 0f
        val db = 20f * log10(normalized)
        return ((db - PCM_FLOOR_DB) / (PCM_TOP_DB - PCM_FLOOR_DB)).coerceIn(0f, 1f)
    }

    /**
     * Treble tilt plus a gentle per-frame low-end normalization.
     *
     * Both are multiplicative, so silence stays exactly 0f: no bar lifts off
     * the floor when nothing is playing.
     */
    private fun shapeBands(out: FloatArray) {
        var bassPeak = 0f
        for (band in 0 until BASS_BANDS) {
            if (out[band] > bassPeak) bassPeak = out[band]
        }
        val bassGain = if (bassPeak > 0.08f) {
            (BASS_TARGET / bassPeak).coerceIn(1f, BASS_MAX_GAIN)
        } else {
            1f
        }
        for (band in out.indices) {
            val tilt = 1f + TREBLE_TILT * band / (VISUALIZER_BANDS - 1f)
            val bassWeight = (1f - band / BASS_TAPER_BANDS).coerceIn(0f, 1f)
            val boost = 1f + (bassGain - 1f) * bassWeight
            out[band] = (out[band] * tilt * boost).coerceIn(0f, 1f)
        }
    }

    /** Raw 8-bit signed magnitude to a 0f..1f bar height on a -60 dB floor. */
    fun level(magnitude: Float): Float {
        if (magnitude <= 0.5f) return 0f
        val db = 20f * log10(magnitude / 128f)
        return ((db + 60f) / 60f).coerceIn(0f, 1f)
    }

    /** In-place iterative radix-2 Cooley-Tukey. */
    private fun fft(real: FloatArray, imaginary: FloatArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j or bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imaginary[i]
                imaginary[i] = imaginary[j]
                imaginary[j] = ti
            }
        }
        var length = 2
        while (length <= n) {
            val angle = -2.0 * PI / length
            val stepR = cos(angle).toFloat()
            val stepI = sin(angle).toFloat()
            val half = length / 2
            var base = 0
            while (base < n) {
                var curR = 1f
                var curI = 0f
                for (k in 0 until half) {
                    val upper = base + k
                    val lower = upper + half
                    val tr = real[lower] * curR - imaginary[lower] * curI
                    val ti = real[lower] * curI + imaginary[lower] * curR
                    real[lower] = real[upper] - tr
                    imaginary[lower] = imaginary[upper] - ti
                    real[upper] += tr
                    imaginary[upper] += ti
                    val nextR = curR * stepR - curI * stepI
                    curI = curR * stepI + curI * stepR
                    curR = nextR
                }
                base += length
            }
            length = length shl 1
        }
    }
}
