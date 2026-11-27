package frqme.isa.nori.drawer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class DrawerPhase { CLOSED, OPENING, OPEN, CLOSING }

/**
 * Spring-backed drawer progress. A swipe scrubs the same 0..1 value that
 * drives the sheet translation and wallpaper blur, so the
 * gesture stays glued to the thumb at any velocity.
 */
class DrawerController(
    private val scope: CoroutineScope,
) {
    val progress = Animatable(0f)
    var phase by mutableStateOf(DrawerPhase.CLOSED)
        private set

    private var scrubJob: Job? = null
    private var settleJob: Job? = null
    private var lastScrubTarget = 0f

    private fun cancelScrub() {
        scrubJob?.cancel()
        scrubJob = null
    }

    private fun cancelSettle() {
        settleJob?.cancel()
        settleJob = null
    }

    fun open() {
        if (phase == DrawerPhase.OPEN) return
        cancelScrub()
        cancelSettle()
        lastScrubTarget = 1f
        phase = DrawerPhase.OPENING
        settleJob = scope.launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = 0.84f,
                ),
            )
            progress.snapTo(1f)
            phase = DrawerPhase.OPEN
        }
    }

    fun close(onClosed: () -> Unit = {}) {
        if (phase == DrawerPhase.CLOSED) {
            onClosed()
            return
        }
        cancelScrub()
        cancelSettle()
        lastScrubTarget = 0f
        phase = DrawerPhase.CLOSING
        settleJob = scope.launch {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMedium,
                    dampingRatio = 0.9f,
                ),
            )
            progress.snapTo(0f)
            phase = DrawerPhase.CLOSED
            onClosed()
        }
    }

    /** Direct thumb tracking — no animation, so it follows velocity exactly. */
    fun scrub(fraction: Float) {
        val target = fraction.coerceIn(0f, 1f)
        cancelSettle()
        cancelScrub()
        // Compare against the previous scrub target, not the Animatable value:
        // snapTo is dispatched, so reading progress here lags a fast drag.
        phase = if (target >= lastScrubTarget) DrawerPhase.OPENING else DrawerPhase.CLOSING
        lastScrubTarget = target
        scrubJob = scope.launch {
            progress.snapTo(target)
        }
    }

    /** Predictive back fraction (0 = just started, 1 = committed). */
    fun onBackProgress(fraction: Float) {
        cancelSettle()
        cancelScrub()
        phase = DrawerPhase.CLOSING
        scrubJob = scope.launch {
            progress.snapTo((1f - fraction).coerceIn(0f, 1f))
        }
    }

    /** Back gesture was cancelled — spring the drawer back open. */
    fun cancelBack() {
        cancelSettle()
        cancelScrub()
        phase = DrawerPhase.OPEN
        settleJob = scope.launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.84f),
            )
            progress.snapTo(1f)
        }
    }
}

@Composable
fun rememberDrawerController(): DrawerController {
    val scope = rememberCoroutineScope()
    return remember(scope) { DrawerController(scope) }
}
