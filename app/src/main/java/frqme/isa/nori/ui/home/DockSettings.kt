package frqme.isa.nori.ui.home

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Everything the dock editor can change. Persisted in SharedPreferences. */
data class DockSettings(
    val packages: List<String> = DEFAULT_DOCK_PACKAGES,
    val slotCount: Int = 4,
    /** White overlay alpha for the glass pill, 0.05f..0.4f. */
    val opacity: Float = 0.13f,
    /** Backdrop softness in dp, 0f..24f. */
    val blur: Float = 8f,
    /** Pill corner radius in dp, 12f..36f. */
    val radius: Float = 28f,
    val wallpaperIndex: Int = 0,
)

val DEFAULT_DOCK_PACKAGES = listOf(
    "com.nothing.camera",
    "com.discord",
    "com.google.android.dialer",
    "com.whatsapp",
)

fun DockSettings.clamped(): DockSettings = copy(
    slotCount = slotCount.coerceIn(3, 6),
    opacity = opacity.coerceIn(0.05f, 0.4f),
    blur = blur.coerceIn(0f, 24f),
    radius = radius.coerceIn(12f, 36f),
)

class DockSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("nori_dock", Context.MODE_PRIVATE)

    var saved by mutableStateOf(load())
        private set

    private fun load(): DockSettings {
        val packages = prefs.getString("packages", null)
            ?.split(',')
            ?.filter { it.isNotBlank() }
            ?.take(7)
            ?: DEFAULT_DOCK_PACKAGES
        return DockSettings(
            packages = packages,
            slotCount = prefs.getInt("slotCount", 4),
            opacity = prefs.getFloat("opacity", 0.13f),
            blur = prefs.getFloat("blur", 8f),
            radius = prefs.getFloat("radius", 28f),
            wallpaperIndex = prefs.getInt("wallpaperIndex", 0),
        ).clamped()
    }

    fun save(settings: DockSettings) {
        val next = settings.clamped()
        prefs.edit()
            .putString("packages", next.packages.joinToString(","))
            .putInt("slotCount", next.slotCount)
            .putFloat("opacity", next.opacity)
            .putFloat("blur", next.blur)
            .putFloat("radius", next.radius)
            .putInt("wallpaperIndex", next.wallpaperIndex)
            .apply()
        saved = next
    }
}

@Composable
fun rememberDockSettingsStore(): DockSettingsStore {
    val context = LocalContext.current
    return remember(context) { DockSettingsStore(context) }
}
