package frqme.isa.nori.ui.settings

import androidx.compose.ui.graphics.Color

/**
 * Text/icon color to place on top of the user's accent color. The accent comes
 * from their wallpaper palette, so it can be light or dark; pick whichever
 * foreground keeps contrast high instead of hardcoding dark-on-accent.
 */
internal fun onAccent(accent: Color): Color {
    val luminance = 0.299f * accent.red + 0.587f * accent.green + 0.114f * accent.blue
    return if (luminance > 0.55f) Color(0xFF0B101B) else Color.White
}
