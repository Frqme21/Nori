package frqme.isa.nori.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialkolor.hct.Hct
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime

/**
 * Typography-only clock. No glass frame, no wallpaper swatch, no grain —
 * just HCT-contrasting text sitting directly on the wallpaper.
 */
@Composable
fun RiceClock(
    palette: List<Int>,
    modifier: Modifier = Modifier,
    forceWhite: Boolean = false,
) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    val today = LocalDate.now()
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            now = LocalTime.now()
        }
    }

    val averageTone = remember(palette) {
        if (palette.isEmpty()) 50.0 else palette.map { Hct.fromInt(it).tone }.average()
    }
    val targetTextColor = if (forceWhite) {
        Color(0xFFFFFFFF)
    } else if (averageTone > 55.0) {
        Color(0xFF0B0F14)
    } else {
        Color(0xFFF8FAFC)
    }
    val textColor by animateColorAsState(
        targetValue = targetTextColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "clock-contrast",
    )
    val textShadow = TextStyle(
        shadow = Shadow(color = Color.Black.copy(alpha = 0.35f), blurRadius = 12f),
    )

    val timeText = "%02d:%02d".format(now.hour, now.minute)
    val dateText = "${today.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}, " +
        "${today.monthValue}/${today.dayOfMonth}"

    Column(
        modifier = modifier.padding(horizontal = 22.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = timeText,
            color = textColor,
            style = textShadow,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Light,
            fontSize = 46.sp,
            letterSpacing = (-1.5).sp,
        )
        Text(
            text = dateText,
            color = textColor.copy(alpha = 0.75f),
            style = textShadow,
            fontSize = 11.sp,
        )
    }
}
