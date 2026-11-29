package frqme.isa.nori.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import frqme.isa.nori.belt.TiltDirection
import frqme.isa.nori.homeicons.normalizeHomePageCount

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

/** Layout used by the long-press wallpaper selector. */
enum class WallpaperSwitcherStyle(
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    BELT("Belt", "Belt", "3D tilted wallpaper belt"),
    HEX_S_CURVE("Hex S-Curve", "Hex S", "Honeycomb S-curve with focal scale"),
    ORBIT_ARC("Orbit Arc", "Orbit", "Thumb-reachable semicircular arc"),
    DEPTH_DECK("Depth Deck", "Depth", "3D coverflow card stack"),
    ARC_TICKER("Arc Ticker", "Arc", "Bottom ticker with the active wallpaper arced to center"),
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
    /** Number of home pages. Old installs keep their single page. */
    val homePageCount: Int = 1,
    /** Default home icon size in dp (used for home screen icons). */
    val homeIconSize: Float = 48f,
    val swipeDownNotifications: Boolean = true,
    val drawerStyle: DrawerStyle = DrawerStyle.GRID,
    /** Long-press wallpaper selector layout. */
    val wallpaperSwitcherStyle: WallpaperSwitcherStyle = WallpaperSwitcherStyle.HEX_S_CURVE,
    val autoOpenKeyboard: Boolean = true,
    /** Apps omitted from the drawer and categories. Spotlight can still find them. */
    val hiddenAppPackages: Set<String> = emptySet(),
    /** Also omit hidden apps from explicit Spotlight searches. */
    val hideHiddenAppsEverywhere: Boolean = false,
    /** Enables the local ML Kit "make depth wallpaper" action. */
    val depthWallpapersEnabled: Boolean = false,
    /** Gyroscope-driven wallpaper depth; sensor sleeps while off. */
    val parallaxEnabled: Boolean = true,
    /** Strength of the parallax shift, 0f (none) to 1f (full). */
    val parallaxIntensity: Float = 0.6f,
    /** First-run walkthrough has been finished or skipped. */
    val hasCompletedOnboarding: Boolean = false,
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
        val wallpaperSwitcherStyle = runCatching {
            WallpaperSwitcherStyle.valueOf(
                prefs.getString("wallpaperSwitcherStyle", WallpaperSwitcherStyle.HEX_S_CURVE.name)!!,
            )
        }.getOrDefault(WallpaperSwitcherStyle.HEX_S_CURVE)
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
            homePageCount = normalizeHomePageCount(prefs.getInt("homePageCount", 1)),
            homeIconSize = prefs.getFloat("homeIconSize", 48f).coerceIn(28f, 80f),
            swipeDownNotifications = prefs.getBoolean("swipeDownNotifications", true),
            drawerStyle = drawerStyle,
            wallpaperSwitcherStyle = wallpaperSwitcherStyle,
            autoOpenKeyboard = prefs.getBoolean("autoOpenKeyboard", true),
            hiddenAppPackages = prefs.getString("hiddenAppPackages", null)
                ?.split(',')
                ?.map { it.trim() }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                ?: emptySet(),
            hideHiddenAppsEverywhere = prefs.getBoolean("hideHiddenAppsEverywhere", false),
            depthWallpapersEnabled = prefs.getBoolean("depthWallpapersEnabled", false),
            parallaxEnabled = prefs.getBoolean("parallaxEnabled", true),
            parallaxIntensity = prefs.getFloat("parallaxIntensity", 0.6f).coerceIn(0f, 1f),
            hasCompletedOnboarding = prefs.getBoolean("hasCompletedOnboarding", false),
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
            .putInt("homePageCount", normalizeHomePageCount(settings.homePageCount))
            .putFloat("homeIconSize", settings.homeIconSize.coerceIn(28f, 80f))
            .putBoolean("swipeDownNotifications", settings.swipeDownNotifications)
            .putString("drawerStyle", settings.drawerStyle.name)
            .putString("wallpaperSwitcherStyle", settings.wallpaperSwitcherStyle.name)
            .putBoolean("autoOpenKeyboard", settings.autoOpenKeyboard)
            .putString("hiddenAppPackages", settings.hiddenAppPackages.joinToString(","))
            .putBoolean("hideHiddenAppsEverywhere", settings.hideHiddenAppsEverywhere)
            .putBoolean("depthWallpapersEnabled", settings.depthWallpapersEnabled)
            .putBoolean("parallaxEnabled", settings.parallaxEnabled)
            .putFloat("parallaxIntensity", settings.parallaxIntensity.coerceIn(0f, 1f))
            .putBoolean("hasCompletedOnboarding", settings.hasCompletedOnboarding)
            .apply()
        saved = settings
    }
}

@Composable
fun rememberLauncherSettingsStore(): LauncherSettingsStore {
    val context = LocalContext.current
    return remember(context) { LauncherSettingsStore(context) }
}
