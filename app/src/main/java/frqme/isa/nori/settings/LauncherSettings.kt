package frqme.isa.nori.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import frqme.isa.nori.belt.TiltDirection

/** Icon treatments: the normal system icon or Android-style themed icons. */
enum class IconPackStyle(
    val label: String,
) {
    SYSTEM("System"),
    THEMED("Themed"),
}

/** How the all-apps drawer presents itself. */
enum class DrawerStyle(
    val label: String,
) {
    GRID("All Apps"),
    CATEGORIES("Categories"),
    SPOTLIGHT("Spotlight"),
}

/** Launcher-wide preferences, kept separate from the dock editor draft. */
data class LauncherSettings(
    val beltSide: TiltDirection = TiltDirection.RIGHT,
    val dockVisible: Boolean = true,
    val iconPack: IconPackStyle = IconPackStyle.SYSTEM,
    /** Package name of a selected third-party icon pack, if any. */
    val iconPackPackage: String? = null,
    /** Rounded-corner radius of app icons, in dp. Lower values look sharper. */
    val iconCornerRadius: Float = 14f,
    val activeWallpaperId: String = "wall-1",
    val hiddenWallpaperIds: Set<String> = emptySet(),
    val homeIconsEnabled: Boolean = false,
    /** Default home icon size in dp (used for home screen icons). */
    val homeIconSize: Float = 48f,
    val swipeDownNotifications: Boolean = true,
    val drawerStyle: DrawerStyle = DrawerStyle.GRID,
    val autoOpenKeyboard: Boolean = true,
    /** Apps omitted from the drawer and categories. Spotlight can still find them. */
    val hiddenAppPackages: Set<String> = emptySet(),
    /** Also omit hidden apps from explicit Spotlight searches. */
    val hideHiddenAppsEverywhere: Boolean = false,
    /** Gyroscope-driven wallpaper depth; sensor sleeps while off. */
    val parallaxEnabled: Boolean = true,
    /** Strength of the parallax shift, 0f (none) to 1f (full). */
    val parallaxIntensity: Float = 0.6f,
)

class LauncherSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("nori_launcher", Context.MODE_PRIVATE)

    var saved by mutableStateOf(load())
        private set

    private fun load(): LauncherSettings {
        val side = runCatching {
            TiltDirection.valueOf(prefs.getString("beltSide", TiltDirection.RIGHT.name)!!)
        }.getOrDefault(TiltDirection.RIGHT)
        // Old Mono/Tinted choices are retired; unknown values fall back to System.
        val iconPack = IconPackStyle.entries.firstOrNull {
            it.name == prefs.getString("iconPack", IconPackStyle.SYSTEM.name)
        } ?: IconPackStyle.SYSTEM
        val drawerStyle = runCatching {
            DrawerStyle.valueOf(prefs.getString("drawerStyle", DrawerStyle.GRID.name)!!)
        }.getOrDefault(DrawerStyle.GRID)
        return LauncherSettings(
            beltSide = side,
            dockVisible = prefs.getBoolean("dockVisible", true),
            iconPack = iconPack,
            iconPackPackage = prefs.getString("iconPackPackage", null)?.takeIf { it.isNotBlank() },
            iconCornerRadius = prefs.getFloat("iconCornerRadius", 14f).coerceIn(0f, 24f),
            activeWallpaperId = prefs.getString("activeWallpaperId", "wall-1") ?: "wall-1",
            hiddenWallpaperIds = prefs.getString("hiddenWallpaperIds", null)
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            homeIconsEnabled = prefs.getBoolean("homeIconsEnabled", false),
            homeIconSize = prefs.getFloat("homeIconSize", 48f).coerceIn(28f, 80f),
            swipeDownNotifications = prefs.getBoolean("swipeDownNotifications", true),
            drawerStyle = drawerStyle,
            autoOpenKeyboard = prefs.getBoolean("autoOpenKeyboard", true),
            hiddenAppPackages = prefs.getString("hiddenAppPackages", null)
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            hideHiddenAppsEverywhere = prefs.getBoolean("hideHiddenAppsEverywhere", false),
            parallaxEnabled = prefs.getBoolean("parallaxEnabled", true),
            parallaxIntensity = prefs.getFloat("parallaxIntensity", 0.6f).coerceIn(0f, 1f),
        )
    }

    fun save(settings: LauncherSettings) {
        prefs.edit()
            .putString("beltSide", settings.beltSide.name)
            .putBoolean("dockVisible", settings.dockVisible)
            .putString("iconPack", settings.iconPack.name)
            .putString("iconPackPackage", settings.iconPackPackage)
            .putFloat("iconCornerRadius", settings.iconCornerRadius.coerceIn(0f, 24f))
            .putString("activeWallpaperId", settings.activeWallpaperId)
            .putString("hiddenWallpaperIds", settings.hiddenWallpaperIds.joinToString(","))
            .putBoolean("homeIconsEnabled", settings.homeIconsEnabled)
            .putFloat("homeIconSize", settings.homeIconSize.coerceIn(28f, 80f))
            .putBoolean("swipeDownNotifications", settings.swipeDownNotifications)
            .putString("drawerStyle", settings.drawerStyle.name)
            .putBoolean("autoOpenKeyboard", settings.autoOpenKeyboard)
            .putString("hiddenAppPackages", settings.hiddenAppPackages.joinToString(","))
            .putBoolean("hideHiddenAppsEverywhere", settings.hideHiddenAppsEverywhere)
            .putBoolean("parallaxEnabled", settings.parallaxEnabled)
            .putFloat("parallaxIntensity", settings.parallaxIntensity.coerceIn(0f, 1f))
            .apply()
        saved = settings
    }
}

@Composable
fun rememberLauncherSettingsStore(): LauncherSettingsStore {
    val context = LocalContext.current
    return remember(context) { LauncherSettingsStore(context) }
}
