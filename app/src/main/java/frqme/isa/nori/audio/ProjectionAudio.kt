package frqme.isa.nori.audio

/** Frames older than this mean nothing is actually playing. */
internal const val CAPTURE_STALE_NANOS = 260_000_000L

/**
 * Bridge between [PlaybackCaptureService] and the widget.
 *
 * The service publishes band targets from its own thread; the frame loop reads
 * them without ever touching the audio thread.
 */
internal object ProjectionAudio {

    private val lock = Any()
    private val bands = FloatArray(VISUALIZER_BANDS)
    private var lastFrameNanos = 0L

    @Volatile
    var running = false
        private set

    fun markRunning(value: Boolean) {
        running = value
        if (!value) clear()
    }

    fun publish(source: FloatArray) {
        synchronized(lock) {
            source.copyInto(bands)
            lastFrameNanos = System.nanoTime()
        }
    }

    /** Copies the newest captured bands; false when there is no fresh frame. */
    fun copyInto(out: FloatArray): Boolean {
        synchronized(lock) {
            val last = lastFrameNanos
            if (last == 0L || System.nanoTime() - last > CAPTURE_STALE_NANOS) {
                out.fill(0f)
                return false
            }
            bands.copyInto(out)
            return true
        }
    }

    fun clear() {
        synchronized(lock) {
            bands.fill(0f)
            lastFrameNanos = 0L
        }
    }
}
