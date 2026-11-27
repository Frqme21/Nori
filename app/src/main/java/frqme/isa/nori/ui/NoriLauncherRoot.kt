package frqme.isa.nori.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import frqme.isa.nori.belt.BeltPhase
import frqme.isa.nori.belt.SelectionRipple
import frqme.isa.nori.belt.TiltDirection
import frqme.isa.nori.belt.TiltedBelt
import frqme.isa.nori.belt.rememberBeltController
import frqme.isa.nori.wallpaper.PaletteExtractor
import frqme.isa.nori.wallpaper.WallpaperCanvas
import frqme.isa.nori.wallpaper.seedPresets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Root launcher surface. Phase 2 adds the long-press tilted belt on top of
 * the Phase 1 wallpaper canvas; later phases slot the home grid and drawer
 * into the same transformable layer.
 */
@Composable
fun NoriLauncherRoot(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val presets = remember { seedPresets() }
    val controller = rememberBeltController()

    var activeIndex by remember { mutableIntStateOf(0) }
    var rippleTrigger by remember { mutableIntStateOf(0) }
    var rippleColor by remember { mutableStateOf(Color.White) }
    val activePreset = presets[activeIndex]
    // Flip to TiltDirection.LEFT here when a settings toggle is added.
    val tilt = TiltDirection.RIGHT

    val palette by produceState(initialValue = emptyList<Int>(), key1 = context, key2 = activePreset) {
        value = withContext(Dispatchers.Default) {
            PaletteExtractor.forPreset(context, activePreset)
        }
    }
    val accent by animateColorAsState(
        targetValue = palette.firstOrNull()?.let { Color(it) } ?: Color.White,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "belt-accent",
    )

    PredictiveBackHandler(enabled = controller.phase != BeltPhase.CLOSED) { events ->
        try {
            events.collect { event -> controller.onBackProgress(event.progress) }
            controller.close()
        } catch (_: CancellationException) {
            controller.cancelBack()
        }
    }

    val progress = controller.progress.value

    Box(modifier.fillMaxSize()) {
        WallpaperCanvas(
            preset = activePreset,
            // The belt pulls focus by frosting the wallpaper behind it.
            blurRadius = activePreset.blurRadius + progress * 18f,
            grainIntensity = activePreset.grainIntensity,
        )

        // Zoomed-out, `/` tilted home layer.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = controller.progress.value
                    val scale = 1f - 0.25f * t
                    scaleX = scale
                    scaleY = scale
                    rotationZ = tilt.homeRotationZ * t
                    rotationY = tilt.homeRotationY * t
                    cameraDistance = 16f * density.density
                    alpha = 1f - 0.38f * t
                },
        ) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.32f), Color.Transparent),
                        ),
                    ),
            )

            Text(
                text = "Nori",
                color = accent,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 20.dp, top = 12.dp),
            )

            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(88.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f)),
                        ),
                    ),
            )

            Text(
                text = if (controller.phase == BeltPhase.CLOSED) {
                    "Long press to switch wallpaper"
                } else {
                    "Scroll presets · tap to apply"
                },
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp),
            )

            // Silhouette frost over icons/widgets while the belt is open.
            if (progress > 0f) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.05f * progress)),
                )
            }
        }

        // Empty-space long press opens the belt.
        if (controller.phase == BeltPhase.CLOSED) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(onLongPress = { controller.open() })
                    },
            )
        }

        if (progress > 0.001f) {
            TiltedBelt(
                presets = presets,
                activeIndex = activeIndex,
                accent = accent,
                onActiveIndexChange = { activeIndex = it },
                onSelect = { index ->
                    rippleColor = palette.firstOrNull()?.let { Color(it) } ?: accent
                    rippleTrigger += 1
                    activeIndex = index
                    controller.close()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = controller.progress.value },
                tilt = tilt,
            )
        }

        SelectionRipple(
            trigger = rippleTrigger,
            color = rippleColor,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
