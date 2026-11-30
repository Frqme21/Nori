package frqme.isa.nori.ui

import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ContentValues
import android.content.Intent
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import android.net.Uri
import android.graphics.Rect
import android.content.Context
import androidx.annotation.StringRes
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import frqme.isa.nori.audio.VisualizerState
import frqme.isa.nori.audio.hasAudioPermission
import frqme.isa.nori.audio.rememberVisualizerState
import frqme.isa.nori.belt.ArcTickerSwitcher
import frqme.isa.nori.belt.BeltPhase
import frqme.isa.nori.belt.BeltRail
import frqme.isa.nori.belt.DepthActionChip
import frqme.isa.nori.belt.DepthDeckSwitcher
import frqme.isa.nori.belt.HexSCurveSwitcher
import frqme.isa.nori.belt.OrbitArcSwitcher
import frqme.isa.nori.belt.SelectionRipple
import frqme.isa.nori.belt.SwitcherStylePill
import frqme.isa.nori.belt.TiltDirection
import frqme.isa.nori.belt.TiltedBelt
import frqme.isa.nori.belt.rememberBeltController
import frqme.isa.nori.drawer.AppDrawer
import frqme.isa.nori.drawer.AppInfo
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
import frqme.isa.nori.homeicons.MAX_HOME_PAGES
import frqme.isa.nori.homeicons.MIN_HOME_PAGES
import frqme.isa.nori.homeicons.HomeIconItem
import frqme.isa.nori.homeicons.HomeIconLayer
import frqme.isa.nori.homeicons.clamped
import frqme.isa.nori.homeicons.fits
import frqme.isa.nori.homeicons.nextFreeIconPosition
import frqme.isa.nori.homeicons.normalizeHomePage
import frqme.isa.nori.homeicons.normalizeHomePageCount
import frqme.isa.nori.homeicons.rememberHomeIconStore
import frqme.isa.nori.homeicons.resolveHomePageSwipe
import frqme.isa.nori.settings.RiceArchive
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
import frqme.isa.nori.ui.settings.ThemeMarketplaceScreen
import frqme.isa.nori.ui.settings.WallpaperManagerScreen
import frqme.isa.nori.workshop.WorkshopApi
import frqme.isa.nori.workshop.WorkshopTheme
import frqme.isa.nori.ui.widgets.WidgetEditorSheet
import frqme.isa.nori.ui.widgets.WidgetProviderChoice
import frqme.isa.nori.ui.widgets.WidgetItem
import frqme.isa.nori.ui.widgets.WidgetLayer
import frqme.isa.nori.ui.widgets.WidgetType
import frqme.isa.nori.ui.widgets.WidgetShape
import frqme.isa.nori.ui.widgets.WIDGET_COLUMNS
import frqme.isa.nori.ui.widgets.WIDGET_ROWS
import frqme.isa.nori.ui.widgets.ClockTheme
import frqme.isa.nori.ui.widgets.VisualizerBackground
import frqme.isa.nori.ui.widgets.VisualizerShape
import frqme.isa.nori.ui.widgets.SearchMode
import frqme.isa.nori.ui.widgets.clamped
import frqme.isa.nori.ui.widgets.fits as widgetFits
import frqme.isa.nori.ui.widgets.deleteUnusedAppWidgetIds
import frqme.isa.nori.ui.widgets.nextFreePosition
import frqme.isa.nori.ui.widgets.rememberNoriAppWidgetHost
import frqme.isa.nori.ui.widgets.rememberWidgetSettingsStore
import frqme.isa.nori.ui.widgets.SystemWidgetPickerDialog
import frqme.isa.nori.wallpaper.PaletteExtractor
import frqme.isa.nori.wallpaper.rememberParallaxController
import frqme.isa.nori.wallpaper.CustomWallpapers
import frqme.isa.nori.wallpaper.DepthBounds
import frqme.isa.nori.wallpaper.DepthScanOverlay
import frqme.isa.nori.wallpaper.DepthSegmentResult
import frqme.isa.nori.wallpaper.DepthSegmenter
import frqme.isa.nori.wallpaper.DepthWallpapers
import frqme.isa.nori.wallpaper.IrisWallpaperLayer
import frqme.isa.nori.wallpaper.WallpaperPreset
import frqme.isa.nori.wallpaper.WallpaperSource
import frqme.isa.nori.wallpaper.fallbackWallpaperPreset
import frqme.isa.nori.wallpaper.starterWallpaperPresets
import frqme.isa.nori.wallpaper.WallpaperCanvas
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Bind/configure state kept alive while the system activities are open. */
private data class PendingExternalWidget(
    val appWidgetId: Int,
    val info: AppWidgetProviderInfo,
    val label: String,
)

private enum class DepthStage {
    IDLE,
    ZOOM_OUT,
    SCANNING,
    ZOOM_IN,
}

/** Keeps internal ML Kit / R8 exception text out of the visible toast. */
private fun depthErrorLabel(error: Throwable): String {
    val message = error.message?.trim().orEmpty()
    return when {
        message == "No clear subject found" -> message
        message == "Could not read that wallpaper" -> message
        message.contains("download", ignoreCase = true) ||
            message.contains("module", ignoreCase = true) -> "Depth model is still downloading, try again"
        else -> "Could not detect a subject"
    }
}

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

private data class PendingPageMove(
    val id: String,
    val fromPage: Int,
    val toPage: Int,
    val column: Int,
    val row: Int,
)

private data class ActiveIconDrag(
    val id: String,
    val offset: Offset,
    val target: Pair<Int, Int>,
)

private data class ActiveWidgetDrag(
    val id: String,
    val offset: Offset,
    val target: Pair<Int, Int>,
)

@Composable
fun NoriLauncherRoot(
    modifier: Modifier = Modifier,
    /** Bumped by MainActivity on every fresh HOME intent. */
    homeIntentTick: Int = 0,
    /** Bumped when the GitHub OAuth deep link returns to Nori. */
    authTick: Int = 0,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var customPresets by remember { mutableStateOf(CustomWallpapers.load(context)) }
    var generatedPresets by remember { mutableStateOf(DepthWallpapers.load(context)) }
    val presets = starterWallpaperPresets() + customPresets + generatedPresets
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
    // Pages are transient navigation state. Only the count is persisted, so a
    // fresh HOME intent and every cold start land on the original first page.
    var activePage by remember { mutableIntStateOf(0) }
    val pageOffset = remember { Animatable(0f) }
    // A page switch during a drag is pending until the pointer is released.
    // Keeping the stored page unchanged preserves the gesture's keyed node.
    var pendingIconPageMove by remember { mutableStateOf<PendingPageMove?>(null) }
    var pendingWidgetPageMove by remember { mutableStateOf<PendingPageMove?>(null) }
    var homeDragActive by remember { mutableStateOf(false) }
    // The gesture stays on the source page, so the target page needs the live
    // drag offset to render its ghost under the finger.
    var activeIconDrag by remember { mutableStateOf<ActiveIconDrag?>(null) }
    var activeWidgetDrag by remember { mutableStateOf<ActiveWidgetDrag?>(null) }
    // KDE-style cube overview. cubeOffset is fractional so a drag can rotate
    // between faces before snapping to the nearest real page.
    var cubeOpen by remember { mutableStateOf(false) }
    val cubeProgress = remember { Animatable(0f) }
    val cubeOffset = remember { Animatable(0f) }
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

    fun openHomeCube() {
        if (cubeOpen) return
        if (settings.homePageCount <= MIN_HOME_PAGES) {
            Toast.makeText(context, context.getString(R.string.toast_add_home_page_first), Toast.LENGTH_SHORT).show()
            return
        }
        controller.close()
        drawerController.close()
        cubeOpen = true
        scope.launch {
            cubeOffset.snapTo(activePage.toFloat())
            cubeProgress.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    fun closeHomeCube(targetPage: Int) {
        val count = normalizeHomePageCount(settings.homePageCount)
        activePage = normalizeHomePage(targetPage, count)
        scope.launch {
            cubeOffset.snapTo(activePage.toFloat())
            cubeProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            cubeOpen = false
            pageOffset.snapTo(activePage.toFloat())
        }
    }

    val exportRiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            try {
                val bytes = RiceArchive.export(
                    context,
                    settingsStore.saved,
                    dockStore.saved,
                    exportIncludeWallpapers,
                )
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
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
                    RiceArchive.applyImported(
                        context,
                        input.readBytes(),
                        settingsStore,
                        dockStore,
                        homeIconStore,
                        widgetStore,
                        appWidgetHost,
                        onWallpapersReloaded = { customPresets = CustomWallpapers.load(context) },
                    )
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
    val depthCutoutUri = (activePreset.source as? WallpaperSource.DepthImage)?.cutoutUri
        ?.takeIf { !irisAnimating }

    var depthStage by remember { mutableStateOf(DepthStage.IDLE) }
    var depthSourcePreset by remember { mutableStateOf<WallpaperPreset?>(null) }
    var depthResult by remember { mutableStateOf<DepthSegmentResult?>(null) }
    var depthBounds by remember { mutableStateOf<DepthBounds?>(null) }
    val depthZoom by animateFloatAsState(
        targetValue = if (depthStage == DepthStage.ZOOM_OUT || depthStage == DepthStage.SCANNING) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.86f),
        label = "depth-zoom",
    )
    val depthElementsHidden by animateFloatAsState(
        targetValue = if (depthStage == DepthStage.SCANNING) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "depth-elements-hidden",
    )
    val depthScanAlpha by animateFloatAsState(
        targetValue = if (depthStage == DepthStage.SCANNING) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "depth-scan-alpha",
    )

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
        val removed = if (id.startsWith("depth_")) {
            DepthWallpapers.delete(context, id)
        } else {
            CustomWallpapers.delete(context, id)
        }
        if (!removed) return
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
        generatedPresets = DepthWallpapers.load(context)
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
    var marketplaceOpen by remember { mutableStateOf(false) }
    /** Where Back lands after leaving the Theme Hub. */
    var marketplaceReturnsTo by remember { mutableStateOf("home") }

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

    fun openMarketplace(returnTo: String) {
        controller.close()
        settingsOpen = false
        wallpaperManagerOpen = false
        marketplaceReturnsTo = returnTo
        marketplaceOpen = true
    }

    fun closeMarketplace() {
        marketplaceOpen = false
        when (marketplaceReturnsTo) {
            "settings" -> settingsOpen = true
            "wallpapers" -> wallpaperManagerOpen = true
        }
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

    LaunchedEffect(settings.homePageCount) {
        val count = normalizeHomePageCount(settings.homePageCount)
        activePage = normalizeHomePage(activePage, count)
        scope.launch {
            cubeOffset.snapTo(normalizeHomePage(cubeOffset.value.roundToInt(), count).toFloat())
        }
    }
    LaunchedEffect(activePage) {
        // A cross-page drag must land on the target page immediately. Letting
        // the spring animate through 0.5 puts a half-page grid in the gap.
        if (pendingIconPageMove != null || pendingWidgetPageMove != null) {
            pageOffset.stop()
            pageOffset.snapTo(activePage.toFloat())
        } else {
            pageOffset.animateTo(
                activePage.toFloat(),
                spring(stiffness = Spring.StiffnessMediumLow),
            )
        }
        // Old page rectangles must never guard swipes on the new page.
        widgetBounds.value = emptyList()
        homeIconBounds.value = emptyList()
        openFolderId = null
        openFolderRect = null
    }

    val widgetsProgress by animateFloatAsState(
        targetValue = if (widgetsEditing) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "widget-edit-progress",
    )

    // One shared capture session feeds every visualizer widget; it only runs
    // while one is on the grid and the launcher is in the foreground.
    val widgetSource = if (widgetsEditing) widgetDraft else widgetStore.saved
    val pendingWidget = pendingWidgetPageMove?.takeIf { it.toPage == activePage }?.let { move ->
        widgetSource.firstOrNull { it.id == move.id }?.copy(
            page = activePage,
            column = move.column,
            row = move.row,
        )
    }
    val activeWidgetItems = widgetSource
        .filter { it.page == activePage && it.id != pendingWidget?.id } + listOfNotNull(pendingWidget)
    val visualizerState = rememberVisualizerState(
        enabled = activeWidgetItems.any { it.type == WidgetType.VISUALIZER },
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
        selectedWidgetId = widgetDraft.firstOrNull { it.page == activePage }?.id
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
        val position = nextFreePosition(
            type,
            widgetDraft.filter { it.page == activePage },
            activePage,
        ) ?: return
        val item = WidgetItem(
            type = type,
            column = position.first,
            row = position.second,
            width = type.defaultWidth,
            height = type.defaultHeight,
            shape = type.defaultShape,
            page = activePage,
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
        val position = nextFreePosition(
            WidgetType.EXTERNAL,
            widgetDraft.filter { it.page == activePage },
            activePage,
        )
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
            page = activePage,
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
        val pending = pendingWidgetPageMove?.takeIf { it.id == item.id }
        val next = if (pending != null) {
            item.copy(page = pending.toPage, column = pending.column, row = pending.row).clamped()
        } else {
            item.clamped()
        }
        widgetDraft = widgetDraft.map { if (it.id == next.id) next else it }
        if (pending != null) pendingWidgetPageMove = null

        // A widget growing or moving over home icons nudges those icons into
        // the next free cell instead of letting them sit underneath it. Only
        // the widget's own page is affected; other pages are left untouched.
        val blocked = widgetDraft.filter { it.page == next.page }.flatMap { w ->
            (0 until w.width).flatMap { dx ->
                (0 until w.height).map { dy -> (w.column + dx) to (w.row + dy) }
            }
        }.toSet()
        val pageIcons = homeIconStore.saved.filter { it.page == next.page }.toMutableList()
        var movedAny = false
        pageIcons.forEachIndexed { index, icon ->
            val covered = (0 until icon.width).any { dx ->
                (0 until icon.height).any { dy ->
                    (icon.column + dx) to (icon.row + dy) in blocked
                }
            }
            if (!covered) return@forEachIndexed
            val others = pageIcons.filter { it.id != icon.id }
            var placed = false
            for (row in 0..HOME_ICON_ROWS - icon.height) {
                for (col in 0..HOME_ICON_COLUMNS - icon.width) {
                    val candidate = icon.copy(column = col, row = row)
                    if (fits(candidate, others, blocked)) {
                        pageIcons[index] = candidate
                        movedAny = true
                        placed = true
                        break
                    }
                }
                if (placed) break
            }
        }
        if (movedAny) {
            val movedById = pageIcons.associateBy { it.id }
            homeIconStore.save(homeIconStore.saved.map { movedById[it.id] ?: it })
        }
    }

    // A held drag at the screen edge carries its item to the neighbouring page.
    // activePage changes without ending the gesture; the layers key their cells
    // by id so Compose keeps the same pointer input alive across the move.
    fun moveIconToPage(
        id: String,
        direction: Int,
        col: Int,
        row: Int,
        sourcePage: Int = activePage,
    ): Pair<Int, Int>? {
        val count = normalizeHomePageCount(settings.homePageCount)
        val targetPage = sourcePage + direction
        if (targetPage !in 0 until count) return null
        val icon = homeIconStore.saved.firstOrNull { it.id == id } ?: return null
        val blocked = (if (widgetsEditing) widgetDraft else widgetStore.saved)
            .filter { it.page == targetPage }
            .flatMap { w ->
                (0 until w.width).flatMap { dx ->
                    (0 until w.height).map { dy -> (w.column + dx) to (w.row + dy) }
                }
            }.toSet()
        val others = homeIconStore.saved.filter { it.page == targetPage && it.id != id }
        var moved = icon.copy(
            page = targetPage,
            column = col.coerceIn(0, HOME_ICON_COLUMNS - icon.width),
            row = row.coerceIn(0, HOME_ICON_ROWS - icon.height),
        )
        if (!fits(moved, others, blocked)) {
            val free = (0..HOME_ICON_ROWS - moved.height).firstNotNullOfOrNull { r ->
                (0..HOME_ICON_COLUMNS - moved.width)
                    .map { c -> moved.copy(column = c, row = r) }
                    .firstOrNull { candidate -> fits(candidate, others, blocked) }
            } ?: return null
            moved = free
        }
        // Do not rewrite the stored page yet. The dragged item's gesture is
        // keyed by id; changing its page mid-gesture removes the registered
        // pointer input and the drop snaps back to the old grid.
        pendingIconPageMove = PendingPageMove(
            id = id,
            fromPage = sourcePage,
            toPage = targetPage,
            column = moved.column,
            row = moved.row,
        )
        activePage = targetPage
        scope.launch {
            pageOffset.stop()
            pageOffset.snapTo(targetPage.toFloat())
            cubeOffset.snapTo(targetPage.toFloat())
        }
        return moved.column to moved.row
    }

    fun removeHomeIcon(id: String) {
        homeIconStore.save(homeIconStore.saved.filterNot { it.id == id })
    }

    fun resizeHomeIcon(id: String, w: Int, h: Int, page: Int) {
        val all = homeIconStore.saved
        val target = all.firstOrNull { it.id == id } ?: return
        val resized = target.copy(
            width = w.coerceIn(1, HOME_ICON_MAX_SPAN),
            height = h.coerceIn(1, HOME_ICON_MAX_SPAN),
        ).clamped()
        val blocked = (if (widgetsEditing) widgetDraft else widgetStore.saved)
            .filter { it.page == page }
            .flatMap { item ->
                (0 until item.width).flatMap { dx ->
                    (0 until item.height).map { dy -> (item.column + dx) to (item.row + dy) }
                }
            }.toSet()
        val pageIcons = all.filter { it.page == page }
        if (fits(resized, pageIcons.filter { it.id != id }, blocked)) {
            homeIconStore.save(all.map { if (it.id == id) resized else it })
        }
    }

    fun moveHomeIcon(id: String, newCol: Int, newRow: Int, page: Int = activePage) {
        val pending = pendingIconPageMove?.takeIf { it.id == id }
        val targetPage = pending?.toPage ?: page
        val all = homeIconStore.saved
        val stored = all.firstOrNull { it.id == id } ?: return
        val moved = stored.copy(page = targetPage, column = newCol, row = newRow).clamped()
        val pageIcons = all.filter { it.page == targetPage && it.id != id }
        val blocked = (if (widgetsEditing) widgetDraft else widgetStore.saved)
            .filter { it.page == targetPage }
            .flatMap { item ->
                (0 until item.width).flatMap { dx ->
                    (0 until item.height).map { dy -> (item.column + dx) to (item.row + dy) }
                }
            }.toSet()

        fun commit(list: List<HomeIconItem>) {
            homeIconStore.save(all.filterNot { it.id == id } + list)
            if (pending != null) pendingIconPageMove = null
        }

        if (moved.width == 1 && moved.height == 1) {
            val onto = pageIcons.firstOrNull { other ->
                moved.column >= other.column && moved.column < other.column + other.width &&
                    moved.row >= other.row && moved.row < other.row + other.height
            }
            if (onto != null && onto.width == 1 && onto.height == 1) {
                val newList = pageIcons.filterNot { it.id == onto.id }.toMutableList()
                val folderPkgs = if (onto.isFolder) {
                    onto.folderPackages.toMutableList()
                } else {
                    mutableListOf<String>().apply {
                        if (onto.packageName.isNotBlank()) add(onto.packageName)
                    }
                }
                if (moved.packageName.isNotBlank()) folderPkgs.add(moved.packageName)
                if (moved.isFolder) folderPkgs.addAll(moved.folderPackages)
                newList.add(
                    onto.copy(
                        packageName = "",
                        isFolder = true,
                        folderName = if (onto.isFolder) onto.folderName else "Folder",
                        folderPackages = folderPkgs.distinct(),
                    ),
                )
                commit(newList)
                return
            }
        }
        if (fits(moved, pageIcons, blocked)) {
            commit(pageIcons + moved)
        } else if (pending != null) {
            pendingIconPageMove = null
            activePage = pending.fromPage
            scope.launch {
                pageOffset.snapTo(pending.fromPage.toFloat())
                cubeOffset.snapTo(pending.fromPage.toFloat())
            }
        }
    }

    fun moveWidgetToPage(
        id: String,
        direction: Int,
        col: Int,
        row: Int,
        sourcePage: Int = activePage,
    ): Pair<Int, Int>? {
        val count = normalizeHomePageCount(settings.homePageCount)
        val targetPage = sourcePage + direction
        if (targetPage !in 0 until count) return null
        val source = if (widgetsEditing) widgetDraft else widgetStore.saved
        val widget = source.firstOrNull { it.id == id } ?: return null
        val others = source.filter { it.page == targetPage && it.id != id }
        var moved = widget.copy(
            page = targetPage,
            column = col.coerceIn(0, WIDGET_COLUMNS - widget.width),
            row = row.coerceIn(0, WIDGET_ROWS - widget.height),
        ).clamped()
        if (!widgetFits(moved, others)) {
            val free = (0..WIDGET_ROWS - moved.height).firstNotNullOfOrNull { r ->
                (0..WIDGET_COLUMNS - moved.width)
                    .map { c -> moved.copy(column = c, row = r) }
                    .firstOrNull { candidate -> widgetFits(candidate, others) }
            } ?: return null
            moved = free
        }
        pendingWidgetPageMove = PendingPageMove(
            id = id,
            fromPage = sourcePage,
            toPage = targetPage,
            column = moved.column,
            row = moved.row,
        )
        activePage = targetPage
        scope.launch {
            pageOffset.stop()
            pageOffset.snapTo(targetPage.toFloat())
            cubeOffset.snapTo(targetPage.toFloat())
        }
        return moved.column to moved.row
    }

    fun removeWidget(id: String) {
        widgetDraft = widgetDraft.filter { it.id != id }
        if (selectedWidgetId == id) {
            selectedWidgetId = widgetDraft.firstOrNull { it.page == activePage }?.id
        }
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
        cubeOpen = false
        activePage = 0
        scope.launch {
            cubeProgress.snapTo(0f)
            cubeOffset.snapTo(0f)
            pageOffset.snapTo(0f)
        }
        widgetBounds.value = emptyList()
        homeIconBounds.value = emptyList()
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
        marketplaceOpen = false
        marketplaceReturnsTo = "home"
        forceDrawerFocus = false
        drawerController.close()
        controller.close()
    }

    fun addHomePage() {
        val current = normalizeHomePageCount(settingsStore.saved.homePageCount)
        if (current >= MAX_HOME_PAGES) {
            Toast.makeText(context, context.getString(R.string.toast_max_home_pages, MAX_HOME_PAGES), Toast.LENGTH_SHORT).show()
            return
        }
        settingsStore.save(settingsStore.saved.copy(homePageCount = current + 1))
    }

    fun removeLastHomePage() {
        val current = normalizeHomePageCount(settingsStore.saved.homePageCount)
        if (current <= MIN_HOME_PAGES) return
        val last = current - 1
        val lastHasItems = homeIconStore.saved.any { it.page == last } ||
            widgetStore.saved.any { it.page == last }
        if (lastHasItems) {
            Toast.makeText(context, context.getString(R.string.toast_move_items_off_last_page), Toast.LENGTH_SHORT).show()
            return
        }
        settingsStore.save(settingsStore.saved.copy(homePageCount = last))
        activePage = normalizeHomePage(activePage, last)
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

    fun showToast(message: String) {
        scope.launch(Dispatchers.Main) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun showToast(@StringRes resId: Int, vararg args: Any) {
        scope.launch(Dispatchers.Main) {
            Toast.makeText(context, context.getString(resId, *args), Toast.LENGTH_SHORT).show()
        }
    }

    fun startDepthGeneration(preset: WallpaperPreset) {
        if (depthStage != DepthStage.IDLE) return
        if (!settings.depthWallpapersEnabled) {
            showToast(R.string.toast_enable_depth_wallpapers)
            return
        }
        if (preset.source !is WallpaperSource.ImageUri) {
            showToast(R.string.toast_depth_works_with_images)
            return
        }
        setActiveWallpaper(preset.id)
        controller.close()
        settingsOpen = false
        wallpaperManagerOpen = false
        settingsStore.saved.hiddenWallpaperIds.let { hidden ->
            if (preset.id in hidden) setWallpaperHidden(preset.id, false)
        }
        depthSourcePreset = preset
        depthResult = null
        depthBounds = null
        depthStage = DepthStage.ZOOM_OUT
    }

    LaunchedEffect(depthStage) {
        when (depthStage) {
            DepthStage.IDLE -> Unit
            DepthStage.ZOOM_OUT -> {
                delay(420)
                if (depthStage == DepthStage.ZOOM_OUT) depthStage = DepthStage.SCANNING
            }
            DepthStage.SCANNING -> {
                val preset = depthSourcePreset
                val uri = (preset?.source as? WallpaperSource.ImageUri)?.uri
                if (uri == null) {
                    showToast(R.string.toast_choose_image_wallpaper)
                    depthStage = DepthStage.ZOOM_IN
                    return@LaunchedEffect
                }
                val started = System.currentTimeMillis()
                val outcome = withContext(Dispatchers.IO) {
                    runCatching { DepthSegmenter.segment(context, uri) }
                }
                outcome.onSuccess { result ->
                    depthResult = result
                    depthBounds = result.bounds
                }.onFailure { error ->
                    error.printStackTrace()
                    showToast(depthErrorLabel(error))
                }
                val remaining = 620L - (System.currentTimeMillis() - started)
                if (remaining > 0) delay(remaining)
                depthStage = DepthStage.ZOOM_IN
            }
            DepthStage.ZOOM_IN -> {
                delay(460)
                val result = depthResult
                val source = depthSourcePreset
                if (result != null && source != null) {
                    val saved = withContext(Dispatchers.IO) {
                        DepthWallpapers.save(context, source, result.cutout, result.bounds)
                    }
                    if (saved != null) {
                        generatedPresets = DepthWallpapers.load(context)
                        setActiveWallpaper(saved.id)
                        showToast(R.string.toast_depth_saved)
                    } else {
                        showToast(R.string.toast_depth_save_failed)
                    }
                }
                depthSourcePreset = null
                depthResult = null
                depthBounds = null
                depthStage = DepthStage.IDLE
            }
        }
    }

    /** Marketplace Use: fetch bytes and run them through the normal importer. */
    /** Returns null on success, or the error text for the toast. */
    suspend fun applyMarketplaceTheme(theme: WorkshopTheme): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = WorkshopApi.downloadTheme(
                WorkshopApi.ThemeRef(theme.id, theme.fileUrl),
            )
            RiceArchive.applyImported(
                context, bytes, settingsStore, dockStore, homeIconStore, widgetStore,
                appWidgetHost,
                onWallpapersReloaded = { customPresets = CustomWallpapers.load(context) },
            )
            withContext(Dispatchers.Main) {
                returnToHome()
                showToast(R.string.toast_applied_theme, theme.name)
            }
            null
        } catch (e: Exception) {
            e.printStackTrace()
            e.message?.takeIf { it.isNotBlank() } ?: "unknown error"
        }
    }

    /** Marketplace Download: write the archive into the public Downloads folder. */
    suspend fun downloadMarketplaceTheme(theme: WorkshopTheme): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = WorkshopApi.downloadTheme(
                WorkshopApi.ThemeRef(theme.id, theme.fileUrl),
            )
            val slug = theme.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .trim('_')
                .ifBlank { "nori-theme" }
            val fileName = if (slug.endsWith(".nori", true)) slug else "$slug.nori"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                values,
            ) ?: return@withContext "could not create Downloads entry"
            val output = context.contentResolver.openOutputStream(uri)
            if (output == null) {
                context.contentResolver.delete(uri, null, null)
                return@withContext "could not open Downloads entry"
            }
            output.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            withContext(Dispatchers.Main) { showToast(R.string.toast_saved_to_downloads, fileName) }
            null
        } catch (e: Exception) {
            e.printStackTrace()
            e.message?.takeIf { it.isNotBlank() } ?: "unknown error"
        }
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
    // Cube overview backdrop: sampled wallpaper tones, or neutral gray before
    // the palette is ready. It fills the space outside the zoomed-out page.
    val cubeBackdrop = remember(palette) {
        val sampled = palette.take(2).map { Color(it) }
        Brush.linearGradient(
            if (sampled.size >= 2) {
                listOf(sampled[0], sampled[1], Color(0xFF0B0F16))
            } else {
                listOf(Color(0xFF2B2F38), Color(0xFF111620), Color(0xFF2B2F38))
            },
        )
    }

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
        enabled = cubeOpen || systemWidgetPickerOpen || hiddenAppsOpen || dockEditing ||
            widgetsEditing || settingsOpen || wallpaperManagerOpen || marketplaceOpen,
    ) {
        when {
            cubeOpen -> closeHomeCube(cubeOffset.value.roundToInt())
            marketplaceOpen -> closeMarketplace()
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
            !systemWidgetPickerOpen && !dockEditing && !widgetsEditing && !marketplaceOpen,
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
            !systemWidgetPickerOpen && !dockEditing && !widgetsEditing && !marketplaceOpen,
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

    val screenWidthPx = context.resources.displayMetrics.widthPixels.toFloat()
    val screenHeightPx = context.resources.displayMetrics.heightPixels.toFloat()

    // The cube gesture lives on the root surface, not on a page-sized overlay.
    // It only consumes input while the overview is open, so one drag can start
    // anywhere — including the gradient around the zoomed-out home screen.
    val cubeDragPx = screenWidthPx * 0.62f

    LaunchedEffect(settings.dockVisible) {
        if (!settings.dockVisible) dockBounds.value = null
    }

    // Folders blur the screen behind their popup so the card reads cleanly.
    val folderBlur by animateDpAsState(
        targetValue = if (openFolderId != null) 20.dp else 0.dp,
    )

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(cubeOpen, settings.homePageCount) {
                if (!cubeOpen) return@pointerInput
                val count = normalizeHomePageCount(settings.homePageCount)
                val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
                awaitPointerEventScope {
                    while (cubeOpen) {
                        var downChange: PointerInputChange? = null
                        while (downChange == null) {
                            downChange = awaitPointerEvent()
                                .changes
                                .firstOrNull { it.pressed }
                        }
                        val down = downChange!!
                        down.consume()
                        var snapJob: kotlinx.coroutines.Job? = null
                        var lastX = down.position.x
                        var totalDx = 0f
                        var dragging = false
                        var held = down

                        while (held.pressed && cubeOpen) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: break
                            val dx = change.position.x - lastX
                            totalDx += dx
                            if (abs(totalDx) > touchSlop) dragging = true
                            if (dragging) {
                                snapJob?.cancel()
                                snapJob = scope.launch {
                                    cubeOffset.snapTo(
                                        (cubeOffset.value - dx / cubeDragPx).coerceIn(
                                            0f,
                                            (count - 1).toFloat(),
                                        ),
                                    )
                                }
                                lastX = change.position.x
                            }
                            change.consume()
                            held = change
                        }
                        snapJob?.cancel()
                        if (!cubeOpen) break
                        if (dragging) {
                            val target = cubeOffset.value.roundToInt().coerceIn(0, count - 1)
                            activePage = target
                            scope.launch {
                                cubeOffset.animateTo(
                                    target.toFloat(),
                                    spring(stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        } else {
                            closeHomeCube(cubeOffset.value.roundToInt())
                        }
                    }
                }
            },
    ) {
        // Haze must sample a stable, full-screen source. The parallax drift
        // lives on an inner overscanned layer, so tilting the phone can never
        // move the sampled bounds away from a glass surface and turn it clear.
        Box(Modifier.fillMaxSize().hazeSource(state = hazeState)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Slight overscan hides black edges while the wallpaper
                        // drifts. Offsets are read here in the layer phase, so a
                        // sensor tick cannot recompose the launcher tree.
                        val depthSceneScale = 1f - 0.26f * depthZoom
                        scaleX = parallaxScale * depthSceneScale
                        scaleY = parallaxScale * depthSceneScale
                        translationX = parallax.offsetX.floatValue * parallaxShiftPx
                        translationY = parallax.offsetY.floatValue * parallaxShiftPx
                    }
                    .then(
                        if (folderBlur > 0.dp) {
                            Modifier.blur(folderBlur, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                val irisTargetPreset = if (irisAnimating) presets.firstOrNull { it.id == irisTargetId } else null
                IrisWallpaperLayer(
                    current = irisTargetPreset ?: activePreset,
                    previous = if (irisAnimating) (irisPrevious ?: activePreset) else null,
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
            }
        }

        if (depthStage != DepthStage.IDLE) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val depthSceneScale = 1f - 0.26f * depthZoom
                        alpha = depthScanAlpha
                        scaleX = depthSceneScale
                        scaleY = depthSceneScale
                    },
            ) {
                DepthScanOverlay(
                    sourceUri = (depthSourcePreset?.source as? WallpaperSource.ImageUri)?.uri,
                    bounds = depthBounds,
                    accent = accent,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Depth scrim keeps the editor islands legible over any wallpaper.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = editProgress * 0.24f }
                .background(Color(0xFF05080F)),
        )

        // Cube backdrop sits behind the home layer, not over it. As the home
        // zooms out, this fills the uncovered area with wallpaper tones.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = cubeProgress.value }
                .background(cubeBackdrop),
        )

        // One full-screen surface: long-press opens the belt, vertical drag
        // opens the drawer from anywhere on the home screen.
        if (controller.phase == BeltPhase.CLOSED && depthStage == DepthStage.IDLE &&
            !dockEditing && !widgetsEditing && !settingsOpen && !wallpaperManagerOpen &&
            !marketplaceOpen && !cubeOpen
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
                        // Shorter travel than 0.6 screens: a normal half-screen
                        // pull now clearly commits while still tracking 1:1.
                        val dragSpanPx = screenHeightPx * 0.42f
                        // Android owns the bottom system-gesture strip. Nori
                        // must not react there or the recent-apps swipe also
                        // opens the drawer.
                        val gestureBottomInsetPx = ViewCompat.getRootWindowInsets(view)
                            ?.getInsets(WindowInsetsCompat.Type.systemGestures())?.bottom ?: 0
                        val gestureFloorY = screenHeightPx - gestureBottomInsetPx
                        var lastTapUp = 0L
                        var lastTapPos = Offset.Zero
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
                                    // A double tap can flip cubeOpen while this
                                    // same down event is in flight. Never let the
                                    // old home gesture also fire.
                                    if (cubeOpen) continue

                                    // Dock icons own their taps. Skipping the
                                    // whole gesture here keeps a launch tap
                                    // from also opening the drawer.
                                    val x = down.position.x.toInt()
                                    val y = down.position.y.toInt()
                                    // System gesture navigation owns the bar at
                                    // the bottom. Swiping it up is Android's
                                    // recent-apps gesture, not Nori's drawer.
                                    if (y >= gestureFloorY) continue
                                    // Widgets own their taps and edit gestures;
                                    // home long-press/drawer must not fire on top.
                                    if (dockBounds.value?.contains(x, y) == true ||
                                        widgetBounds.value.any { it.contains(x, y) } ||
                                        homeIconBounds.value.any { it.contains(x, y) }
                                    ) {
                                        continue
                                    }

                                    // A second quick tap on empty home space
                                    // opens the cube. Widget bodies get the
                                    // same action through WidgetLayer.
                                    val cubeTapSlop = touchSlop * 2f
                                    val isCubeDoubleTap =
                                        down.uptimeMillis - lastTapUp in 1L..340L &&
                                            (down.position - lastTapPos).getDistance() < cubeTapSlop &&
                                            settings.homePageCount > MIN_HOME_PAGES &&
                                            drawerController.phase == DrawerPhase.CLOSED
                                    if (isCubeDoubleTap) {
                                        lastTapUp = 0L
                                        down.consume()
                                        openHomeCube()
                                        var held = down
                                        while (held.pressed) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                                ?: break
                                            change.consume()
                                            held = change
                                        }
                                        continue
                                    }

                                    var moved = false
                                    var longPressFired = false
                                    var dragging = false
                                    var pageDragging = false
                                    var pageStart = activePage
                                    var pageSnapJob: kotlinx.coroutines.Job? = null
                                    var lastDx = 0f
                                    var totalDrag = 0f
                                    var currentProgress = 0f
                                    var peakProgress = 0f
                                    var lastY = down.position.y
                                    var lastTime = down.uptimeMillis
                                    var lastChange = down
                                    var velocity = 0f
                                    val pageCommitPx = screenWidthPx * 0.16f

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
                                        if (cubeOpen) break
                                        lastChange = change
                                        val y = change.position.y
                                        val dy = y - lastY
                                        val totalDy = y - down.position.y
                                        val dx = change.position.x - down.position.x
                                        val absDx = abs(dx)
                                        lastDx = dx

                                        // Horizontal drags on empty home space own the
                                        // gesture. They must cancel the belt long-press
                                        // before it fires and must never scrub the drawer.
                                        if (!pageDragging && !moved && absDx > touchSlop &&
                                            absDx > abs(totalDy)
                                        ) {
                                            moved = true
                                            longPressJob.cancel()
                                            pageDragging = settings.homePageCount > MIN_HOME_PAGES &&
                                                !cubeOpen && controller.phase == BeltPhase.CLOSED &&
                                                drawerController.phase == DrawerPhase.CLOSED &&
                                                depthStage == DepthStage.IDLE
                                            if (pageDragging) pageStart = activePage
                                        }

                                        if (pageDragging) {
                                            pageSnapJob?.cancel()
                                            pageSnapJob = launch {
                                                pageOffset.snapTo(
                                                    (pageStart - dx / screenWidthPx).coerceIn(
                                                        0f,
                                                        (settings.homePageCount - 1).toFloat(),
                                                    ),
                                                )
                                            }
                                            change.consume()
                                            lastY = y
                                            if (!change.pressed) break
                                            continue
                                        }

                                        if (!moved && abs(totalDy) > touchSlop && abs(totalDy) > absDx) {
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
                                    if (cubeOpen) continue
                                    val tapDuration = lastChange.uptimeMillis - down.uptimeMillis
                                    if (!moved && !longPressFired && !dragging &&
                                        tapDuration <= 240L &&
                                        down.position.y < screenHeightPx * 0.78f
                                    ) {
                                        lastTapUp = lastChange.uptimeMillis
                                        lastTapPos = lastChange.position
                                    }
                                    if (pageDragging) {
                                        val target = resolveHomePageSwipe(
                                            totalDx = lastDx,
                                            thresholdPx = pageCommitPx,
                                            startPage = pageStart,
                                            pageCount = settings.homePageCount,
                                        )
                                        widgetBounds.value = emptyList()
                                        homeIconBounds.value = emptyList()
                                        pageSnapJob?.cancel()
                                        if (target != null) {
                                            activePage = target
                                        } else {
                                            launch {
                                                pageOffset.animateTo(
                                                    pageStart.toFloat(),
                                                    spring(stiffness = Spring.StiffnessMediumLow),
                                                )
                                            }
                                        }
                                        continue
                                    }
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
                    val cubeScale = 1f - 0.34f * cubeProgress.value
                    val scale = (1f - 0.25f * t) * (1f - 0.08f * e) * (1f - 0.26f * depthZoom) * cubeScale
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
                    alpha = (1f - 0.38f * t) * (1f - e) * (1f - depthElementsHidden)
                },
        ) {
            // Only home contents slide. The wallpaper, haze source and dock
            // stay fixed, matching a standard launcher page switch.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = -pageOffset.value * screenWidthPx
                        // The live page recedes as the cube takes its place in
                        // the same zoomed-out layer.
                        alpha = (1f - cubeProgress.value).coerceIn(0f, 1f)
                    },
            ) {
                val pageCount = normalizeHomePageCount(settings.homePageCount)
                for (page in 0 until pageCount) {
                    key(page) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    // The parent strip already translates by
                                    // -pageOffset. Applying it here as well
                                    // made page N land two screens away and
                                    // put the next page's grid in the gap.
                                    translationX = page * screenWidthPx
                                    alpha = (1f - cubeProgress.value).coerceIn(0f, 1f)
                                },
                        ) {
                            val isActive = page == activePage
                            val pageWidgetSource = if (widgetsEditing) widgetDraft else widgetStore.saved
                            val pendingWidgetGhost = pendingWidgetPageMove?.takeIf { move ->
                                move.toPage == page &&
                                    pageWidgetSource.firstOrNull { it.id == move.id }?.page != page
                            }
                            val pendingWidgetHere = pendingWidgetGhost?.let { move ->
                                pageWidgetSource.firstOrNull { it.id == move.id }?.copy(
                                    page = page,
                                    column = move.column,
                                    row = move.row,
                                )
                            }
                            val pageWidgets = pageWidgetSource
                                .filter {
                                    it.page == page &&
                                        (isActive || it.type != WidgetType.EXTERNAL)
                                }
                                .let { list ->
                                    if (pendingWidgetHere != null &&
                                        (isActive || pendingWidgetHere.type != WidgetType.EXTERNAL)
                                    ) {
                                        list + pendingWidgetHere
                                    } else {
                                        list
                                    }
                                }

                            WidgetLayer(
                                items = pageWidgets,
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
                                // Keep the source page editable until the
                                // cross-page drag is released, otherwise its
                                // pointer input is removed mid-gesture.
                                editing = widgetsEditing &&
                                    (isActive || pendingWidgetPageMove != null),
                                selectedId = if (isActive) selectedWidgetId else null,
                                onSelect = { if (isActive) selectedWidgetId = it },
                                onRemove = { if (isActive) removeWidget(it) },
                                onChange = { updateWidget(it) },
                                onBounds = { if (isActive) widgetBounds.value = it },
                                onDragActive = { active ->
                                    // A cross-page drag finishes on the source
                                    // page, which is no longer active. Always
                                    // clear shared drag state on release.
                                    if (active) {
                                        if (isActive) widgetSheetCollapsed = true
                                    } else {
                                        widgetSheetCollapsed = false
                                        activeWidgetDrag = null
                                    }
                                },
                                onOpenSearch = {
                                    if (isActive) {
                                        forceDrawerFocus = true
                                        drawerController.open()
                                    }
                                },
                                onSwipeUp = {
                                    if (isActive && controller.phase == BeltPhase.CLOSED &&
                                        depthStage == DepthStage.IDLE &&
                                        !dockEditing && !widgetsEditing && !settingsOpen &&
                                        !wallpaperManagerOpen && !marketplaceOpen &&
                                        (drawerController.phase == DrawerPhase.CLOSED ||
                                            drawerController.phase == DrawerPhase.CLOSING)
                                    ) {
                                        drawerController.open()
                                    }
                                },
                                onDoubleTap = { if (isActive) openHomeCube() },
                                pageCount = settings.homePageCount,
                                currentPage = page,
                                onDrag = { id, dx, dy, col, row ->
                                    activeWidgetDrag = ActiveWidgetDrag(id, Offset(dx, dy), col to row)
                                },
                                externalDragId = pendingWidgetGhost?.id,
                                externalDragOffset = if (pendingWidgetGhost != null) {
                                    activeWidgetDrag?.offset ?: Offset.Zero
                                } else {
                                    Offset.Zero
                                },
                                externalDragTarget = if (pendingWidgetGhost != null) {
                                    activeWidgetDrag?.target
                                } else {
                                    null
                                },
                                onPageEdge = { id, direction, col, row, sourcePage ->
                                    moveWidgetToPage(id, direction, col, row, sourcePage)
                                },
                                depthCutout = if (isActive) depthCutoutUri else null,
                                depthCutoutAlpha = { if (isActive) 1f - depthElementsHidden else 0f },
                                modifier = Modifier.fillMaxSize(),
                            )

                            val blockedIconCells = pageWidgets.flatMap { widget ->
                                (0 until widget.width).flatMap { dx ->
                                    (0 until widget.height).map { dy ->
                                        (widget.column + dx) to (widget.row + dy)
                                    }
                                }
                            }.toSet()
                            val pendingIconGhost = pendingIconPageMove?.takeIf { move ->
                                move.toPage == page &&
                                    homeIconStore.saved.firstOrNull { it.id == move.id }?.page != page
                            }
                            val pendingIconHere = pendingIconGhost?.let { move ->
                                homeIconStore.saved.firstOrNull { it.id == move.id }?.copy(
                                    page = page,
                                    column = move.column,
                                    row = move.row,
                                )
                            }
                            // Keep the original on its stored page so the keyed
                            // pointer input survives the page switch; the copy
                            // on the target page is the visible drag ghost.
                            val pageIcons = homeIconStore.saved
                                .filter { it.page == page } + listOfNotNull(pendingIconHere)

                            HomeIconLayer(
                                items = pageIcons,
                                apps = apps,
                                iconPack = settings.iconPack,
                                iconRadius = settings.iconCornerRadius,
                                packPackage = settings.iconPackPackage,
                                iconSizeDp = settings.homeIconSize,
                                enabled = settings.homeIconsEnabled,
                                hazeState = hazeState,
                                onBounds = { if (isActive) homeIconBounds.value = it },
                                onDragActive = { active ->
                                    // A cross-page drag ends on the source page,
                                    // which is no longer active. Clear the flag
                                    // globally on release so the drop grid does
                                    // not stay drawn on the target page.
                                    if (active) {
                                        if (isActive) homeDragActive = true
                                    } else {
                                        homeDragActive = false
                                    }
                                },
                                onRemove = { removeHomeIcon(it) },
                                onResize = { id, w, h -> resizeHomeIcon(id, w, h, page) },
                                onDrag = { id, dx, dy, col, row ->
                                    activeIconDrag = ActiveIconDrag(id, Offset(dx, dy), col to row)
                                },
                                onMoveEnd = { id, newCol, newRow ->
                                    activeIconDrag = null
                                    moveHomeIcon(id, newCol, newRow, page)
                                },
                                onOpenFolder = { id, rect ->
                                    if (isActive) {
                                        openFolderId = id
                                        openFolderRect = rect
                                    }
                                },
                                blockedCells = blockedIconCells,
                                showGrid = homeDragActive && isActive && pageCount > 1,
                                externalDragId = pendingIconGhost?.id,
                                externalDragOffset = if (pendingIconGhost != null) {
                                    activeIconDrag?.offset ?: Offset.Zero
                                } else {
                                    Offset.Zero
                                },
                                externalDragTarget = if (pendingIconGhost != null) {
                                    activeIconDrag?.target
                                } else {
                                    null
                                },
                                pageCount = settings.homePageCount,
                                currentPage = page,
                                onPageEdge = { id, direction, col, row, sourcePage ->
                                    moveIconToPage(id, direction, col, row, sourcePage)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .padding(horizontal = 12.dp),
                            )
                        }
                    }
                }

                // Silhouette frost over icons/widgets while the belt is open.
                // Alpha is read in the layer so no composable enters/leaves per frame.
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = controller.progress.value * 0.05f }
                        .background(Color.White),
                )
            }

            // The cube replaces the live page inside this same zoomed-out home
            // layer. It is not a second screen drawn above the launcher.
            if (cubeOpen || cubeProgress.value > 0f) {
                val count = normalizeHomePageCount(settings.homePageCount)
                val faceFraction = 0.62f
                val faceWidthPx = screenWidthPx * faceFraction
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = cubeProgress.value },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.fillMaxSize(faceFraction)) {
                        val center = cubeOffset.value.roundToInt().coerceIn(0, count - 1)
                        val visiblePages = (center - 1..center + 1).filter { it in 0 until count }
                        visiblePages.forEach { page ->
                            key(page) {
                                CubeHomeFace(
                                    page = page,
                                    offset = cubeOffset.value,
                                    faceWidthPx = faceWidthPx,
                                    density = density.density,
                                ) {
                                    CubePageContent(
                                        page = page,
                                        icons = homeIconStore.saved.filter { it.page == page },
                                        widgets = widgetStore.saved.filter {
                                            it.page == page && it.type != WidgetType.EXTERNAL
                                        },
                                        apps = apps,
                                        preset = activePreset,
                                        hazeState = hazeState,
                                        host = appWidgetHost,
                                        palette = palette,
                                        accent = accent,
                                        visualizer = visualizerState,
                                        iconPack = settings.iconPack,
                                        iconRadius = settings.iconCornerRadius,
                                        packPackage = settings.iconPackPackage,
                                        homeIconsEnabled = settings.homeIconsEnabled,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.cube_hint_text),
                        color = Color.White.copy(alpha = 0.58f),
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp),
                    )
                }
            }

            if (settings.dockVisible) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            alpha = (1f - widgetsProgress) * (1f - cubeProgress.value)
                        },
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

            if (settings.homePageCount > MIN_HOME_PAGES && !cubeOpen &&
                controller.phase == BeltPhase.CLOSED && depthStage == DepthStage.IDLE &&
                !dockEditing && !widgetsEditing && !settingsOpen && !wallpaperManagerOpen &&
                !marketplaceOpen && !hiddenAppsOpen && !systemWidgetPickerOpen &&
                openFolderId == null && onboardingStep == null && !awaitingDefaultRole
            ) {
                HomePageIndicator(
                    pageCount = settings.homePageCount,
                    activePage = activePage,
                    accent = accent,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (settings.dockVisible) 118.dp else 16.dp),
                )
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
                    if (visiblePresets.isEmpty()) return
                    val safe = index.coerceIn(0, visiblePresets.lastIndex)
                    val id = visiblePresets[safe].id
                    presets.indexOfFirst { it.id == id }
                        .takeIf { it >= 0 }
                        ?.let { setActiveWallpaper(it) }
                }

                fun commitSelection(index: Int, origin: Offset) {
                    if (visiblePresets.isEmpty()) return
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
                    // Save on the apply itself. Waiting for the iris callback
                    // could lose the selection if the animation was replaced.
                    setActiveWallpaper(id)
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

                    WallpaperSwitcherStyle.ARC_TICKER -> ArcTickerSwitcher(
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

                if (settings.depthWallpapersEnabled &&
                    activePreset.source is WallpaperSource.ImageUri
                ) {
                    DepthActionChip(
                        accent = accent,
                        onClick = { startDepthGeneration(activePreset) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 64.dp)
                            .graphicsLayer { alpha = controller.progress.value },
                    )
                }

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
                    if (current.any {
                            it.page == activePage && it.packageName == pkg && !it.isFolder
                        }
                    ) return@AppDrawer
                    val blocked = widgetStore.saved.filter { it.page == activePage }.flatMap { w ->
                        (0 until w.width).flatMap { dx -> (0 until w.height).map { dy -> (w.column + dx) to (w.row + dy) } }
                    }.toSet()
                    val pos = nextFreeIconPosition(
                        current.filter { it.page == activePage },
                        blocked,
                        activePage,
                    ) ?: return@AppDrawer
                    homeIconStore.save(
                        current + HomeIconItem(
                            packageName = pkg,
                            column = pos.first,
                            row = pos.second,
                            page = activePage,
                        ),
                    )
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
                    items = activeWidgetItems,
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
                                text = stringResource(R.string.belt_edit_widgets),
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
                    Text(stringResource(R.string.shortcut_editor_title), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.shortcut_editor_hint), color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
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
                                if (selected) Text(stringResource(R.string.shortcut_checkmark), color = Color(0xFF34D399))
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.dock_edit_cancel),
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier
                                .clickable { cancelShortcutEditor() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                        Text(
                            text = stringResource(R.string.dock_edit_save),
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
                onAddHomePage = { addHomePage() },
                onRemoveLastPage = { removeLastHomePage() },
                canRemoveLastPage = settings.homePageCount > MIN_HOME_PAGES &&
                    homeIconStore.saved.none { it.page == settings.homePageCount - 1 } &&
                    widgetStore.saved.none { it.page == settings.homePageCount - 1 },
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
                onDepthWallpapersToggle = {
                    settingsStore.save(
                        settingsStore.saved.copy(
                            depthWallpapersEnabled = !settings.depthWallpapersEnabled,
                        ),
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
                onOpenMarketplace = { openMarketplace("settings") },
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
                accent = accent,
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
                onOpenMarketplace = { openMarketplace("wallpapers") },
                depthAvailable = settings.depthWallpapersEnabled &&
                    activePreset.source is WallpaperSource.ImageUri,
                onMakeDepth = { startDepthGeneration(activePreset) },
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

        if (marketplaceOpen) {
            ThemeMarketplaceScreen(
                hazeState = hazeState,
                accent = accent,
                authTick = authTick,
                onBack = { closeMarketplace() },
                onUse = { theme -> applyMarketplaceTheme(theme) },
                onDownload = { theme -> downloadMarketplaceTheme(theme) },
                onExportCurrent = {
                    RiceArchive.export(
                        context,
                        settingsStore.saved,
                        dockStore.saved,
                        includeWallpapers = true,
                    )
                },
                onNotify = { message -> showToast(message) },
                modifier = Modifier.fillMaxSize(),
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

@Composable
private fun HomePageIndicator(
    pageCount: Int,
    activePage: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(pageCount) { index ->
            key(index) {
                val dotWidth by animateDpAsState(
                    targetValue = if (index == activePage) 16.dp else 6.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "home-page-dot-width",
                )
                val dotAlpha by animateFloatAsState(
                    targetValue = if (index == activePage) 0.82f else 0.32f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "home-page-dot-alpha",
                )
                Box(
                    Modifier
                        .padding(horizontal = 2.dp)
                        .size(width = dotWidth, height = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = dotAlpha)),
                )
            }
        }
    }
}

/** One cube face. Adjacent pages rotate away and narrow like a desktop cube. */
@Composable
private fun CubeHomeFace(
    page: Int,
    offset: Float,
    faceWidthPx: Float,
    density: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val delta = page - offset
    val angle = (delta * 58f).coerceIn(-88f, 88f)
    val radians = Math.toRadians(angle.toDouble())
    val facing = cos(radians).toFloat().coerceAtLeast(0f)
    Box(
        modifier.graphicsLayer {
            cameraDistance = 14f * density
            transformOrigin = TransformOrigin.Center
            rotationY = -angle
            translationX = sin(radians).toFloat() * faceWidthPx * 0.78f
            scaleX = 0.46f + 0.54f * facing
            scaleY = 0.88f + 0.12f * facing
            alpha = if (facing > 0f) 0.4f + 0.6f * facing else 0f
        },
    ) {
        content()
    }
}

/** Read-only home surface used on a cube face during the overview. */
@Composable
private fun CubePageContent(
    page: Int,
    icons: List<HomeIconItem>,
    widgets: List<WidgetItem>,
    apps: List<AppInfo>,
    preset: WallpaperPreset,
    hazeState: HazeState,
    host: AppWidgetHost,
    palette: List<Int>,
    accent: Color,
    visualizer: VisualizerState,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    homeIconsEnabled: Boolean,
) {
    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .border(
                0.75.dp,
                Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(24.dp),
            ),
    ) {
        // Each face is a real home surface: same wallpaper, then a light scrim
        // so icons and frosted widgets stay readable.
        WallpaperCanvas(preset = preset, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.20f)))

        WidgetLayer(
            items = widgets,
            apps = apps,
            dockPackages = emptyList(),
            hazeState = hazeState,
            host = host,
            palette = palette,
            accent = accent,
            visualizer = visualizer,
            iconPack = iconPack,
            iconRadius = iconRadius,
            packPackage = packPackage,
            editing = false,
            selectedId = null,
            onSelect = {},
            onRemove = {},
            onChange = {},
            onBounds = {},
            onDragActive = {},
            onOpenSearch = {},
            onSwipeUp = {},
            modifier = Modifier.fillMaxSize(),
        )

        HomeIconLayer(
            items = icons,
            apps = apps,
            iconPack = iconPack,
            iconRadius = iconRadius,
            packPackage = packPackage,
            iconSizeDp = 36f,
            enabled = homeIconsEnabled,
            hazeState = hazeState,
            onBounds = {},
            onRemove = {},
            onResize = { _, _, _ -> },
            onMoveEnd = { _, _, _ -> },
            onOpenFolder = { _, _ -> },
            blockedCells = emptySet(),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
        )

        Text(
            text = stringResource(R.string.cube_page_label, page + 1),
            color = Color.White.copy(alpha = 0.38f),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp),
        )
    }
}
