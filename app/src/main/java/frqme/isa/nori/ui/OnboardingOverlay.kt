package frqme.isa.nori.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.ui.glass.NoriGlassCard
import kotlin.math.roundToInt

/** Two-step first run: learn press & hold, then choose the default home app. */
enum class OnboardingStep {
    LONG_PRESS,
    DEFAULT_HOME,
}

/**
 * Spotlight coach mark. The dim layer is drawn offscreen so BlendMode.Clear
 * only punches a hole in the scrim, never in the launcher beneath it. It owns
 * no pointer input, so long-presses and swipes still reach the launcher.
 */
@Composable
fun OnboardingOverlay(
    step: OnboardingStep?,
    isDefaultLauncher: Boolean,
    awaitingDefaultRole: Boolean,
    hazeState: HazeState,
    accent: Color,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onSetDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = step ?: return

    LaunchedEffect(current, isDefaultLauncher, awaitingDefaultRole) {
        if (current == OnboardingStep.DEFAULT_HOME && awaitingDefaultRole && isDefaultLauncher) {
            onNext()
        }
    }

    val density = LocalDensity.current
    val pulse by rememberInfiniteTransition(label = "onboarding-spotlight")
        .animateFloat(
            initialValue = 0.92f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "spotlight-pulse",
        )

    Box(modifier.fillMaxSize()) {
        if (current == OnboardingStep.LONG_PRESS) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val width = constraints.maxWidth.toFloat()
                val height = constraints.maxHeight.toFloat()

                fun dpPx(value: Dp): Float = with(density) { value.toPx() }

                val target = Rect(
                    width * 0.18f,
                    height * 0.34f,
                    width * 0.82f,
                    height * 0.78f,
                )
                val expand = (pulse - 1f) * dpPx(12.dp)
                val hole = Rect(
                    target.left - expand,
                    target.top - expand,
                    target.right + expand,
                    target.bottom + expand,
                )
                val outlineAlpha = (0.5f + (pulse - 0.92f) / 0.14f * 0.45f).coerceIn(0f, 1f)
                val cornerPx = dpPx(28.dp)

                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawBehind {
                            drawRect(Color.Black.copy(alpha = 0.72f))
                            val topLeft = Offset(hole.left, hole.top)
                            val size = Size(hole.width, hole.height)
                            drawRoundRect(
                                color = Color.Transparent,
                                topLeft = topLeft,
                                size = size,
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                blendMode = BlendMode.Clear,
                            )
                            drawRoundRect(
                                color = accent.copy(alpha = outlineAlpha * 0.22f),
                                topLeft = topLeft,
                                size = size,
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                style = Stroke(width = dpPx(10.dp)),
                            )
                            drawRoundRect(
                                color = accent.copy(alpha = outlineAlpha),
                                topLeft = topLeft,
                                size = size,
                                cornerRadius = CornerRadius(cornerPx, cornerPx),
                                style = Stroke(width = dpPx(2.dp)),
                            )
                        },
                )

                Box(
                    Modifier.offset {
                        IntOffset(
                            (target.center.x - dpPx(112.dp)).roundToInt(),
                            (target.top + dpPx(10.dp)).roundToInt(),
                        )
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF0B101B).copy(alpha = 0.88f))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.onboarding_press_hold_here),
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                    }
                }
            }
        } else {
            // The popup is its own focal point; a flat dim reads more clearly
            // than a hole behind a centered card.
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(Color.Black.copy(alpha = 0.68f)) },
            )
        }

        if (current == OnboardingStep.LONG_PRESS) {
            NoriGlassCard(
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 20.dp)
                    .fillMaxWidth(0.94f),
                shape = RoundedCornerShape(28.dp),
                opacity = 0.82f,
                tint = Color(0xFF0B101B),
                blurRadius = 22.dp,
                accent = accent,
                borderWidth = 0.75.dp,
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "1",
                            color = Color(0xFF0F172A),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.onboarding_one_quick_gesture),
                            color = accent.copy(alpha = 0.82f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(R.string.onboarding_press_hold_anywhere),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.onboarding_hold_for_wallpapers),
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        OnboardingButton(label = stringResource(R.string.onboarding_one_quick_gesture), accent = accent, onClick = onNext)
                        Text(
                            text = stringResource(R.string.onboarding_skip),
                            color = Color.White.copy(alpha = 0.54f),
                            fontSize = 11.sp,
                            modifier = Modifier.clickable(onClick = onSkip),
                        )
                    }
                }
            }
        } else {
            NoriGlassCard(
                hazeState = hazeState,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                opacity = 0.88f,
                tint = Color(0xFF0B101B),
                blurRadius = 24.dp,
                accent = accent,
                borderWidth = 0.75.dp,
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "2",
                            color = Color(0xFF0F172A),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.onboarding_make_default),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.onboarding_set_default_desc),
                        color = Color.White.copy(alpha = 0.68f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable(onClick = onSkip)
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.onboarding_not_now),
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(accent.copy(alpha = 0.94f))
                                .clickable(onClick = onSetDefault)
                                .padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isDefaultLauncher) stringResource(R.string.settings_set_default_launcher) else stringResource(R.string.settings_set_default_launcher),
                                color = Color(0xFF0F172A),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.94f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color(0xFF0F172A),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
