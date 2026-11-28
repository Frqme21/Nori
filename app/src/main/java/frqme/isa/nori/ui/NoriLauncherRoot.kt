package frqme.isa.nori.ui

import androidx.core.view.WindowCompat
import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.provider.Settings as AndroidSettings
import android.net.Uri
import android.graphics.Rect
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import android.view.ViewConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import frqme.isa.nori.audio.hasAudioPermission
import frqme.isa.nori.audio.rememberVisualizerState
import frqme.isa.nori.belt.BeltPhase
import frqme.isa.nori.belt.BeltRail
import frqme.isa.nori.belt.DepthDeckSwitcher
import frqme.isa.nori.belt.HexSCurveSwitcher
import frqme.isa.nori.belt.OrbitArcSwitcher
import frqme.isa.nori.belt.SelectionRipple
import frqme.isa.nori.belt.SwitcherStylePill
import frqme.isa.nori.belt.TiltDirection
import frqme.isa.nori.belt.TiltedBelt
import frqme.isa.nori.belt.rememberBeltController
import frqme.isa.nori.drawer.AppDrawer
import frqme.isa.nori.drawer.DrawerPhase
import frqme.isa.nori.drawer.rememberDrawerController
import frqme.isa.nori.drawer.FuzzySearch
import frqme.isa.nori.drawer.rememberInstalledApps
import frqme.isa.nori.folders.FolderPopup
import frqme.isa.nori.iconpack.rememberInstalledIconPacks
import frqme.isa.nori.R
import frqme.isa.nori.homeicons.HOME_ICON_COLUMNS
import frqme.isa.nori.homeicons.HOME_ICON_MAX_SPAN
import frqme.isa.nori.homeicons.HOME_ICON_ROWS
import frqme.isa.nori.homeicons.HomeIconItem
import frqme.isa.nori.homeicons.HomeIconLayer
import frqme.isa.nori.homeicons.clamped
import frqme.isa.nori.homeicons.fits
import frqme.isa.nori.homeicons.nextFreeIconPosition
import frqme.isa.nori.homeicons.rememberHomeIconStore
import frqme.isa.nori.settings.rememberLauncherSettingsStore
import frqme.isa.nori.settings.DrawerStyle
import frqme.isa.nori.settings.IconPackStyle
import frqme.isa.nori.settings.WallpaperSwitcherStyle
import frqme.isa.nori.settings.installedLauncherPackages
import frqme.isa.nori.settings.isNoriDefaultLauncher
import frqme.isa.nori.settings.openDefaultLauncherSettings
import frqme.isa.nori.settings.resolveImportedDock
import frqme.isa.nori.settings.sanitizeImportedIcons
import frqme.isa.nori.ui.glass.NoriGlassCard
import frqme.isa.nori.ui.home.DockEditOverlay
import frqme.isa.nori.ui.home.DockSettings
import frqme.isa.nori.ui.home.HomeDock
import frqme.isa.nori.ui.home.rememberDockSettingsStore
import frqme.isa.nori.ui.press.pressScale
import frqme.isa.nori.ui.settings.HiddenAppsScreen
import frqme.isa.nori.ui.settings.SettingsScreen
import frqme.isa.nori.ui.settings.WallpaperManagerScreen
import frqme.isa.nori.ui.widgets.WidgetEditorSheet
import frqme.isa.nori.ui.widgets.WidgetProviderChoice
import frqme.isa.nori.ui.widgets.WidgetItem
import frqme.isa.nori.ui.widgets.WidgetLayer
import frqme.isa.nori.ui.widgets.WidgetType
import frqme.isa.nori.ui.widgets.WidgetShape
import frqme.isa.nori.ui.widgets.ClockTheme
import frqme.isa.nori.ui.widgets.VisualizerBackground
import frqme.isa.nori.ui.widgets.VisualizerShape
import frqme.isa.nori.ui.widgets.SearchMode
import frqme.isa.nori.ui.widgets.clamped
import frqme.isa.nori.ui.widgets.deleteUnusedAppWidgetIds
import frqme.isa.nori.ui.widgets.nextFreePosition
import frqme.isa.nori.ui.widgets.rememberNoriAppWidgetHost
import frqme.isa.nori.ui.widgets.rememberWidgetSettingsStore
import frqme.isa.nori.ui.widgets.SystemWidgetPickerDialog
import frqme.isa.nori.wallpaper.PaletteExtractor
import frqme.isa.nori.wallpaper.rememberParallaxController
import frqme.isa.nori.wallpaper.CustomWallpapers
import frqme.isa.nori.wallpaper.IrisWallpaperLayer
import frqme.isa.nori.wallpaper.WallpaperPreset
import frqme.isa.nori.wallpaper.fallbackWallpaperPreset
import frqme.isa.nori.wallpaper.WallpaperCanvas
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Bind/configure state kept alive while the system activities are open. */
private data class PendingExternalWidget(
    val appWidgetId: Int,
    val info: AppWidgetProviderInfo,
    val label: String,
)

/**
 * Root launcher surface. Phase 2 adds the long-press tilted belt on top of
 * the Phase 1 wallpaper canvas; later phases slot the home grid and drawer
 * into the same transformable layer.
 */
private fun expandNotificationsPanel(context: android.content.Context) {
    runCatching {
        val service = context.getSystemService("statusbar")
        val cls = Class.forName("android.app.StatusBarManager")
        val method = cls.getMethod("expandNotificationsPanel")
        method.invoke(service)
    }
}

@Composable
fun NoriLauncherRoot(
    modifier: Modifier = Modifier,
    /** Bumped by MainActivity on every fresh HOME intent. */
    homeIntentTick: Int = 0,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var customPresets by remember { mutableStateOf(CustomWallpapers.load(context)) }
    val presets = customPresets
    val settingsStore = rememberLauncherSettingsStore()
    val settings = settingsStore.saved
    var onboardingStep by remember {
        mutableStateOf<OnboardingStep?>(
            if (settingsStore.saved.hasCompletedOnboarding) null else OnboardingStep.LONG_PRESS,
        )
    }
    var awaitingDefaultRole by remember { mutableStateOf(false) }
    var sawWallpaperOpen by remember { mutableStateOf(false) }
    var isDefaultLauncher by remember { mutableStateOf(isNoriDefaultLauncher(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultLauncher = isNoriDefaultLauncher(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val widgetStore = rememberWidgetSettingsStore()
    val appWidgetHost = rememberNoriAppWidgetHost()
    val parallax = rememberParallaxController(enabled = settings.parallaxEnabled)
    // Sensor ticks never touch composition: these are plain values captured by
    // graphicsLayer lambdas, which read the live offsets in the layer phase.
    val parallaxIntensity = if (settings.parallaxEnabled) settings.parallaxIntensity else 0f
    val parallaxScale = 1f + 0.10f * parallaxIntensity
    val parallaxShiftPx = with(density) { (22f * parallaxIntensity).dp.toPx() }
    val foregroundShiftPx = with(density) { (4f * parallaxIntensity).dp.toPx() }
    val homeIconStore = rememberHomeIconStore()
    val visiblePresets = remember(presets, settings.hiddenWallpaperIds) {
        val visible = presets.filter { it.id !in settings.hiddenWallpaperIds }
        visible.ifEmpty { presets }
    }
    val controller = rememberBeltController()
    val drawerController = rememberDrawerController()
    // Search-widget taps must force focus even when the drawer preference has
    // auto-open-keyboard turned off.
    var forceDrawerFocus by remember { mutableStateOf(false) }
    LaunchedEffect(drawerController.phase) {
        if (drawerController.phase == DrawerPhase.CLOSED) forceDrawerFocus = false
    }
    val dockStore = rememberDockSettingsStore()
    val hazeState = rememberHazeState()

    val pickWallpaperLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            CustomWallpapers.addFromUri(context, it)?.let { newPreset ->
                customPresets = CustomWallpapers.load(context)
                settingsStore.save(settingsStore.saved.copy(activeWallpaperId = newPreset.id, hiddenWallpaperIds = settingsStore.saved.hiddenWallpaperIds - newPreset.id))
            }
        }
    }

    var exportIncludeWallpapers by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    val exportRiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ZipOutputStream(BufferedOutputStream(out)).use { zos ->
                        // Build rice.json
                        val rice = JSONObject()
                        rice.put("version", 1)
                        // launcher settings
                        val ls = JSONObject()
                        val sObj = settingsStore.saved
                        ls.put("beltSide", sObj.beltSide.name)
                        ls.put("dockVisible", sObj.dockVisible)
                        ls.put("iconPack", sObj.iconPack.name)
                        ls.put("iconPackPackage", sObj.iconPackPackage ?: JSONObject.NULL)
                        ls.put("iconCornerRadius", sObj.iconCornerRadius.toDouble())
                        ls.put("activeWallpaperId", sObj.activeWallpaperId)
                        ls.put("hiddenWallpaperIds", JSONArray(sObj.hiddenWallpaperIds.toList()))
                        ls.put("homeIconsEnabled", sObj.homeIconsEnabled)
                        ls.put("homeIconSize", sObj.homeIconSize.toDouble())
                        ls.put("swipeDownNotifications", sObj.swipeDownNotifications)
                        ls.put("drawerStyle", sObj.drawerStyle.name)
                        ls.put("wallpaperSwitcherStyle", sObj.wallpaperSwitcherStyle.name)
                        ls.put("autoOpenKeyboard", sObj.autoOpenKeyboard)
                        ls.put("hiddenAppPackages", JSONArray(sObj.hiddenAppPackages.toList()))
                        ls.put("hideHiddenAppsEverywhere", sObj.hideHiddenAppsEverywhere)
                        ls.put("parallaxEnabled", sObj.parallaxEnabled)
                        ls.put("parallaxIntensity", sObj.parallaxIntensity.toDouble())
                        ls.put("hasCompletedOnboarding", sObj.hasCompletedOnboarding)
                        rice.put("launcherSettings", ls)
                        // dock
                        val dock = JSONObject()
                        val dObj = dockStore.saved
                        dock.put("packages", JSONArray(dObj.packages))
                        dock.put("slotCount", dObj.slotCount)
                        dock.put("opacity", dObj.opacity.toDouble())
                        dock.put("blur", dObj.blur.toDouble())
                        dock.put("radius", dObj.radius.toDouble())
                        dock.put("wallpaperIndex", dObj.wallpaperIndex)
                        rice.put("dockSettings", dock)
                        // home icons
                        val hiPrefs = context.getSharedPreferences("nori_home_icons", Context.MODE_PRIVATE)
                        rice.put("homeIconsJson", hiPrefs.getString("items", "[]") ?: "[]")
                        // widgets
                        val wPrefs = context.getSharedPreferences("nori_widgets", Context.MODE_PRIVATE)
                        rice.put("widgetsJson", wPrefs.getString("items", "[]") ?: "[]")
                        // write rice.json
                        zos.putNextEntry(ZipEntry("rice.json"))
                        zos.write(rice.toString(2).toByteArray())
                        zos.closeEntry()
                        // wallpapers
                        if (exportIncludeWallpapers) {
                            val wpDir = File(context.filesDir, "wallpapers")
                            if (wpDir.exists() && wpDir.isDirectory) {
                                wpDir.listFiles()?.forEach { f ->
                                    if (f.isFile) {
                                        zos.putNextEntry(ZipEntry("wallpapers/" + f.name))
                                        FileInputStream(f).use { fis -> fis.copyTo(zos) }
                                        zos.closeEntry()
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val importRiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    ZipInputStream(BufferedInputStream(input)).use { zis ->
                        var entry = zis.nextEntry
                        var riceJsonStr: String? = null
                        while (entry != null) {
                            val name = entry.name
                            if (name == "rice.json") {
                                riceJsonStr = zis.readBytes().toString(Charsets.UTF_8)
                            } else if (name.startsWith("wallpapers/") && !entry.isDirectory) {
                                val safeName = File(name).name
                                if (safeName.isNotBlank() && !safeName.contains("..")) {
                                    val wpDir = File(context.filesDir, "wallpapers")
                                    wpDir.mkdirs()
                                    val outFile = File(wpDir, safeName)
                                    outFile.outputStream().use { fos -> zis.copyTo(fos) }
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                        if (riceJsonStr != null) {
                            val rice = JSONObject(riceJsonStr)
                            val installedPackages = installedLauncherPackages(context)
                            // restore launcher settings
                            if (rice.has("launcherSettings")) {
                                val ls = rice.getJSONObject("launcherSettings")
                                val newSettings = settingsStore.saved.copy(
                                    beltSide = runCatching { TiltDirection.valueOf(ls.optString("beltSide", "RIGHT")) }.getOrDefault(TiltDirection.RIGHT),
                                    dockVisible = ls.optBoolean("dockVisible", true),
                                    iconPack = runCatching { IconPackStyle.valueOf(ls.optString("iconPack", "SYSTEM")) }.getOrDefault(IconPackStyle.SYSTEM),
                                    iconPackPackage = if (ls.isNull("iconPackPackage")) null else ls.optString("iconPackPackage"),
                                    iconCornerRadius = ls.optDouble("iconCornerRadius", 14.0).toFloat(),
                                    activeWallpaperId = ls.optString("activeWallpaperId", "wall-1"),
                                    hiddenWallpaperIds = runCatching {
                                        val arr = ls.optJSONArray("hiddenWallpaperIds") ?: JSONArray()
                                        (0 until arr.length()).map { arr.getString(it) }.toSet()
                                    }.getOrDefault(emptySet()),
                                    homeIconsEnabled = ls.optBoolean("homeIconsEnabled", false),
                                    homeIconSize = ls.optDouble("homeIconSize", 48.0).toFloat(),
                                    swipeDownNotifications = ls.optBoolean("swipeDownNotifications", true),
                                    drawerStyle = runCatching {
                                        DrawerStyle.valueOf(ls.optString("drawerStyle", "GRID"))
                                    }.getOrDefault(DrawerStyle.GRID),
                                    // Older rice files had no style key: keep Belt
                                    // so imports never silently change the layout.
                                    wallpaperSwitcherStyle = runCatching {
                                        WallpaperSwitcherStyle.valueOf(
                                            ls.optString(
                                                "wallpaperSwitcherStyle",
                                                WallpaperSwitcherStyle.BELT.name,
                                            ),
                                        )
                                    }.getOrDefault(WallpaperSwitcherStyle.BELT),
                                    autoOpenKeyboard = ls.optBoolean("autoOpenKeyboard", true),
                                    hiddenAppPackages = runCatching {
                                        val arr = ls.optJSONArray("hiddenAppPackages") ?: JSONArray()
                                        (0 until arr.length())
                                            .map { arr.optString(it) }
                                            .filter { it.isNotBlank() }
                                            .toSet()
                                    }.getOrDefault(emptySet()),
                                    hideHiddenAppsEverywhere = ls.optBoolean("hideHiddenAppsEverywhere", false),
                                    parallaxEnabled = ls.optBoolean("parallaxEnabled", true),
                                    parallaxIntensity = ls.optDouble("parallaxIntensity", 0.6)
                                        .toFloat()
                                        .coerceIn(0f, 1f),
                                    // Older files predate onboarding; keep the
                                    // current device's tutorial state.
                                    hasCompletedOnboarding = if (ls.has("hasCompletedOnboarding")) {
                                        ls.optBoolean("hasCompletedOnboarding", false)
                                    } else {
                                        settingsStore.saved.hasCompletedOnboarding
                                    },
                                )
                                settingsStore.save(newSettings)
                            }
                            // restore home icons
                            if (rice.has("homeIconsJson")) {
                                runCatching {
                                    val raw = rice.optString("homeIconsJson", "[]")
                                    val arr = JSONArray(raw)
                                    val items = (0 until arr.length()).mapNotNull { i: Int ->
                                        val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                                        val isFolder = obj.optBoolean("isFolder", false)
                                        val pkg = obj.optString("packageName", "")
                                        if (!isFolder && pkg.isBlank()) return@mapNotNull null
                                        val folderPkgs = obj.optJSONArray("folderPackages")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } } ?: emptyList()
                                        HomeIconItem(
                                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                            packageName = pkg,
                                            column = obj.optInt("column", 0),
                                            row = obj.optInt("row", 0),
                                            width = obj.optInt("width", 1),
                                            height = obj.optInt("height", 1),
                                            isFolder = isFolder,
                                            folderName = obj.optString("folderName", "Folder"),
                                            folderPackages = folderPkgs,
                                        ).clamped()
                                    }
                                    homeIconStore.save(
                                        sanitizeImportedIcons(items, installedPackages),
                                    )
                                }
                            }
                            // restore dock with installed-app fallbacks
                            val dockObj = rice.optJSONObject("dockSettings")
                                ?: rice.optJSONObject("dock")
                            val importedDock = if (dockObj != null) {
                                val packages = dockObj.optJSONArray("packages")
                                    ?.let { arr -> (0 until arr.length()).map { arr.optString(it) } }
                                    ?.filter { it.isNotBlank() }
                                    ?: dockStore.saved.packages
                                DockSettings(
                                    packages = packages,
                                    slotCount = dockObj.optInt("slotCount", dockStore.saved.slotCount),
                                    opacity = dockObj.optDouble("opacity", dockStore.saved.opacity.toDouble()).toFloat(),
                                    blur = dockObj.optDouble("blur", dockStore.saved.blur.toDouble()).toFloat(),
                                    radius = dockObj.optDouble("radius", dockStore.saved.radius.toDouble()).toFloat(),
                                    wallpaperIndex = dockObj.optInt("wallpaperIndex", dockStore.saved.wallpaperIndex),
                                )
                            } else {
                                dockStore.saved
                            }
                            dockStore.save(resolveImportedDock(context, importedDock))
                            // restore widgets
                            if (rice.has("widgetsJson")) {
                                runCatching {
                                    val raw = rice.optString("widgetsJson", "[]")
                                    val arr = JSONArray(raw)
                                    val items = (0 until arr.length()).mapNotNull { i: Int ->
                                        val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                                        val type = runCatching { WidgetType.valueOf(obj.optString("type", WidgetType.CLOCK.name)) }.getOrNull() ?: return@mapNotNull null
                                        WidgetItem(
                                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                            type = type,
                                            column = obj.optInt("column", 0),
                                            row = obj.optInt("row", 0),
                                            width = obj.optInt("width", type.defaultWidth),
                                            height = obj.optInt("height", type.defaultHeight),
                                            shape = runCatching { WidgetShape.valueOf(obj.optString("shape", WidgetShape.SOFT.name)) }.getOrDefault(WidgetShape.SOFT),
                                            cornerRadius = obj.optDouble("cornerRadius", 20.0).toFloat(),
                                            clockTheme = runCatching { ClockTheme.valueOf(obj.optString("clockTheme", ClockTheme.PAPER.name)) }.getOrDefault(ClockTheme.PAPER),
                                            clockScale = obj.optDouble("clockScale", 1.0).toFloat(),
                                            clockGlass = obj.optBoolean("clockGlass", false),
                                            clockBlur = obj.optDouble("clockBlur", 16.0).toFloat(),
                                            showTime = obj.optBoolean("showTime", true),
                                            showDate = obj.optBoolean("showDate", true),
                                            showSeconds = obj.optBoolean("showSeconds", false),
                                            showArtwork = obj.optBoolean("showArtwork", true),
                                            showMediaInfo = obj.optBoolean("showMediaInfo", true),
                                            showMediaControls = obj.optBoolean("showMediaControls", true),
                                            showShortcutLabels = obj.optBoolean("showShortcutLabels", false),
                                            shortcutPackages = obj.optJSONArray("shortcutPackages")?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }.distinct().take(4) } ?: emptyList(),
                                            visualizerShape = runCatching { VisualizerShape.valueOf(obj.optString("visualizerShape", VisualizerShape.BARS.name)) }.getOrDefault(VisualizerShape.BARS),
                                            visualizerBackground = runCatching { VisualizerBackground.valueOf(obj.optString("visualizerBackground", VisualizerBackground.GLOW.name)) }.getOrDefault(VisualizerBackground.GLOW),
                                            searchMode = runCatching { SearchMode.valueOf(obj.optString("searchMode", SearchMode.APPS.name)) }.getOrDefault(SearchMode.APPS),
                                            showAccentBorder = obj.optBoolean("showAccentBorder", true),
                                            appWidgetId = obj.optInt("appWidgetId", -1),
                                        ).clamped().takeIf {
                                            it.type != WidgetType.EXTERNAL || it.appWidgetId >= 0
                                        }
                                    }
                                    widgetStore.save(items)
                                    // Imported ids belong to another host; drop any local
                                    // bindings that are not in the restored layout.
                                    appWidgetHost.deleteUnusedAppWidgetIds(items)
                                }
                            }
                            // reload UI state on main thread
                            withContext(Dispatchers.Main) {
                                customPresets = CustomWallpapers.load(context)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val activePreset = presets.firstOrNull { it.id == settings.activeWallpaperId }
        ?: presets.firstOrNull()
        ?: fallbackWallpaperPreset()
    val activeIndex = presets.indexOfFirst { it.id == settings.activeWallpaperId }.coerceAtLeast(0)
    val activeVisibleIndex = visiblePresets
        .indexOfFirst { it.id == (activePreset?.id ?: "") }
        .coerceAtLeast(0)

    var irisPrevious by remember { mutableStateOf<WallpaperPreset?>(null) }
    var irisTapCenter by remember { mutableStateOf<Offset?>(null) }
    var irisAnimating by remember { mutableStateOf(false) }
    var irisTargetId by remember { mutableStateOf<String?>(null) }

    fun setActiveWallpaper(index: Int) {
        if (presets.isEmpty()) return
        val safe = index.coerceIn(0, presets.lastIndex)
        settingsStore.save(settingsStore.saved.copy(activeWallpaperId = presets[safe].id))
    }

    fun setActiveWallpaper(id: String) {
        val preset = presets.firstOrNull { it.id == id } ?: return
        settingsStore.save(
            settingsStore.saved.copy(
                activeWallpaperId = preset.id,
                hiddenWallpaperIds = settingsStore.saved.hiddenWallpaperIds - preset.id,
            ),
        )
    }

    fun setWallpaperHidden(id: String, hidden: Boolean) {
        val current = settingsStore.saved
        val nextHidden = if (hidden) current.hiddenWallpaperIds + id else current.hiddenWallpaperIds - id
        val remaining = presets.filter { it.id !in nextHidden }
        if (remaining.isEmpty()) return
        var next = current.copy(hiddenWallpaperIds = nextHidden)
        if (hidden && id == current.activeWallpaperId) {
            next = next.copy(activeWallpaperId = remaining.first().id)
        }
        settingsStore.save(next)
    }

    fun deleteWallpaper(id: String) {
        if (!CustomWallpapers.delete(context, id)) return
        val current = settingsStore.saved
        val nextActive = if (id == current.activeWallpaperId) {
            presets.firstOrNull { it.id != id }?.id ?: "wall-1"
        } else {
            current.activeWallpaperId
        }
        settingsStore.save(
            current.copy(
                activeWallpaperId = nextActive,
                hiddenWallpaperIds = current.hiddenWallpaperIds - id,
            ),
        )
        customPresets = CustomWallpapers.load(context)
    }

    // Dock editor: work on a draft so Cancel can restore everything, including
    // the wallpaper previewed while Customize is open.
    var dockEditing by remember { mutableStateOf(false) }
    var dockDraft by remember { mutableStateOf(dockStore.saved) }
    var dockOriginalWallpaper by remember { mutableIntStateOf(0) }
    val activeDockSettings = if (dockEditing) dockDraft else dockStore.saved
    val editProgress by animateFloatAsState(
        targetValue = if (dockEditing) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "dock-edit-progress",
    )

    fun beginDockEdit() {
        if (dockEditing) return
        dockOriginalWallpaper = activeIndex
        dockDraft = dockStore.saved.copy(wallpaperIndex = activeIndex)
        dockEditing = true
    }

    fun cancelDockEdit() {
        setActiveWallpaper(dockOriginalWallpaper.coerceIn(0, presets.lastIndex))
        dockEditing = false
    }

    fun saveDockEdit() {
        dockStore.save(dockDraft.copy(wallpaperIndex = activeIndex))
        dockEditing = false
    }

    // Overlay navigation. The belt is closed first so its full-screen gesture
    // layer never competes with a settings sheet.
    var settingsOpen by remember { mutableStateOf(false) }
    var wallpaperManagerOpen by remember { mutableStateOf(false) }
    var wallpaperReturnsToSettings by remember { mutableStateOf(false) }
    var hiddenAppsOpen by remember { mutableStateOf(false) }
    var hiddenAppsReturnsToSettings by remember { mutableStateOf(false) }
    var systemWidgetPickerOpen by remember { mutableStateOf(false) }

    fun openSettings() {
        controller.close()
        settingsOpen = true
        wallpaperManagerOpen = false
    }

    fun openWallpaperManager(fromSettings: Boolean) {
        controller.close()
        settingsOpen = false
        wallpaperManagerOpen = true
        wallpaperReturnsToSettings = fromSettings
    }

    fun openHiddenApps() {
        controller.close()
        settingsOpen = false
        hiddenAppsOpen = true
        hiddenAppsReturnsToSettings = true
    }

    // Widget editor: edits happen on a draft so Cancel restores the home grid.
    var widgetsEditing by remember { mutableStateOf(false) }
    var widgetDraft by remember { mutableStateOf(widgetStore.saved) }
    var selectedWidgetId by remember { mutableStateOf<String?>(null) }
    val widgetBounds = remember { mutableStateOf<List<Rect>>(emptyList()) }
    val homeIconBounds = remember { mutableStateOf<List<Rect>>(emptyList()) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var openFolderRect by remember { mutableStateOf<android.graphics.Rect?>(null) }
    val widgetsProgress by animateFloatAsState(
        targetValue = if (widgetsEditing) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "widget-edit-progress",
    )

    // One shared capture session feeds every visualizer widget; it only runs
    // while one is on the grid and the launcher is in the foreground.
    val visualizerState = rememberVisualizerState(
        enabled = (if (widgetsEditing) widgetDraft else widgetStore.saved)
            .any { it.type == WidgetType.VISUALIZER },
    )
    // Collapsing keeps edit mode (and the sheet's tab/scroll state) alive; only
    // the panel itself slides away, leaving a small pill that reopens it. A drag
    // or resize collapses it and leaves it collapsed, so the lower grid rows
    // stay visible after the widget is dropped instead of being hidden again.
    var widgetSheetCollapsed by remember { mutableStateOf(false) }
    val widgetSheetCollapsedProgress by animateFloatAsState(
        targetValue = if (widgetSheetCollapsed) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "widget-sheet-collapsed",
    )

    fun openWidgets() {
        controller.close()
        settingsOpen = false
        wallpaperManagerOpen = false
        widgetDraft = widgetStore.saved
        selectedWidgetId = widgetDraft.firstOrNull()?.id
        widgetSheetCollapsed = false
        widgetsEditing = true
    }

    fun saveWidgets() {
        widgetStore.save(widgetDraft)
        appWidgetHost.deleteUnusedAppWidgetIds(widgetDraft)
        widgetsEditing = false
        selectedWidgetId = null
        systemWidgetPickerOpen = false
    }

    fun cancelWidgets() {
        widgetsEditing = false
        selectedWidgetId = null
        systemWidgetPickerOpen = false
        // Discard ids allocated during this edit session, but keep everything
        // still in the saved layout: deleting a widget then cancelling is safe.
        appWidgetHost.deleteUnusedAppWidgetIds(widgetStore.saved)
    }

    fun addWidget(type: WidgetType) {
        val position = nextFreePosition(type, widgetDraft) ?: return
        val item = WidgetItem(
            type = type,
            column = position.first,
            row = position.second,
            width = type.defaultWidth,
            height = type.defaultHeight,
            shape = type.defaultShape,
        )
        widgetDraft = widgetDraft + item
        selectedWidgetId = item.id
        if (type == WidgetType.VISUALIZER && !hasAudioPermission(context)) {
            visualizerState.enableAudio()
        }
    }

    // --- External Android AppWidgets -------------------------------------
    var pendingExternalWidget by remember { mutableStateOf<PendingExternalWidget?>(null) }

    fun placeExternalWidget(pending: PendingExternalWidget) {
        val position = nextFreePosition(WidgetType.EXTERNAL, widgetDraft)
        if (position == null) {
            appWidgetHost.deleteAppWidgetId(pending.appWidgetId)
            pendingExternalWidget = null
            return
        }
        val item = WidgetItem(
            type = WidgetType.EXTERNAL,
            column = position.first,
            row = position.second,
            width = WidgetType.EXTERNAL.defaultWidth,
            height = WidgetType.EXTERNAL.defaultHeight,
            shape = WidgetType.EXTERNAL.defaultShape,
            appWidgetId = pending.appWidgetId,
        )
        widgetDraft = widgetDraft + item
        selectedWidgetId = item.id
        widgetsEditing = true
        systemWidgetPickerOpen = false
        pendingExternalWidget = null
    }

    // AppWidgetHost.startAppWidgetConfigureActivityForResult() returns void, so
    // the Activity Result API needs an IntentSender for the same configure
    // activity. This keeps cancellation and success in the same launcher flow.
    val configureAppWidgetLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val pending = pendingExternalWidget ?: return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            placeExternalWidget(pending)
        } else {
            appWidgetHost.deleteAppWidgetId(pending.appWidgetId)
            pendingExternalWidget = null
        }
    }

    fun configureOrPlaceExternalWidget(pending: PendingExternalWidget) {
        pendingExternalWidget = pending
        val configure = pending.info.configure
        if (configure == null) {
            placeExternalWidget(pending)
            return
        }
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .setComponent(configure)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
        val sender = PendingIntent.getActivity(
            context,
            pending.appWidgetId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ).intentSender
        runCatching {
            configureAppWidgetLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }.onFailure {
            appWidgetHost.deleteAppWidgetId(pending.appWidgetId)
            pendingExternalWidget = null
        }
    }

    val bindAppWidgetLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = pendingExternalWidget ?: return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            configureOrPlaceExternalWidget(pending)
        } else {
            appWidgetHost.deleteAppWidgetId(pending.appWidgetId)
            pendingExternalWidget = null
        }
    }

    fun beginExternalWidget(choice: WidgetProviderChoice) {
        val id = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrNull() ?: return
        val pending = PendingExternalWidget(id, choice.info, choice.label)
        val manager = AppWidgetManager.getInstance(context)
        if (runCatching {
                manager.bindAppWidgetIdIfAllowed(id, choice.info.provider)
            }.getOrDefault(false)
        ) {
            configureOrPlaceExternalWidget(pending)
            return
        }
        pendingExternalWidget = pending
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, choice.info.provider)
        runCatching { bindAppWidgetLauncher.launch(intent) }.onFailure {
            appWidgetHost.deleteAppWidgetId(id)
            pendingExternalWidget = null
        }
    }

    fun updateWidget(item: WidgetItem) {
        val next = item.clamped()
        widgetDraft = widgetDraft.map { if (it.id == next.id) next else it }

        // A widget growing or moving over home icons nudges those icons into
        // the next free cell instead of letting them sit underneath it.
        val blocked = widgetDraft.flatMap { w ->
            (0 until w.width).flatMap { dx ->
                (0 until w.height).map { dy -> (w.column + dx) to (w.row + dy) }
            }
        }.toSet()
        val icons = homeIconStore.saved.toMutableList()
        var movedAny = false
        icons.forEachIndexed { index, icon ->
            val covered = (0 until icon.width).any { dx ->
                (0 until icon.height).any { dy ->
                    (icon.column + dx) to (icon.row + dy) in blocked
                }
            }
            if (!covered) return@forEachIndexed
            val others = icons.filter { it.id != icon.id }
            var placed = false
            for (row in 0..HOME_ICON_ROWS - icon.height) {
                for (col in 0..HOME_ICON_COLUMNS - icon.width) {
                    val candidate = icon.copy(column = col, row = row)
                    if (fits(candidate, others, blocked)) {
                        icons[index] = candidate
                        movedAny = true
                        placed = true
                        break
                    }
                }
                if (placed) break
            }
        }
        if (movedAny) homeIconStore.save(icons)
    }

    fun removeWidget(id: String) {
        widgetDraft = widgetDraft.filter { it.id != id }
        if (selectedWidgetId == id) selectedWidgetId = widgetDraft.firstOrNull()?.id
    }
    var shortcutEditorId by remember { mutableStateOf<String?>(null) }
    var shortcutEditorPackages by remember { mutableStateOf<List<String>>(emptyList()) }
    fun openShortcutEditor() {
        val id = selectedWidgetId ?: return
        val item = widgetDraft.firstOrNull { it.id == id } ?: return
        shortcutEditorPackages = if (item.shortcutPackages.isNotEmpty()) item.shortcutPackages else activeDockSettings.packages.take(4)
        shortcutEditorId = id
    }
    fun saveShortcutEditor() {
        val id = shortcutEditorId ?: return
        widgetDraft = widgetDraft.map { if (it.id == id) it.copy(shortcutPackages = shortcutEditorPackages.take(4)) else it }
        shortcutEditorId = null
    }
    fun cancelShortcutEditor() {
        shortcutEditorId = null
    }

    /** A fresh HOME intent always lands on the plain home screen. */
    fun returnToHome() {
        if (dockEditing) cancelDockEdit()
        if (widgetsEditing) cancelWidgets()
        shortcutEditorId = null
        systemWidgetPickerOpen = false
        pendingExternalWidget = null
        openFolderId = null
        openFolderRect = null
        hiddenAppsOpen = false
        hiddenAppsReturnsToSettings = false
        settingsOpen = false
        wallpaperManagerOpen = false
        wallpaperReturnsToSettings = false
        forceDrawerFocus = false
        drawerController.close()
        controller.close()
    }

    fun completeOnboarding() {
        if (!settingsStore.saved.hasCompletedOnboarding) {
            settingsStore.save(settingsStore.saved.copy(hasCompletedOnboarding = true))
        }
        awaitingDefaultRole = false
        onboardingStep = null
    }

    fun advanceOnboarding() {
        onboardingStep = when (onboardingStep) {
            OnboardingStep.LONG_PRESS -> OnboardingStep.DEFAULT_HOME
            OnboardingStep.DEFAULT_HOME,
            null,
            -> {
                completeOnboarding()
                null
            }
        }
    }

    fun replayOnboarding() {
        returnToHome()
        isDefaultLauncher = isNoriDefaultLauncher(context)
        awaitingDefaultRole = false
        sawWallpaperOpen = false
        onboardingStep = OnboardingStep.LONG_PRESS
    }

    LaunchedEffect(homeIntentTick) {
        if (homeIntentTick > 0) returnToHome()
    }
    LaunchedEffect(controller.phase, wallpaperManagerOpen) {
        if (onboardingStep != OnboardingStep.LONG_PRESS) return@LaunchedEffect
        val selectorOpen = controller.phase != BeltPhase.CLOSED || wallpaperManagerOpen
        if (selectorOpen) {
            sawWallpaperOpen = true
        } else if (sawWallpaperOpen) {
            // Wait for the selector to close so the finger that long-pressed
            // cannot fall through onto the centered default-home buttons.
            sawWallpaperOpen = false
            advanceOnboarding()
        }
    }

    fun flipBeltSide() {
        val next = if (settingsStore.saved.beltSide == TiltDirection.RIGHT) {
            TiltDirection.LEFT
        } else {
            TiltDirection.RIGHT
        }
        settingsStore.save(settingsStore.saved.copy(beltSide = next))
    }

    val sideAnim = animateFloatAsState(
        targetValue = if (settings.beltSide == TiltDirection.RIGHT) 1f else -1f,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.78f),
        label = "belt-side",
    )

    var rippleTrigger by remember { mutableIntStateOf(0) }
    var rippleColor by remember { mutableStateOf(Color.White) }

    val palette by produceState(initialValue = emptyList<Int>(), key1 = context, key2 = activePreset) {
        value = withContext(Dispatchers.Default) {
            PaletteExtractor.forPreset(context, activePreset)
        }
    }
    val topLuminance by produceState<Float?>(initialValue = null, key1 = context, key2 = activePreset) {
        value = withContext(Dispatchers.Default) {
            PaletteExtractor.topRegionLuminance(context, activePreset)
        }
    }
    val topIsDark = (topLuminance ?: 0.5f) < 0.45f
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !topIsDark
    }
    val accentTarget = palette.firstOrNull()?.let { Color(it) } ?: Color.White
    val accent by animateColorAsState(
        targetValue = accentTarget,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "belt-accent",
    )

    // Start the one-time app/icon load at launcher startup, not on first drag.
    // Key themed icons off the target color: the animated accent changes on
    // every frame and would otherwise restart the whole reload mid-transition.
    val drawerIconPx = with(density) { 52.dp.toPx().toInt().coerceAtLeast(1) }
    val iconCornerRadiusPx = with(density) { settings.iconCornerRadius.dp.toPx() }
    val iconPacks = rememberInstalledIconPacks()
    val apps = rememberInstalledApps(
        iconPx = drawerIconPx,
        themedColor = accentTarget.toArgb(),
        iconCornerRadiusPx = iconCornerRadiusPx,
        iconPackPackage = settings.iconPackPackage,
    )

    val beltBackActive = remember { mutableStateOf(false) }
    val drawerBackActive = remember { mutableStateOf(false) }

    // Read from the root pointer handler as a stable State holder so the
    // gesture block never captures a stale null rectangle.
    val dockBounds = remember { mutableStateOf<Rect?>(null) }

    BackHandler(
        enabled = systemWidgetPickerOpen || hiddenAppsOpen || dockEditing ||
            widgetsEditing || settingsOpen || wallpaperManagerOpen,
    ) {
        when {
            systemWidgetPickerOpen -> systemWidgetPickerOpen = false
            hiddenAppsOpen -> {
                hiddenAppsOpen = false
                if (hiddenAppsReturnsToSettings) settingsOpen = true
            }
            dockEditing -> cancelDockEdit()
            widgetsEditing -> cancelWidgets()
            wallpaperManagerOpen -> {
                wallpaperManagerOpen = false
                if (wallpaperReturnsToSettings) settingsOpen = true
            }
            settingsOpen -> settingsOpen = false
        }
    }

    PredictiveBackHandler(
        enabled = controller.phase != BeltPhase.CLOSED &&
            !settingsOpen && !wallpaperManagerOpen && !hiddenAppsOpen &&
            !systemWidgetPickerOpen && !dockEditing && !widgetsEditing,
    ) { events ->
        try {
            events.collect { event ->
                beltBackActive.value = true
                controller.onBackProgress(event.progress)
            }
            if (beltBackActive.value) controller.close()
        } catch (_: CancellationException) {
            if (beltBackActive.value) controller.cancelBack()
        } finally {
            beltBackActive.value = false
        }
    }

    PredictiveBackHandler(
        enabled = drawerController.phase != DrawerPhase.CLOSED &&
            !settingsOpen && !wallpaperManagerOpen && !hiddenAppsOpen &&
            !systemWidgetPickerOpen && !dockEditing && !widgetsEditing,
    ) { events ->
        try {
            events.collect { event ->
                drawerBackActive.value = true
                drawerController.onBackProgress(event.progress)
            }
            if (drawerBackActive.value) drawerController.close()
        } catch (_: CancellationException) {
            if (drawerBackActive.value) drawerController.cancelBack()
        } finally {
            drawerBackActive.value = false
        }
    }

    val screenHeightPx = context.resources.displayMetrics.heightPixels.toFloat()

    LaunchedEffect(settings.dockVisible) {
        if (!settings.dockVisible) dockBounds.value = null
    }

    // Folders blur the screen behind their popup so the card reads cleanly.
    val folderBlur by animateDpAsState(
        targetValue = if (openFolderId != null) 20.dp else 0.dp,
    )

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Slight overscan hides black edges while the wallpaper
                    // drifts. Offsets are read here in the layer phase, so a
                    // sensor tick cannot recompose the launcher tree.
                    scaleX = parallaxScale
                    scaleY = parallaxScale
                    translationX = parallax.offsetX.floatValue * parallaxShiftPx
                    translationY = parallax.offsetY.floatValue * parallaxShiftPx
                }
                .then(
                    if (folderBlur > 0.dp) {
                        Modifier.blur(folderBlur, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    } else {
                        Modifier
                    },
                )
                .hazeSource(state = hazeState),
        ) {
            if (activePreset != null) {
                val irisTargetPreset = if (irisAnimating) presets.firstOrNull { it.id == irisTargetId } else null
                IrisWallpaperLayer(
                    current = irisTargetPreset ?: activePreset,
                    previous = if (irisAnimating) activePreset else null,
                    tapCenter = irisTapCenter,
                    isAnimating = irisAnimating,
                    blurRadius = {
                        val base = if (irisAnimating) (irisTargetPreset ?: activePreset) else activePreset
                        base.blurRadius + controller.progress.value * 6f
                    },
                    grainIntensity = 0f,
                    onAnimationEnd = {
                        irisTargetId?.let { setActiveWallpaper(it) }
                        irisAnimating = false
                        irisPrevious = null
                        irisTapCenter = null
                        irisTargetId = null
                    },
                )
            } else {
                Box(Modifier.fillMaxSize().background(Color(0xFF0B1020)))
            }
        }

        // Depth scrim keeps the editor islands legible over any wallpaper.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = editProgress * 0.24f }
                .background(Color(0xFF05080F)),
        )

        // One full-screen surface: long-press opens the belt, vertical drag
        // opens the drawer from anywhere on the home screen.
        if (controller.phase == BeltPhase.CLOSED &&
            !dockEditing && !widgetsEditing && !settingsOpen && !wallpaperManagerOpen
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
                        // Shorter travel than 0.6 screens: a normal half-screen
                        // pull now clearly commits while still tracking 1:1.
                        val dragSpanPx = screenHeightPx * 0.42f
                        coroutineScope {
                            awaitPointerEventScope {
                                // Stay alive for every gesture. Returning from this
                                // block once permanently killed home input after
                                // the first drawer open.
                                while (true) {
                                    var downChange: PointerInputChange? = null
                                    while (downChange == null) {
                                        downChange = awaitPointerEvent()
                                            .changes
                                            .firstOrNull { it.pressed }
                                    }
                                    val down = downChange!!

                                    // Dock icons own their taps. Skipping the
                                    // whole gesture here keeps a launch tap
                                    // from also opening the drawer.
                                    val x = down.position.x.toInt()
                                    val y = down.position.y.toInt()
                                    // Widgets own their taps and edit gestures;
                                    // home long-press/drawer must not fire on top.
                                    if (dockBounds.value?.contains(x, y) == true ||
                                        widgetBounds.value.any { it.contains(x, y) } ||
                                        homeIconBounds.value.any { it.contains(x, y) }
                                    ) {
                                        continue
                                    }

                                    var moved = false
                                    var longPressFired = false
                                    var dragging = false
                                    var totalDrag = 0f
                                    var currentProgress = 0f
                                    var peakProgress = 0f
                                    var lastY = down.position.y
                                    var lastTime = down.uptimeMillis
                                    var velocity = 0f

                                    val longPressJob = launch {
                                        delay(ViewConfiguration.getLongPressTimeout().toLong())
                                        val drawerReadyForBelt =
                                            drawerController.phase == DrawerPhase.CLOSED ||
                                                drawerController.phase == DrawerPhase.CLOSING
                                        if (!moved && !longPressFired &&
                                            controller.phase == BeltPhase.CLOSED &&
                                            drawerReadyForBelt
                                        ) {
                                            longPressFired = true
                                            if (drawerController.phase == DrawerPhase.CLOSING) {
                                                drawerController.close { controller.open() }
                                            } else {
                                                controller.open()
                                            }
                                        }
                                    }

                                    var notificationExpanded = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: break
                                        val y = change.position.y
                                        val dy = y - lastY
                                        val totalDy = y - down.position.y
                                        val totalDx = abs(x - down.position.x)

                                        if (!moved && abs(totalDy) > touchSlop && abs(totalDy) > totalDx) {
                                            moved = true
                                            longPressJob.cancel()
                                            // Swipe down from empty home area => expand notifications
                                            if (totalDy > 0f && settings.swipeDownNotifications) {
                                                expandNotificationsPanel(context)
                                                notificationExpanded = true
                                                change.consume()
                                                break
                                            }
                                        }

                                        val drawerClosed =
                                            drawerController.phase == DrawerPhase.CLOSED
                                        val reopeningWhileClosing =
                                            drawerController.phase == DrawerPhase.CLOSING && dy < 0f
                                        // Only treat as drawer drag on upward swipes (totalDy < 0) after moved
                                        if (moved && !notificationExpanded && totalDy < 0f && !longPressFired &&
                                            controller.phase == BeltPhase.CLOSED &&
                                            (drawerClosed || reopeningWhileClosing)
                                        ) {
                                            if (!dragging) {
                                                dragging = true
                                                lastTime = change.uptimeMillis
                                                totalDrag = if (drawerClosed) {
                                                    0f
                                                } else {
                                                    (1f - drawerController.progress.value) * dragSpanPx
                                                }
                                            }
                                            val now = change.uptimeMillis
                                            val dt = (now - lastTime).coerceAtLeast(1L)
                                            lastTime = now
                                            velocity = (-dy / dt) * 1000f
                                            totalDrag += -dy
                                            currentProgress =
                                                (totalDrag / dragSpanPx).coerceIn(0f, 1f)
                                            if (currentProgress > peakProgress) {
                                                peakProgress = currentProgress
                                            }
                                            drawerController.scrub(currentProgress)
                                            change.consume()
                                        }

                                        lastY = y
                                        if (!change.pressed) break
                                    }

                                    longPressJob.cancel()
                                    if (notificationExpanded) continue
                                    if (!moved && !longPressFired && !dragging &&
                                        down.position.y >= screenHeightPx * 0.78f
                                    ) {
                                        drawerController.open()
                                    }
                                    if (dragging && drawerController.phase != DrawerPhase.CLOSED) {
                                        val retreat = peakProgress - currentProgress
                                        val flickBoost =
                                            (velocity / 5000f).coerceIn(0f, 0.28f)
                                        val settleProgress =
                                            (currentProgress + flickBoost).coerceIn(0f, 1f)
                                        val commitOpen = when {
                                            retreat > 0.1f -> false
                                            velocity < -220f -> false
                                            velocity > 260f && settleProgress > 0.18f -> true
                                            else -> settleProgress >= 0.38f
                                        }
                                        if (commitOpen) {
                                            drawerController.open()
                                        } else {
                                            drawerController.close()
                                        }
                                    }
                                }
                            }
                        }
                    },
            )
        }

        // Zoomed-out, `/` tilted home layer.
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (folderBlur > 0.dp) {
                        Modifier.blur(folderBlur, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                    } else {
                        Modifier
                    },
                )
                .graphicsLayer {
                    val t = controller.progress.value
                    val e = editProgress
                    val scale = (1f - 0.25f * t) * (1f - 0.08f * e)
                    scaleX = scale
                    scaleY = scale
                    // Foreground drifts against the wallpaper for real depth.
                    translationX = -parallax.offsetX.floatValue * foregroundShiftPx
                    translationY = -parallax.offsetY.floatValue * foregroundShiftPx
                    rotationZ = TiltDirection.RIGHT.homeRotationZ * sideAnim.value * t
                    rotationY = TiltDirection.RIGHT.homeRotationY * sideAnim.value * t
                    cameraDistance = 16f * density.density
                    // No drawer dim: the frosted sheet supplies its own tint.
                    // Dock edit mode replaces the home layer with its overlay.
                    alpha = (1f - 0.38f * t) * (1f - e)
                },
        ) {
            WidgetLayer(
                items = if (widgetsEditing) widgetDraft else widgetStore.saved,
                apps = apps,
                dockPackages = activeDockSettings.packages,
                hazeState = hazeState,
                host = appWidgetHost,
                palette = palette,
                accent = accent,
                visualizer = visualizerState,
                iconPack = settings.iconPack,
                iconRadius = settings.iconCornerRadius,
                packPackage = settings.iconPackPackage,
                editing = widgetsEditing,
                selectedId = selectedWidgetId,
                onSelect = { selectedWidgetId = it },
                onRemove = { removeWidget(it) },
                onChange = { updateWidget(it) },
                onBounds = { widgetBounds.value = it },
                onDragActive = { active -> if (active) widgetSheetCollapsed = true },
                onOpenSearch = {
                    forceDrawerFocus = true
                    drawerController.open()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp),
            )

            val blockedIconCells = widgetStore.saved.flatMap { w2 ->
                (0 until w2.width).flatMap { dx ->
                    (0 until w2.height).map { dy -> (w2.column + dx) to (w2.row + dy) }
                }
            }.toSet()

            fun moveHomeIcon(id: String, newCol: Int, newRow: Int) {
                val current = homeIconStore.saved
                val target = current.firstOrNull { it.id == id } ?: return
                val moved = target.copy(column = newCol, row = newRow).clamped()

                if (target.width == 1 && target.height == 1) {
                    val others = current.filter { it.id != id }
                    val onto = others.firstOrNull { other ->
                        moved.column >= other.column && moved.column < other.column + other.width &&
                            moved.row >= other.row && moved.row < other.row + other.height
                    }
                    if (onto != null && onto.width == 1 && onto.height == 1) {
                        val newList = current.filter { it.id != id && it.id != onto.id }.toMutableList()
                        val folderPkgs = if (onto.isFolder) {
                            onto.folderPackages.toMutableList()
                        } else {
                            mutableListOf<String>().apply {
                                if (onto.packageName.isNotBlank()) add(onto.packageName)
                            }
                        }
                        if (target.packageName.isNotBlank()) folderPkgs.add(target.packageName)
                        if (target.isFolder) folderPkgs.addAll(target.folderPackages)
                        newList.add(
                            onto.copy(
                                packageName = "",
                                isFolder = true,
                                folderName = if (onto.isFolder) onto.folderName else "Folder",
                                folderPackages = folderPkgs.distinct(),
                            ),
                        )
                        homeIconStore.save(newList)
                        return
                    }
                }
                if (fits(moved, current.filter { it.id != id }, blockedIconCells)) {
                    homeIconStore.save(current.map { if (it.id == id) moved else it })
                }
            }

            HomeIconLayer(
                items = homeIconStore.saved,
                apps = apps,
                iconPack = settings.iconPack,
                iconRadius = settings.iconCornerRadius,
                packPackage = settings.iconPackPackage,
                iconSizeDp = settings.homeIconSize,
                enabled = settings.homeIconsEnabled,
                hazeState = hazeState,
                onBounds = { homeIconBounds.value = it },
                onRemove = { id -> homeIconStore.save(homeIconStore.saved.filterNot { it.id == id }) },
                onResize = { id, w, h ->
                    val current = homeIconStore.saved
                    val target = current.firstOrNull { it.id == id } ?: return@HomeIconLayer
                    val resized = target.copy(width = w.coerceIn(1, HOME_ICON_MAX_SPAN), height = h.coerceIn(1, HOME_ICON_MAX_SPAN)).clamped()
                    val blocked = widgetStore.saved.flatMap { w2 ->
                        (0 until w2.width).flatMap { dx -> (0 until w2.height).map { dy -> (w2.column + dx) to (w2.row + dy) } }
                    }.toSet()
                    if (fits(resized, current.filter { it.id != id }, blocked)) {
                        homeIconStore.save(current.map { if (it.id == id) resized else it })
                    }
                },
                onMoveEnd = { id, newCol, newRow ->
                    moveHomeIcon(id, newCol, newRow)
                },
                onOpenFolder = { id, rect -> openFolderId = id; openFolderRect = rect },
                blockedCells = blockedIconCells,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp),
            )

            // Silhouette frost over icons/widgets while the belt is open.
            // Alpha is read in the layer so no composable enters/leaves per frame.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = controller.progress.value * 0.05f }
                    .background(Color.White),
            )

            if (settings.dockVisible) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer { alpha = 1f - widgetsProgress },
                ) {
                    HomeDock(
                        apps = apps,
                        settings = activeDockSettings,
                        preset = activePreset,
                        hazeState = hazeState,
                        iconPack = settings.iconPack,
                        iconRadius = settings.iconCornerRadius,
                        packPackage = settings.iconPackPackage,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = 16.dp),
                        onBounds = { dockBounds.value = it },
                        onEditRequest = { beginDockEdit() },
                    )
                }
            }
        }

        // Folder popup. Grows out of the tile and edits the folder in place.
        FolderPopup(
            open = openFolderId != null,
            folder = openFolderId?.let { fid -> homeIconStore.saved.firstOrNull { it.id == fid && it.isFolder } },
            tileRect = openFolderRect,
            apps = apps,
            iconPack = settings.iconPack,
            iconRadius = settings.iconCornerRadius,
            packPackage = settings.iconPackPackage,
            hazeState = hazeState,
            accent = accent,
            // Folders may hold any number of apps while the popup is open; the
            // one-or-none case is settled on close so the picker never vanishes
            // mid-edit.
            onUpdate = { name, packages ->
                val id = openFolderId ?: return@FolderPopup
                homeIconStore.save(
                    homeIconStore.saved.map {
                        if (it.id == id) it.copy(folderName = name, folderPackages = packages) else it
                    },
                )
            },
            onDismiss = {
                val id = openFolderId
                val folder = homeIconStore.saved.firstOrNull { it.id == id }
                if (id != null && folder != null && folder.folderPackages.size < 2) {
                    homeIconStore.save(
                        if (folder.folderPackages.isEmpty()) {
                            // An emptied folder has nothing left to show.
                            homeIconStore.saved.filterNot { it.id == id }
                        } else {
                            // Like Launcher3: a one-app folder becomes a plain icon.
                            homeIconStore.saved.map {
                                if (it.id == id) {
                                    it.copy(
                                        packageName = folder.folderPackages.first(),
                                        isFolder = false,
                                        folderName = "Folder",
                                        folderPackages = emptyList(),
                                    )
                                } else {
                                    it
                                }
                            }
                        },
                    )
                }
                openFolderId = null
                openFolderRect = null
            },
        )

        // Compose by phase, not by progress: a stale progress value must never
        // leave an invisible full-screen touch layer behind.
        if (controller.phase != BeltPhase.CLOSED) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val switcherModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = controller.progress.value }

                fun changeActive(index: Int) {
                    val safe = index.coerceIn(0, visiblePresets.lastIndex)
                    val id = visiblePresets[safe].id
                    presets.indexOfFirst { it.id == id }
                        .takeIf { it >= 0 }
                        ?.let { setActiveWallpaper(it) }
                }

                fun commitSelection(index: Int, origin: Offset) {
                    val safe = index.coerceIn(0, visiblePresets.lastIndex)
                    val id = visiblePresets[safe].id
                    rippleColor = palette.firstOrNull()?.let { Color(it) } ?: accent
                    rippleTrigger += 1
                    if (id != activePreset.id) {
                        irisPrevious = activePreset
                        irisTapCenter = origin
                        irisTargetId = id
                        irisAnimating = true
                    }
                    controller.close()
                }

                // The Belt itself is unchanged. This only converts the tap into
                // the selected card's measured center for the shared iris.
                fun centeredBeltOffset(index: Int): Offset {
                    val spacingPx = with(density) { 172.dp.toPx() }
                    val cardWidthPx = with(density) { 244.dp.toPx() }
                    val edgePx = with(density) { 20.dp.toPx() }
                    val widthPx = with(density) { maxWidth.toPx() }
                    val rightBelt = (sideAnim.value.coerceIn(-1f, 1f) + 1f) / 2f
                    val cardX = edgePx + rightBelt * (widthPx - cardWidthPx - edgePx * 2f)
                    val centerY = with(density) { maxHeight.toPx() } / 2f
                    return Offset(
                        x = cardX + cardWidthPx / 2f,
                        y = centerY + (index - activeVisibleIndex) * spacingPx,
                    )
                }

                when (settings.wallpaperSwitcherStyle) {
                    WallpaperSwitcherStyle.BELT -> TiltedBelt(
                        presets = visiblePresets,
                        activeIndex = activeVisibleIndex,
                        accent = accent,
                        onActiveIndexChange = { index -> changeActive(index) },
                        onSelect = { index, _ ->
                            commitSelection(index, centeredBeltOffset(index))
                        },
                        modifier = switcherModifier,
                        side = { sideAnim.value },
                    )

                    WallpaperSwitcherStyle.HEX_S_CURVE -> HexSCurveSwitcher(
                        presets = visiblePresets,
                        activeIndex = activeVisibleIndex,
                        accent = accent,
                        onActiveIndexChange = { index -> changeActive(index) },
                        onSelect = { index, origin -> commitSelection(index, origin) },
                        modifier = switcherModifier,
                    )

                    WallpaperSwitcherStyle.ORBIT_ARC -> OrbitArcSwitcher(
                        presets = visiblePresets,
                        activeIndex = activeVisibleIndex,
                        accent = accent,
                        onActiveIndexChange = { index -> changeActive(index) },
                        onSelect = { index, origin -> commitSelection(index, origin) },
                        modifier = switcherModifier,
                        side = { sideAnim.value },
                    )

                    WallpaperSwitcherStyle.DEPTH_DECK -> DepthDeckSwitcher(
                        presets = visiblePresets,
                        activeIndex = activeVisibleIndex,
                        accent = accent,
                        onActiveIndexChange = { index -> changeActive(index) },
                        onSelect = { index, origin -> commitSelection(index, origin) },
                        modifier = switcherModifier,
                    )
                }

                SwitcherStylePill(
                    style = settings.wallpaperSwitcherStyle,
                    accent = accent,
                    onSelect = { style ->
                        settingsStore.save(settingsStore.saved.copy(wallpaperSwitcherStyle = style))
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp)
                        .graphicsLayer { alpha = controller.progress.value },
                )

                BeltRail(
                    hazeState = hazeState,
                    side = { sideAnim.value },
                    progress = { controller.progress.value },
                    accent = accent,
                    onSettings = { openSettings() },
                    onWidgets = { openWidgets() },
                    onFlip = { flipBeltSide() },
                    onWallpapers = { openWallpaperManager(fromSettings = false) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Same rule for the drawer: once the controller says CLOSED the sheet
        // is removed, so it cannot keep eating swipes or long-presses.
        if (drawerController.phase != DrawerPhase.CLOSED) {
            AppDrawer(
                apps = apps,
                accent = accent,
                iconPack = settings.iconPack,
                iconRadius = settings.iconCornerRadius,
                packPackage = settings.iconPackPackage,
                hazeState = hazeState,
                controller = drawerController,
                onDismiss = { drawerController.close() },
                style = settings.drawerStyle,
                autoOpenKeyboard = settings.autoOpenKeyboard || forceDrawerFocus,
                hiddenApps = settings.hiddenAppPackages,
                hideHiddenAppsEverywhere = settings.hideHiddenAppsEverywhere,
                onAddToHome = { pkg ->
                    val current = homeIconStore.saved
                    if (current.any { it.packageName == pkg && !it.isFolder }) return@AppDrawer
                    val blocked = widgetStore.saved.flatMap { w ->
                        (0 until w.width).flatMap { dx -> (0 until w.height).map { dy -> (w.column + dx) to (w.row + dy) } }
                    }.toSet()
                    val pos = nextFreeIconPosition(current, blocked) ?: return@AppDrawer
                    homeIconStore.save(current + HomeIconItem(packageName = pkg, column = pos.first, row = pos.second))
                },
                onAddToDock = { pkg ->
                    val current = dockStore.saved
                    val packages = (listOf(pkg) + current.packages.filter { it != pkg }).take(7)
                    dockStore.save(current.copy(packages = packages))
                },
                onAppInfo = { pkg ->
                    runCatching {
                        context.startActivity(
                            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.parse("package:$pkg"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
                onUninstall = { pkg ->
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_DELETE)
                                .setData(Uri.parse("package:$pkg"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
                interactive = drawerController.phase == DrawerPhase.OPEN,
            )
        }

        // Keep the overlay composed through the exit animation; its own
        // graphicsLayer reads editProgress, so no per-frame recomposition.
        if (dockEditing || editProgress > 0f) {
            DockEditOverlay(
                apps = apps,
                preset = activePreset,
                presets = presets,
                draft = dockDraft,
                hazeState = hazeState,
                onDraftChange = { dockDraft = it },
                onSave = { saveDockEdit() },
                onCancel = { cancelDockEdit() },
                onWallpaperPreview = { index ->
                    setActiveWallpaper(index.coerceIn(0, presets.lastIndex))
                },
                editProgress = { editProgress },
                accent = accent,
                iconPack = settings.iconPack,
                iconRadius = settings.iconCornerRadius,
                packPackage = settings.iconPackPackage,
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedVisibility(
            visible = widgetsEditing,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { it / 5 },
                ),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideOutVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    targetOffsetY = { it / 5 },
                ),
            label = "widget-editor-sheet",
        ) {
            // Only the sheet/pill themselves block taps; the grid above stays
            // fully draggable. Home gestures are already off while editing.
            Box(
                Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                WidgetEditorSheet(
                    items = widgetDraft,
                    selectedId = selectedWidgetId,
                    apps = apps,
                    iconPack = settings.iconPack,
                    iconRadius = settings.iconCornerRadius,
                    packPackage = settings.iconPackPackage,
                    hazeState = hazeState,
                    accent = accent,
                    visualizer = visualizerState,
                    onSelect = { selectedWidgetId = it },
                    onAdd = { addWidget(it) },
                    onAddSystemWidget = { systemWidgetPickerOpen = true },
                    onChange = { updateWidget(it) },
                    onRemove = { removeWidget(it) },
                    onCancel = { cancelWidgets() },
                    onSave = { saveWidgets() },
                    onCollapse = { widgetSheetCollapsed = true },
                    onEditShortcuts = { openShortcutEditor() },
                    modifier = Modifier
                        .graphicsLayer {
                            // Keep the sheet mounted so the open tab and scroll
                            // position survive a minimize/restore.
                            val hidden = widgetSheetCollapsedProgress
                            translationY = hidden * size.height
                            alpha = 1f - hidden
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                )

                // Sits in the grid's dock reserve, so it never covers a widget.
                AnimatedVisibility(
                    visible = widgetSheetCollapsed,
                    enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                        slideInVertically(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            initialOffsetY = { it / 3 },
                        ),
                    exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                        slideOutVertically(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            targetOffsetY = { it / 3 },
                        ),
                    label = "widget-editor-collapsed-pill",
                ) {
                    NoriGlassCard(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(50),
                        tint = Color(0xFF0B101B),
                        opacity = 0.42f,
                        blurRadius = 22.dp,
                        accent = accent,
                        onClick = { widgetSheetCollapsed = false },
                        modifier = Modifier
                            .pressScale()
                            .height(46.dp),
                    ) {
                        Row(
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_rail_widgets),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(accent),
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Edit widgets",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.width(8.dp))
                            Image(
                                painter = painterResource(R.drawable.ic_rail_chevron),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.7f)),
                                // Rail chevron points right; turn it up to mean "expand".
                                modifier = Modifier
                                    .size(16.dp)
                                    .graphicsLayer { rotationZ = -90f },
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = shortcutEditorId != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 4 }),
            label = "shortcut-editor",
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { cancelShortcutEditor() },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier
                        .padding(20.dp)
                        .fillMaxWidth()
                        .background(Color(0xFF121520), RoundedCornerShape(24.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                        .padding(16.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    Text("Shortcuts", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text("Tap apps to add/remove (max 4).", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        shortcutEditorPackages.forEach { pkg ->
                            val app = apps.firstOrNull { it.packageName == pkg }
                            if (app != null) {
                                Box(
                                    Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            shortcutEditorPackages = shortcutEditorPackages.filter { it != pkg }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        bitmap = app.displayIcon(settings.iconPack, settings.iconPackPackage),
                                        contentDescription = app.label,
                                        modifier = Modifier.size(30.dp).clip(RoundedCornerShape(settings.iconCornerRadius.dp)),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val ranked = remember(apps) { FuzzySearch.rank(apps, "") }
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.height(280.dp).fillMaxWidth(),
                    ) {
                        items(ranked.size) { idx ->
                            val app = ranked[idx]
                            val selected = shortcutEditorPackages.contains(app.packageName)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        shortcutEditorPackages = if (selected) {
                                            shortcutEditorPackages.filter { it != app.packageName }
                                        } else if (shortcutEditorPackages.size < 4) {
                                            shortcutEditorPackages + app.packageName
                                        } else {
                                            shortcutEditorPackages
                                        }
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    bitmap = app.displayIcon(settings.iconPack, settings.iconPackPackage),
                                    contentDescription = app.label,
                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(settings.iconCornerRadius.dp)),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(app.label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                if (selected) Text("✓", color = Color(0xFF34D399))
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Cancel",
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier
                                .clickable { cancelShortcutEditor() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                        Text(
                            text = "Save",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable { saveShortcutEditor() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = settingsOpen,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    initialOffsetY = { it / 10 },
                ),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideOutVertically(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    targetOffsetY = { it / 10 },
                ),
            label = "settings-screen",
        ) {
            SettingsScreen(
                settings = settings,
                hazeState = hazeState,
                accent = accent,
                onBack = { settingsOpen = false },
                onBeltSideToggle = { flipBeltSide() },
                onWallpaperSwitcherStyleChange = { style ->
                    settingsStore.save(settingsStore.saved.copy(wallpaperSwitcherStyle = style))
                },
                onDrawerStyleChange = { style ->
                    settingsStore.save(settingsStore.saved.copy(drawerStyle = style))
                },
                onAutoOpenKeyboardToggle = {
                    settingsStore.save(
                        settingsStore.saved.copy(autoOpenKeyboard = !settings.autoOpenKeyboard),
                    )
                },
                onHomeIconsToggle = {
                    settingsStore.save(settingsStore.saved.copy(homeIconsEnabled = !settings.homeIconsEnabled))
                },
                onSwipeDownNotificationsToggle = {
                    settingsStore.save(settingsStore.saved.copy(swipeDownNotifications = !settings.swipeDownNotifications))
                },
                onDockVisibleToggle = {
                    settingsStore.save(settingsStore.saved.copy(dockVisible = !settings.dockVisible))
                },
                onParallaxToggle = {
                    settingsStore.save(
                        settingsStore.saved.copy(parallaxEnabled = !settings.parallaxEnabled),
                    )
                },
                onParallaxIntensityChange = { intensity ->
                    settingsStore.save(
                        settingsStore.saved.copy(parallaxIntensity = intensity.coerceIn(0f, 1f)),
                    )
                },
                iconPacks = iconPacks,
                onIconPackChange = { pack ->
                    settingsStore.save(
                        settingsStore.saved.copy(iconPack = pack, iconPackPackage = null),
                    )
                },
                onIconPackPackageChange = { packageName ->
                    settingsStore.save(
                        settingsStore.saved.copy(iconPackPackage = packageName),
                    )
                },
                onIconCornerRadiusChange = { radius ->
                    settingsStore.save(settingsStore.saved.copy(iconCornerRadius = radius))
                },
                onHomeIconSizeChange = { size ->
                    settingsStore.save(settingsStore.saved.copy(homeIconSize = size))
                },
                dockPreview = {
                    HomeDock(
                        apps = apps,
                        settings = activeDockSettings,
                        preset = activePreset,
                        hazeState = hazeState,
                        iconPack = settings.iconPack,
                        iconRadius = settings.iconCornerRadius,
                        packPackage = settings.iconPackPackage,
                    )
                },
                onOpenDockEditor = {
                    settingsOpen = false
                    beginDockEdit()
                },
                onOpenWallpaperManager = { openWallpaperManager(fromSettings = true) },
                onOpenHiddenApps = { openHiddenApps() },
                onExportRice = { includeWallpapers ->
                    exportIncludeWallpapers = includeWallpapers
                    exportRiceLauncher.launch("setup.nori")
                },
                onImportRice = { importRiceLauncher.launch(arrayOf("*/*")) },
                isDefaultLauncher = isDefaultLauncher,
                onSetDefaultLauncher = {
                    openDefaultLauncherSettings(context)
                },
                onReplayWalkthrough = { replayOnboarding() },
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedVisibility(
            visible = hiddenAppsOpen,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInHorizontally(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    initialOffsetX = { it / 8 },
                ),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideOutHorizontally(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    targetOffsetX = { it / 8 },
                ),
            label = "hidden-apps-screen",
        ) {
            HiddenAppsScreen(
                apps = apps,
                hiddenPackages = settings.hiddenAppPackages,
                hideEverywhere = settings.hideHiddenAppsEverywhere,
                hazeState = hazeState,
                accent = accent,
                onBack = {
                    hiddenAppsOpen = false
                    if (hiddenAppsReturnsToSettings) settingsOpen = true
                },
                onToggleHidden = { packageName, hidden ->
                    val current = settingsStore.saved
                    settingsStore.save(
                        current.copy(
                            hiddenAppPackages = if (hidden) {
                                current.hiddenAppPackages + packageName
                            } else {
                                current.hiddenAppPackages - packageName
                            },
                        ),
                    )
                },
                onToggleHideEverywhere = { enabled ->
                    settingsStore.save(
                        settingsStore.saved.copy(hideHiddenAppsEverywhere = enabled),
                    )
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedVisibility(
            visible = wallpaperManagerOpen,
            enter = fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInHorizontally(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    initialOffsetX = { it / 6 },
                ),
            exit = fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) +
                slideOutHorizontally(
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    targetOffsetX = { it / 6 },
                ),
            label = "wallpaper-manager-screen",
        ) {
            WallpaperManagerScreen(
                presets = presets,
                activeId = activePreset.id,
                hiddenIds = settings.hiddenWallpaperIds,
                hazeState = hazeState,
                onBack = {
                    wallpaperManagerOpen = false
                    if (wallpaperReturnsToSettings) settingsOpen = true
                },
                onSelect = { id, tapOffset ->
                    if (id != activePreset.id) {
                        presets.firstOrNull { it.id == id } ?: return@WallpaperManagerScreen
                        irisPrevious = activePreset
                        irisTapCenter = tapOffset
                        irisTargetId = id
                        irisAnimating = true
                    }
                },
                onToggleHidden = { id ->
                    setWallpaperHidden(id, id !in settingsStore.saved.hiddenWallpaperIds)
                },
                onDelete = { id -> deleteWallpaper(id) },
                onAddWallpaper = { pickWallpaperLauncher.launch("image/*") },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (systemWidgetPickerOpen) {
            SystemWidgetPickerDialog(
                accent = accent,
                onDismiss = { systemWidgetPickerOpen = false },
                onProviderChosen = { beginExternalWidget(it) },
            )
        }

        OnboardingOverlay(
            step = onboardingStep,
            isDefaultLauncher = isDefaultLauncher,
            awaitingDefaultRole = awaitingDefaultRole,
            hazeState = hazeState,
            accent = accent,
            onNext = { advanceOnboarding() },
            onSkip = { completeOnboarding() },
            onSetDefault = {
                if (isDefaultLauncher) {
                    awaitingDefaultRole = false
                    advanceOnboarding()
                } else {
                    awaitingDefaultRole = true
                    openDefaultLauncherSettings(context)
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        SelectionRipple(
            trigger = rippleTrigger,
            color = rippleColor,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
