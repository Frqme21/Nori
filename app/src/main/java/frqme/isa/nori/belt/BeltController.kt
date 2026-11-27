package frqme.isa.nori.belt

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class BeltPhase { CLOSED, OPENING, OPEN, CLOSING }

/**
 * Drives the long-press zoom-out / tilt as a single spring-backed progress
 * value so the home layer and the belt always move in lockstep.
 */
class BeltController(
    private val scope: CoroutineScope,
) {
    val progress = Animatable(0f)
    var phase by mutableStateOf(BeltPhase.CLOSED)
        private set

    fun open() {
        if (phase != BeltPhase.CLOSED) return
        phase = BeltPhase.OPENING
        scope.launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = 0.82f,
                ),
            )
            phase = BeltPhase.OPEN
        }
    }

    fun close(onClosed: () -> Unit = {}) {
        if (phase == BeltPhase.CLOSED) {
            onClosed()
            return
        }
        phase = BeltPhase.CLOSING
        scope.launch {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMedium,
                    dampingRatio = 0.9f,
                ),
            )
            phase = BeltPhase.CLOSED
            onClosed()
        }
    }

    /** Predictive back fraction (0 = just started, 1 = committed). */
    fun onBackProgress(fraction: Float) {
        scope.launch {
            progress.snapTo((1f - fraction).coerceIn(0f, 1f))
        }
    }

    /** Back gesture was cancelled — spring the belt back open. */
    fun cancelBack() {
        if (phase != BeltPhase.CLOSING) return
        phase = BeltPhase.OPEN
        scope.launch {
            progress.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.82f))
        }
    }
}

@Composable
fun rememberBeltController(): BeltController {
    val scope = rememberCoroutineScope()
    return remember(scope) { BeltController(scope) }
}
