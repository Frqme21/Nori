package frqme.isa.nori.wallpaper

import android.content.Context
import android.content.ContextWrapper
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import kotlin.math.PI
import kotlin.math.min

private const val LOW_PASS_ALPHA = 0.12f
private const val MAX_TILT_RADIANS = 0.35f

private fun Context.findParallaxLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findParallaxLifecycleOwner()
    else -> null
}

private fun wrapAngle(radians: Float): Float {
    val twoPi = (2f * PI).toFloat()
    return (((radians + PI.toFloat()) % twoPi + twoPi) % twoPi) - PI.toFloat()
}

/**
 * Gyroscope-driven wallpaper depth.
 *
 * The two offsets are snapshot states, but they are only read from
 * `Modifier.graphicsLayer` blocks. Sensor ticks therefore invalidate the
 * layer/draw phase instead of recomposing the launcher tree.
 */
class ParallaxController(context: Context) : SensorEventListener {
    val offsetX: MutableFloatState = mutableFloatStateOf(0f)
    val offsetY: MutableFloatState = mutableFloatStateOf(0f)

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val sensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    private var listening = false
    private var baselineValid = false
    private var basePitch = 0f
    private var baseRoll = 0f
    private var filteredPitch = 0f
    private var filteredRoll = 0f

    /** Called only from ON_START, and only while parallax is enabled. */
    fun startListening() {
        val manager = sensorManager
        val source = sensor
        if (manager == null || source == null || listening) return
        baselineValid = false
        basePitch = 0f
        baseRoll = 0f
        filteredPitch = 0f
        filteredRoll = 0f
        offsetX.floatValue = 0f
        offsetY.floatValue = 0f
        listening = runCatching {
            manager.registerListener(this, source, SensorManager.SENSOR_DELAY_GAME)
        }.getOrDefault(false)
    }

    /** Called from ON_STOP and whenever the user turns parallax off. */
    fun stopListening() {
        if (listening) {
            runCatching { sensorManager?.unregisterListener(this) }
            listening = false
        }
        baselineValid = false
        filteredPitch = 0f
        filteredRoll = 0f
        offsetX.floatValue = 0f
        offsetY.floatValue = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!listening || event.values.size < 4) return
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        SensorManager.getOrientation(orientation, rotationMatrix)

        // The first sample is the user's natural resting pose (desk, bed, etc).
        // Everything after that is measured relative to it, so the wallpaper
        // always starts centred instead of pinned to one edge.
        if (!baselineValid) {
            basePitch = orientation[1]
            baseRoll = orientation[2]
            baselineValid = true
            return
        }

        val pitchDelta = wrapAngle(orientation[1] - basePitch)
        val rollDelta = wrapAngle(orientation[2] - baseRoll)
        val targetPitch = min(1f, pitchDelta / MAX_TILT_RADIANS).coerceAtLeast(-1f)
        val targetRoll = min(1f, rollDelta / MAX_TILT_RADIANS).coerceAtLeast(-1f)

        filteredPitch += (targetPitch - filteredPitch) * LOW_PASS_ALPHA
        filteredRoll += (targetRoll - filteredRoll) * LOW_PASS_ALPHA

        offsetX.floatValue = -filteredRoll
        offsetY.floatValue = filteredPitch
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/**
 * Owns one controller and keeps the sensor registered only between ON_START
 * and ON_STOP. Toggling [enabled] unregisters it immediately, so a disabled
 * preference costs no sensor power at all.
 */
@Composable
fun rememberParallaxController(enabled: Boolean): ParallaxController {
    val context = LocalContext.current
    val controller = remember(context.applicationContext) {
        ParallaxController(context.applicationContext)
    }
    val owner = remember(context) { context.findParallaxLifecycleOwner() }

    DisposableEffect(controller, owner, enabled) {
        var active = false

        fun activate() {
            if (!enabled || active) return
            controller.startListening()
            active = true
        }

        fun deactivate() {
            if (!active) return
            controller.stopListening()
            active = false
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> activate()
                Lifecycle.Event.ON_STOP -> deactivate()
                else -> Unit
            }
        }

        if (owner != null) {
            owner.lifecycle.addObserver(observer)
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) activate()
        } else {
            // Previews have no Activity; behave as permanently started.
            activate()
        }

        onDispose {
            if (owner != null) owner.lifecycle.removeObserver(observer)
            deactivate()
        }
    }

    return controller
}
