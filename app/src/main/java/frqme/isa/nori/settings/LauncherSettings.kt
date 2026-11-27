package frqme.isa.nori.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import frqme.isa.nori.belt.TiltDirection

/** Simple icon treatments offered in Settings. */
enum class IconPackStyle(
    val label: String,
) {
    SYSTEM("System"),
    MONO("Mono"),
    TINTED("Tinted"),
}

/** Launcher-wide preferences, kept separate from the dock editor draft. */
data class LauncherSettings(
    val beltSide: TiltDirection = TiltDirection.RIGHT,
    val dockVisible: Boolean = true,
    val iconPack: IconPackStyle = IconPackStyle.SYSTEM,
    val activeWallpaperId: String = "wall-1",
    val hiddenWallpaperIds: Set<String> = emptySet(),
)

class LauncherSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("nori_launcher", Context.MODE_PRIVATE)

    var saved by mutableStateOf(load())
        private set

    private fun load(): LauncherSettings {
        val side = runCatching {
            TiltDirection.valueOf(prefs.getString("beltSide", TiltDirection.RIGHT.name)!!)
        }.getOrDefault(TiltDirection.RIGHT)
        val iconPack = runCatching {
            IconPackStyle.valueOf(prefs.getString("iconPack", IconPackStyle.SYSTEM.name)!!)
        }.getOrDefault(IconPackStyle.SYSTEM)
        return LauncherSettings(
            beltSide = side,
            dockVisible = prefs.getBoolean("dockVisible", true),
            iconPack = iconPack,
            activeWallpaperId = prefs.getString("activeWallpaperId", "wall-1") ?: "wall-1",
            hiddenWallpaperIds = prefs.getString("hiddenWallpaperIds", null)
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
        )
    }

    fun save(settings: LauncherSettings) {
        prefs.edit()
            .putString("beltSide", settings.beltSide.name)
            .putBoolean("dockVisible", settings.dockVisible)
            .putString("iconPack", settings.iconPack.name)
            .putString("activeWallpaperId", settings.activeWallpaperId)
            .putString("hiddenWallpaperIds", settings.hiddenWallpaperIds.joinToString(","))
            .apply()
        saved = settings
    }
}

@Composable
fun rememberLauncherSettingsStore(): LauncherSettingsStore {
    val context = LocalContext.current
    return remember(context) { LauncherSettingsStore(context) }
}

/** Color filter used by dock and drawer icons for the selected pack style. */
fun iconFilter(pack: IconPackStyle, accent: androidx.compose.ui.graphics.Color): ColorFilter? =
    when (pack) {
        IconPackStyle.SYSTEM -> null
        IconPackStyle.MONO -> ColorFilter.tint(androidx.compose.ui.graphics.Color.White)
        IconPackStyle.TINTED -> ColorFilter.tint(accent)
    }
