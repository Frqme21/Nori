package frqme.isa.nori.ui

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import frqme.isa.nori.belt.BeltPhase
import frqme.isa.nori.belt.BeltRail
import frqme.isa.nori.belt.SelectionRipple
import frqme.isa.nori.belt.TiltDirection
import frqme.isa.nori.belt.TiltedBelt
import frqme.isa.nori.belt.rememberBeltController
import frqme.isa.nori.drawer.AppDrawer
import frqme.isa.nori.drawer.DrawerPhase
import frqme.isa.nori.drawer.rememberDrawerController
import frqme.isa.nori.drawer.rememberInstalledApps
import frqme.isa.nori.iconpack.rememberInstalledIconPacks
import frqme.isa.nori.settings.rememberLauncherSettingsStore
import frqme.isa.nori.ui.home.DockEditOverlay
import frqme.isa.nori.ui.home.HomeDock
import frqme.isa.nori.ui.home.RiceClock
import frqme.isa.nori.ui.home.rememberDockSettingsStore
import frqme.isa.nori.ui.settings.SettingsScreen
import frqme.isa.nori.ui.settings.WallpaperManagerScreen
import frqme.isa.nori.wallpaper.PaletteExtractor
import frqme.isa.nori.wallpaper.WallpaperCanvas
import frqme.isa.nori.wallpaper.seedPresets
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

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
    val settingsStore = rememberLauncherSettingsStore()
    val settings = settingsStore.saved
    val visiblePresets = remember(presets, settings.hiddenWallpaperIds) {
        val visible = presets.filter { it.id !in settings.hiddenWallpaperIds }
        visible.ifEmpty { presets }
    }
    val controller = rememberBeltController()
    val drawerController = rememberDrawerController()
    val dockStore = rememberDockSettingsStore()
    val hazeState = rememberHazeState()

    val activePreset = presets.firstOrNull { it.id == settings.activeWallpaperId }
        ?: presets.first()
    val activeIndex = presets.indexOfFirst { it.id == activePreset.id }
    val activeVisibleIndex = visiblePresets
        .indexOfFirst { it.id == activePreset.id }
        .coerceAtLeast(0)

    fun setActiveWallpaper(index: Int) {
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

    BackHandler(enabled = dockEditing || settingsOpen || wallpaperManagerOpen) {
        when {
            dockEditing -> cancelDockEdit()
            wallpaperManagerOpen -> {
                wallpaperManagerOpen = false
                if (wallpaperReturnsToSettings) settingsOpen = true
            }
            settingsOpen -> settingsOpen = false
        }
    }

    PredictiveBackHandler(
        enabled = controller.phase != BeltPhase.CLOSED &&
            !settingsOpen && !wallpaperManagerOpen && !dockEditing,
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
            !settingsOpen && !wallpaperManagerOpen && !dockEditing,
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

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Keep the wallpaper untransformed while the dock is being
                    // edited so Haze can sample it at native resolution.
                    scaleX = 1f
                    scaleY = 1f
                }
                .hazeSource(state = hazeState),
        ) {
            WallpaperCanvas(
                preset = activePreset,
                // Cheap, bounded blur. Read inside the graphics layer so progress
                // frames don't trigger full-tree recomposition.
                blurRadius = {
                    // The dock editor, drawer sheet and drawer search bar use
                    // Haze effects; only the belt keeps a global wallpaper blur.
                    activePreset.blurRadius + controller.progress.value * 6f
                },
                // No film-grain layer over the live wallpaper on the home surface.
                grainIntensity = 0f,
            )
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
            !dockEditing && !settingsOpen && !wallpaperManagerOpen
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
                                    if (dockBounds.value?.contains(
                                            down.position.x.toInt(),
                                            down.position.y.toInt(),
                                        ) == true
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

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: break
                                        val y = change.position.y
                                        val dy = y - lastY

                                        if (!moved && abs(dy) > touchSlop) {
                                            moved = true
                                            longPressJob.cancel()
                                        }

                                        val drawerClosed =
                                            drawerController.phase == DrawerPhase.CLOSED
                                        val reopeningWhileClosing =
                                            drawerController.phase == DrawerPhase.CLOSING && dy < 0f
                                        if (moved && !longPressFired &&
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
                                            // No velocity boost in the visual
                                            // scrub: the sheet tracks the finger
                                            // exactly so a reversal can cancel.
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
                                    if (!moved && !longPressFired && !dragging &&
                                        down.position.y >= screenHeightPx * 0.78f
                                    ) {
                                        // The bottom handle is above the system
                                        // gesture zone; tapping it is the
                                        // reliable reopen path after close.
                                        drawerController.open()
                                    }
                                    if (dragging && drawerController.phase != DrawerPhase.CLOSED) {
                                        // A deliberate slide back down cancels
                                        // the open even when net travel is
                                        // still above zero.
                                        val retreat = peakProgress - currentProgress
                                        // Boost only the settle decision, never
                                        // the live scrub, so quick flicks open
                                        // but mid-pull reversals still cancel.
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
                .graphicsLayer {
                    val t = controller.progress.value
                    val e = editProgress
                    val scale = (1f - 0.25f * t) * (1f - 0.08f * e)
                    scaleX = scale
                    scaleY = scale
                    rotationZ = TiltDirection.RIGHT.homeRotationZ * sideAnim.value * t
                    rotationY = TiltDirection.RIGHT.homeRotationY * sideAnim.value * t
                    cameraDistance = 16f * density.density
                    // No drawer dim: the frosted sheet supplies its own tint.
                    // Dock edit mode replaces the home layer with its overlay.
                    alpha = (1f - 0.38f * t) * (1f - e)
                },
        ) {
            RiceClock(
                palette = palette,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 44.dp),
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
                HomeDock(
                    apps = apps,
                    settings = activeDockSettings,
                    preset = activePreset,
                    hazeState = hazeState,
                    iconPack = settings.iconPack,
                    iconRadius = settings.iconCornerRadius,
                    packPackage = settings.iconPackPackage,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                    onBounds = { dockBounds.value = it },
                    onEditRequest = { beginDockEdit() },
                )
            }
        }

        // Compose by phase, not by progress: a stale progress value must never
        // leave an invisible full-screen touch layer behind.
        if (controller.phase != BeltPhase.CLOSED) {
            TiltedBelt(
                presets = visiblePresets,
                activeIndex = activeVisibleIndex,
                accent = accent,
                onActiveIndexChange = { index ->
                    val safe = index.coerceIn(0, visiblePresets.lastIndex)
                    val id = visiblePresets[safe].id
                    presets.indexOfFirst { it.id == id }
                        .takeIf { it >= 0 }
                        ?.let { setActiveWallpaper(it) }
                },
                onSelect = { index ->
                    val safe = index.coerceIn(0, visiblePresets.lastIndex)
                    val id = visiblePresets[safe].id
                    rippleColor = palette.firstOrNull()?.let { Color(it) } ?: accent
                    rippleTrigger += 1
                    setActiveWallpaper(id)
                    controller.close()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = controller.progress.value },
                side = { sideAnim.value },
            )

            BeltRail(
                hazeState = hazeState,
                side = { sideAnim.value },
                progress = { controller.progress.value },
                accent = accent,
                onSettings = { openSettings() },
                onFlip = { flipBeltSide() },
                onWallpapers = { openWallpaperManager(fromSettings = false) },
                modifier = Modifier.fillMaxSize(),
            )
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
                iconPack = settings.iconPack,
                iconRadius = settings.iconCornerRadius,
                packPackage = settings.iconPackPackage,
                modifier = Modifier.fillMaxSize(),
            )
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
                onBack = { settingsOpen = false },
                onBeltSideToggle = { flipBeltSide() },
                onDockVisibleToggle = {
                    settingsStore.save(settingsStore.saved.copy(dockVisible = !settings.dockVisible))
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
                onSelect = { id -> setActiveWallpaper(id) },
                onToggleHidden = { id ->
                    setWallpaperHidden(id, id !in settingsStore.saved.hiddenWallpaperIds)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        SelectionRipple(
            trigger = rippleTrigger,
            color = rippleColor,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
