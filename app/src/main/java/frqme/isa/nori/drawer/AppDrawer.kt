package frqme.isa.nori.drawer

import android.graphics.Rect
import android.view.ViewConfiguration
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import frqme.isa.nori.R
import frqme.isa.nori.settings.DrawerStyle
import frqme.isa.nori.settings.IconPackStyle
import frqme.isa.nori.ui.glass.NoriGlassCard
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val GRID_COLUMNS = 5
private const val GRID_CHUNK_SIZE = GRID_COLUMNS

/**
 * All-apps drawer adapted from Murine Launcher's stock-like all-apps view:
 * a full-screen frosted sheet, floating rounded search field, real icons in a
 * dense grid, and pull-down-to-close from anywhere on the drawer.
 *
 * It can also render as SPOTLIGHT: a floating top-aligned command palette over
 * the same frosted backdrop. Both styles share search, categories, math,
 * scrubbing and the long-press action menu.
 */
@OptIn(ExperimentalComposeUiApi::class, ExperimentalAnimationApi::class)
@Composable
fun AppDrawer(
    apps: List<AppInfo>,
    accent: Color,
    iconPack: IconPackStyle = IconPackStyle.SYSTEM,
    iconRadius: Float = 14f,
    packPackage: String? = null,
    hazeState: HazeState,
    controller: DrawerController,
    onDismiss: () -> Unit,
    style: DrawerStyle = DrawerStyle.GRID,
    autoOpenKeyboard: Boolean = true,
    /** Packages hidden from browse/categories. Spotlight can still find them. */
    hiddenApps: Set<String> = emptySet(),
    /** Also keep hidden packages out of explicit Spotlight searches. */
    hideHiddenAppsEverywhere: Boolean = false,
    onAddToHome: (String) -> Unit = {},
    onAddToDock: (String) -> Unit = {},
    onAppInfo: (String) -> Unit = {},
    onUninstall: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val screenHeightPx = context.resources.displayMetrics.heightPixels.toFloat()
    val screenWidthPx = context.resources.displayMetrics.widthPixels.toFloat()
    val topZonePx = with(density) { 160.dp.toPx() }
    val scrubberExclusionPx = with(density) { 34.dp.toPx() }
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    var query by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    var hasBeenOpen by remember { mutableStateOf(false) }
    // Anchored to the tile in root coordinates and drawn in a top-level
    // overlay, so neither the grid nor the palette can clip/cover it.
    var menu by remember { mutableStateOf<Pair<String, Rect>?>(null) }

    LaunchedEffect(interactive) {
        ready = false
        if (interactive) {
            hasBeenOpen = true
            // Let the opening spring settle before taps can fall through.
            delay(220L)
            ready = true
        } else {
            menu = null
            keyboard?.hide()
        }
    }

    LaunchedEffect(interactive, style, autoOpenKeyboard, ready) {
        if (interactive && ready && autoOpenKeyboard) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    LaunchedEffect(query) {
        menu = null
        runCatching { listState.scrollToItem(0) }
    }
    LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
        menu = null
    }

    // The icon grid is composed only once the sheet is actually open. During
    // the opening drag we keep only the cheap backdrop/search shell alive.
    val showGrid = interactive || hasBeenOpen

    val math = remember(query) { evaluateDrawerMath(query) }
    // Browse surfaces always omit hidden apps. Spotlight deliberately uses the
    // full list once the user has typed a query, unless they asked to hide the
    // apps everywhere.
    val browseApps = remember(apps, hiddenApps) {
        if (hiddenApps.isEmpty()) apps else apps.filterNot { it.packageName in hiddenApps }
    }
    val searchPool = remember(browseApps, apps, style, query, hideHiddenAppsEverywhere) {
        if (!hideHiddenAppsEverywhere && style == DrawerStyle.SPOTLIGHT && query.isNotBlank()) {
            apps
        } else {
            browseApps
        }
    }
    val searched = remember(searchPool, query, math) {
        if (math != null) emptyList() else FuzzySearch.rank(searchPool, query)
    }
    val visibleApps = searched
    val rows = remember(visibleApps) { visibleApps.chunked(GRID_CHUNK_SIZE) }

    val launchTopMatch: () -> Unit = {
        val top = visibleApps.firstOrNull()
        if (top != null) launchApp(context, top)
        else math?.let { result ->
            clipboard.setText(AnnotatedString(result.value))
        }
        Unit
    }

    // The input box never moves. Only the visual layer below is translated,
    // so pointer coordinates stay stable while the sheet is scrubbing.
    Box(
        modifier
            .fillMaxSize()
            // Pull down from the top zone, or from the top of the list, to
            // close. Everywhere else the list keeps its own scrolling.
            .pointerInput(controller) {
                val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
                coroutineScope {
                    awaitPointerEventScope {
                        while (true) {
                            val first = awaitPointerEvent(PointerEventPass.Initial)
                                .changes.firstOrNull { it.pressed }
                                ?: continue

                            // Only own gestures once fully open; during
                            // open/close the root gesture owns the sheet.
                            if (controller.phase != DrawerPhase.OPEN) {
                                continue
                            }

                            val pointerId = first.id
                            val startY = first.position.y
                            val listAtTop = listState.firstVisibleItemIndex == 0 &&
                                listState.firstVisibleItemScrollOffset == 0
                            // The scrubber owns its own strip on the right edge.
                            val ownsClose = (startY <= topZonePx || listAtTop) &&
                                first.position.x < screenWidthPx - scrubberExclusionPx
                            var lastY = startY
                            var lastTime = first.uptimeMillis
                            var dragging = false
                            var totalDown = 0f
                            var maxDown = 0f
                            var progressNow = 1f
                            var velocity = 0f

                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial)
                                    .changes.firstOrNull { it.id == pointerId }
                                    ?: break
                                val dy = change.position.y - lastY

                                // Accumulate from the first move event: a slow,
                                // steady pull produces tiny per-event deltas and
                                // must still be recognized as a close gesture.
                                if (ownsClose) {
                                    totalDown += dy
                                    if (totalDown > maxDown) maxDown = totalDown
                                }
                                if (!dragging && ownsClose && totalDown > touchSlop) {
                                    dragging = true
                                }

                                if (dragging) {
                                    val now = change.uptimeMillis
                                    val dt = (now - lastTime).coerceAtLeast(1L)
                                    lastTime = now
                                    velocity = (dy / dt) * 1000f
                                    // Shorter travel makes the sheet visibly follow
                                    // even a small pull before the finger is lifted.
                                    progressNow =
                                        (1f - totalDown / (screenHeightPx * 0.34f)).coerceIn(0f, 1f)
                                    controller.scrub(progressNow)
                                    change.consume()
                                }

                                lastY = change.position.y
                                if (!change.pressed) break
                            }

                            if (dragging) {
                                // A modest pull or a soft downward flick closes;
                                // pulling back up still cancels cleanly.
                                val pulledBackUp =
                                    maxDown - totalDown > screenHeightPx * 0.08f
                                val upwardFlick = velocity < -180f
                                val downwardFlick = velocity > 180f
                                val modestPull = totalDown >= screenHeightPx * 0.07f
                                val commitClose = when {
                                    pulledBackUp || upwardFlick -> false
                                    downwardFlick || modestPull -> true
                                    else -> progressNow <= 0.55f
                                }
                                if (commitClose) {
                                    onDismiss()
                                } else {
                                    controller.open()
                                }
                            }
                        }
                    }
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = controller.progress.value.coerceIn(0f, 1f)
                    translationY = (1f - p) * size.height
                    alpha = p
                },
        ) {
            // Source-backed frosted sheet. The dark gradient stays as a light
            // depth tint; Haze provides the real blur from the wallpaper.
            Box(
                Modifier
                    .fillMaxSize()
                    .hazeEffect(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = Color.Transparent,
                            tint = HazeTint(Color(0xFF0B0F18).copy(alpha = 0.42f)),
                            blurRadius = 20.dp,
                            noiseFactor = 0f,
                        ),
                    ),
            )
            DrawerBackdrop(
                alpha = if (style == DrawerStyle.SPOTLIGHT) 0x55 / 255f else 0x2E / 255f,
                modifier = Modifier.fillMaxSize(),
            )

            if (style == DrawerStyle.CATEGORIES) {
                BentoContent(
                    allApps = searchPool,
                    apps = visibleApps,
                    accent = accent,
                    hazeState = hazeState,
                    iconPack = iconPack,
                    iconRadius = iconRadius,
                    packPackage = packPackage,
                    query = query,
                    onQueryChange = { query = it },
                    ready = ready,
                    focusRequester = focusRequester,
                    onSearch = launchTopMatch,
                    math = math,
                    showGrid = showGrid,
                    listState = listState,
                    onLaunch = { launchApp(context, it) },
                    onLongPress = { app, rect -> menu = app.packageName to rect },
                )
            } else if (style == DrawerStyle.SPOTLIGHT) {
                SpotlightContent(
                    apps = searched,
                    accent = accent,
                    hazeState = hazeState,
                    iconPack = iconPack,
                    iconRadius = iconRadius,
                    packPackage = packPackage,
                    query = query,
                    onQueryChange = { query = it },
                    ready = ready,
                    focusRequester = focusRequester,
                    onSearch = launchTopMatch,
                    math = math,
                    showGrid = showGrid,
                    listState = listState,
                    onLaunch = { launchApp(context, it) },
                    onLongPress = { app, rect -> menu = app.packageName to rect },
                )
            } else {
                GridContent(
                    apps = visibleApps,
                    accent = accent,
                    hazeState = hazeState,
                    iconPack = iconPack,
                    iconRadius = iconRadius,
                    packPackage = packPackage,
                    query = query,
                    onQueryChange = { query = it },
                    ready = ready,
                    focusRequester = focusRequester,
                    onSearch = launchTopMatch,
                    math = math,
                    showGrid = showGrid,
                    listState = listState,
                    onLaunch = { launchApp(context, it) },
                    onLongPress = { app, rect -> menu = app.packageName to rect },
                )
            }
        }

        // Top-layer context menu: placed against the tile's real screen bounds
        // and outside the list, so no row or search field can clip/cover it.
        val anchor = menu
        if (anchor != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .zIndex(10f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { menu = null },
                    ),
            ) {
                val rect = anchor.second
                val menuWidth = 156.dp
                val menuHeight = 148.dp
                val menuWidthPx = with(density) { menuWidth.toPx() }
                val menuHeightPx = with(density) { menuHeight.toPx() }
                val gapPx = with(density) { 6.dp.toPx() }
                val maxX = (screenWidthPx - menuWidthPx - gapPx).coerceAtLeast(gapPx)
                val maxY = (screenHeightPx - menuHeightPx - gapPx).coerceAtLeast(gapPx)
                val tileCenterX = rect.centerX() - menuWidthPx / 2f
                val tileCenterY = rect.centerY() - menuHeightPx / 2f

                // Prefer below, then above, then whichever side has more room.
                val (x, y) = when {
                    screenHeightPx - rect.bottom >= menuHeightPx + gapPx ->
                        tileCenterX.coerceIn(gapPx, maxX) to (rect.bottom + gapPx)
                    rect.top >= menuHeightPx + gapPx ->
                        tileCenterX.coerceIn(gapPx, maxX) to (rect.top - menuHeightPx - gapPx)
                    screenWidthPx - rect.right >= menuWidthPx + gapPx ->
                        (rect.right + gapPx).coerceIn(gapPx, maxX) to tileCenterY.coerceIn(gapPx, maxY)
                    else ->
                        (rect.left - menuWidthPx - gapPx).coerceIn(gapPx, maxX) to
                            tileCenterY.coerceIn(gapPx, maxY)
                }

                Column(
                    Modifier
                        .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                        .width(menuWidth)
                        .height(menuHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .hazeEffect(
                            state = hazeState,
                            style = HazeStyle(
                                backgroundColor = Color.Transparent,
                                tint = HazeTint(Color(0xFF1A1D2B).copy(alpha = 0.45f)),
                                blurRadius = 16.dp,
                                noiseFactor = 0f,
                            ),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        )
                        .padding(4.dp),
                ) {
                    val pkg = anchor.first
                    MenuAction("Add to Home") {
                        menu = null
                        onAddToHome(pkg)
                    }
                    MenuAction("Add to Dock") {
                        menu = null
                        onAddToDock(pkg)
                    }
                    MenuAction("App Info") {
                        menu = null
                        onAppInfo(pkg)
                    }
                    MenuAction("Uninstall", danger = true) {
                        menu = null
                        onUninstall(pkg)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuAction(
    label: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = label,
            color = if (danger) Color(0xFFFF8A80) else Color.White,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun GridContent(
    apps: List<AppInfo>,
    accent: Color,
    hazeState: HazeState,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    ready: Boolean,
    focusRequester: FocusRequester,
    onSearch: () -> Unit,
    math: MathResult?,
    showGrid: Boolean,
    listState: LazyListState,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        DrawerSearchField(
            query = query,
            onQueryChange = onQueryChange,
            enabled = ready,
            accent = accent,
            hazeState = hazeState,
            focusRequester = focusRequester,
            onSearch = onSearch,
            math = math,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        )

        if (showGrid) {
            MathCard(math = math, accent = accent, hazeState = hazeState)
            Spacer(Modifier.height(14.dp))

            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    // Reserve the rail's width so tiles never sit underneath it.
                    modifier = Modifier.fillMaxSize().padding(end = 34.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    items(
                        items = apps.chunked(GRID_CHUNK_SIZE),
                        key = { row -> row.firstOrNull()?.packageName ?: "empty" },
                    ) { row ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { app ->
                                AppTile(
                                    app = app,
                                    enabled = ready,
                                    iconPack = iconPack,
                                    iconRadius = iconRadius,
                                    packPackage = packPackage,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onLaunch(app) },
                                    onLongPress = { rect -> onLongPress(app, rect) },
                                )
                            }
                        }
                    }
                }
                if (apps.isEmpty() && math == null) {
                    Text(
                        text = if (query.isBlank()) {
                            stringResource(R.string.drawer_no_apps_in_category)
                        } else {
                            stringResource(R.string.drawer_no_matches)
                        },
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 13.sp,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                AlphabetScrubber(
                    apps = apps,
                    listState = listState,
                    accent = accent,
                    hazeState = hazeState,
                    enabled = ready && apps.isNotEmpty(),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp)
                        .zIndex(2f),
                )
            }
        }
    }
}

@Composable
private fun BentoContent(
    allApps: List<AppInfo>,
    apps: List<AppInfo>,
    accent: Color,
    hazeState: HazeState,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    ready: Boolean,
    focusRequester: FocusRequester,
    onSearch: () -> Unit,
    math: MathResult?,
    showGrid: Boolean,
    listState: LazyListState,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
) {
    var expandedCategory by remember { mutableStateOf<AppCategory?>(null) }
    LaunchedEffect(query) { expandedCategory = null }

    val grouped = remember(allApps) {
        AppCategory.entries.associateWith { category ->
            allApps.filter { it.category == category }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        DrawerSearchField(
            query = query,
            onQueryChange = onQueryChange,
            enabled = ready,
            accent = accent,
            hazeState = hazeState,
            focusRequester = focusRequester,
            onSearch = onSearch,
            math = math,
            modifier = Modifier.fillMaxWidth().height(48.dp),
        )

        if (showGrid) {
            MathCard(math = math, accent = accent, hazeState = hazeState)
            Spacer(Modifier.height(12.dp))

            when {
                expandedCategory != null -> {
                    val category = expandedCategory!!
                    val categoryApps = grouped[category].orEmpty()
                    CategoryHeader(
                        category = category,
                        count = categoryApps.size,
                        accent = accent,
                        hazeState = hazeState,
                        onBack = { expandedCategory = null },
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(
                            items = categoryApps.chunked(GRID_CHUNK_SIZE),
                            key = { row -> row.firstOrNull()?.packageName ?: "empty" },
                        ) { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { app ->
                                    AppTile(
                                        app = app,
                                        enabled = ready,
                                        iconPack = iconPack,
                                        iconRadius = iconRadius,
                                        packPackage = packPackage,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onLaunch(app) },
                                        onLongPress = { rect -> onLongPress(app, rect) },
                                    )
                                }
                            }
                        }
                    }
                }

                query.isBlank() && math == null -> {
                    // No A-Z rail here: the whole width belongs to the bento.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(AppCategory.entries.toList(), key = { it.name }) { category ->
                            BentoCategoryCard(
                                category = category,
                                apps = grouped[category].orEmpty(),
                                accent = accent,
                                hazeState = hazeState,
                                iconPack = iconPack,
                                iconRadius = iconRadius,
                                packPackage = packPackage,
                                enabled = ready,
                                onOpen = { expandedCategory = category },
                                onLaunch = onLaunch,
                                onLongPress = onLongPress,
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(
                            items = apps.chunked(GRID_CHUNK_SIZE),
                            key = { row -> row.firstOrNull()?.packageName ?: "empty" },
                        ) { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { app ->
                                    AppTile(
                                        app = app,
                                        enabled = ready,
                                        iconPack = iconPack,
                                        iconRadius = iconRadius,
                                        packPackage = packPackage,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onLaunch(app) },
                                        onLongPress = { rect -> onLongPress(app, rect) },
                                    )
                                }
                            }
                        }
                    }
                    if (apps.isEmpty() && math == null) {
                        Text(
                            text = stringResource(R.string.drawer_no_matches),
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 13.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryHeader(
    category: AppCategory,
    count: Int,
    accent: Color,
    hazeState: HazeState,
    onBack: () -> Unit,
) {
    NoriGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(16.dp),
        tint = Color.White,
        opacity = 0.1f,
        blurRadius = 14.dp,
        accent = accent,
        onClick = onBack,
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Row(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = stringResource(R.string.drawer_all), color = accent, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(R.string.drawer_category_format, category.label, count),
                color = Color.White.copy(alpha = 0.84f),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun BentoCategoryCard(
    category: AppCategory,
    apps: List<AppInfo>,
    accent: Color,
    hazeState: HazeState,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    enabled: Boolean,
    onOpen: () -> Unit,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
) {
    NoriGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(24.dp),
        tint = Color.White,
        opacity = 0.09f,
        blurRadius = 18.dp,
        accent = accent,
        modifier = Modifier.height(196.dp),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(12.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled, onClick = onOpen),
            ) {
                Text(
                    text = category.label,
                    color = Color.White,
                    fontSize = 14.sp,
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().weight(1f)) {
                Row(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BentoAppSlot(
                        app = apps.getOrNull(0),
                        modifier = Modifier.weight(1f),
                        accent = accent,
                        hazeState = hazeState,
                        iconPack = iconPack,
                        iconRadius = iconRadius,
                        packPackage = packPackage,
                        enabled = enabled,
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                    )
                    BentoAppSlot(
                        app = apps.getOrNull(1),
                        modifier = Modifier.weight(1f),
                        accent = accent,
                        hazeState = hazeState,
                        iconPack = iconPack,
                        iconRadius = iconRadius,
                        packPackage = packPackage,
                        enabled = enabled,
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BentoAppSlot(
                        app = apps.getOrNull(2),
                        modifier = Modifier.weight(1f),
                        accent = accent,
                        hazeState = hazeState,
                        iconPack = iconPack,
                        iconRadius = iconRadius,
                        packPackage = packPackage,
                        enabled = enabled,
                        onLaunch = onLaunch,
                        onLongPress = onLongPress,
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable(enabled = enabled, onClick = onOpen),
                    ) {
                        val preview = apps.drop(3).take(4)
                        Column(Modifier.fillMaxSize()) {
                            repeat(2) { row ->
                                Row(
                                    Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    repeat(2) { col ->
                                        val app = preview.getOrNull(row * 2 + col)
                                        Box(
                                            Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (app != null) {
                                                Image(
                                                    bitmap = app.displayIcon(iconPack, packPackage),
                                                    contentDescription = null,
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clip(RoundedCornerShape((iconRadius / 2).dp)),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoAppSlot(
    app: AppInfo?,
    modifier: Modifier,
    accent: Color,
    hazeState: HazeState,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    enabled: Boolean,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
) {
    var slotRect by remember { mutableStateOf<Rect?>(null) }
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                val size = coordinates.size
                slotRect = Rect(
                    position.x.toInt(),
                    position.y.toInt(),
                    (position.x + size.width).toInt(),
                    (position.y + size.height).toInt(),
                )
            }
            .then(
                if (app != null) {
                    Modifier.combinedClickable(
                        enabled = enabled,
                        onClick = { onLaunch(app) },
                        onLongClick = { slotRect?.let { rect -> onLongPress(app, rect) } },
                    )
                } else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (app != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    bitmap = app.displayIcon(iconPack, packPackage),
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(iconRadius.dp)),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = app.label,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(text = stringResource(R.string.drawer_all), color = accent.copy(alpha = 0.4f), fontSize = 18.sp)
        }
    }
}

@Composable
private fun SpotlightContent(
    apps: List<AppInfo>,
    accent: Color,
    hazeState: HazeState,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    ready: Boolean,
    focusRequester: FocusRequester,
    onSearch: () -> Unit,
    math: MathResult?,
    showGrid: Boolean,
    listState: LazyListState,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo, Rect) -> Unit,
) {
    // Spotlight starts as just a floating search bar. Results (and the math
    // answer) only appear once something is typed.
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(56.dp))
        DrawerSearchField(
            query = query,
            onQueryChange = onQueryChange,
            enabled = ready,
            accent = accent,
            hazeState = hazeState,
            focusRequester = focusRequester,
            onSearch = onSearch,
            math = math,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .height(52.dp),
        )

        if (showGrid && query.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            NoriGlassCard(
                hazeState = hazeState,
                shape = RoundedCornerShape(24.dp),
                tint = Color(0xFF0B0F18),
                opacity = 0.48f,
                blurRadius = 24.dp,
                accent = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = 460.dp),
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    // Keep the math card at the very top so a pure expression
                    // like `5*5` always shows its answer immediately.
                    MathCard(math = math, accent = accent, hazeState = hazeState)
                    Spacer(Modifier.height(8.dp))
                    if (apps.isEmpty() && math == null) {
                        Text(
                            text = stringResource(R.string.drawer_no_matches),
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            contentPadding = PaddingValues(bottom = 4.dp),
                        ) {
                            items(apps, key = { it.packageName }) { app ->
                                SpotlightRow(
                                    app = app,
                                    accent = accent,
                                    iconPack = iconPack,
                                    iconRadius = iconRadius,
                                    packPackage = packPackage,
                                    enabled = ready,
                                    onClick = { onLaunch(app) },
                                    onLongPress = { rect -> onLongPress(app, rect) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightRow(
    app: AppInfo,
    accent: Color,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongPress: (Rect) -> Unit,
) {
    var rowRect by remember { mutableStateOf<Rect?>(null) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                val size = coordinates.size
                rowRect = Rect(
                    position.x.toInt(),
                    position.y.toInt(),
                    (position.x + size.width).toInt(),
                    (position.y + size.height).toInt(),
                )
            }
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = { rowRect?.let(onLongPress) },
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            bitmap = app.displayIcon(iconPack, packPackage),
            contentDescription = null,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(iconRadius.dp)),
        )
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = app.packageName,
                color = Color.White.copy(alpha = 0.38f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(R.string.drawer_enter_key),
            color = accent.copy(alpha = 0.7f),
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun DrawerSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    enabled: Boolean,
    accent: Color,
    hazeState: HazeState,
    focusRequester: FocusRequester,
    onSearch: () -> Unit,
    math: MathResult? = null,
    modifier: Modifier = Modifier,
) {
    NoriGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(24.dp),
        tint = Color.White,
        opacity = 0.1f,
        blurRadius = 12.dp,
        accent = accent,
        borderWidth = 0.5.dp,
        modifier = modifier,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .padding(horizontal = 14.dp)
                .align(Alignment.CenterStart),
            singleLine = true,
            enabled = enabled,
            textStyle = LocalTextStyle.current.copy(
                color = Color.White,
                fontSize = 16.sp,
            ),
            cursorBrush = SolidColor(accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            decorationBox = { inner ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SearchGlyph(color = Color.White.copy(alpha = 0.62f))
                    Spacer(Modifier.size(12.dp))
                    Box(Modifier.weight(1f)) {
                        inner()
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.drawer_search_hint),
                                color = Color.White.copy(alpha = 0.48f),
                                fontSize = 16.sp,
                            )
                        }
                    }
                    if (math != null) {
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.drawer_math_result, math.value),
                            color = accent,
                            fontSize = 14.sp,
                            maxLines = 1,
                        )
                    }
                    if (query.isNotEmpty()) {
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.drawer_clear),
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 20.sp,
                            modifier = Modifier.clickable(enabled = enabled) { onQueryChange("") },
                        )
                    }
                }
            },
        )
    }
}

@Composable
private fun MathCard(
    math: MathResult?,
    accent: Color,
    hazeState: HazeState,
) {
    if (math == null) return
    val clipboard = LocalClipboardManager.current
    var copied by remember(math) { mutableStateOf(false) }
    Spacer(Modifier.height(10.dp))
    NoriGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(18.dp),
        tint = accent,
        opacity = 0.16f,
        blurRadius = 18.dp,
        accent = accent,
        borderWidth = 0.75.dp,
        onClick = {
            clipboard.setText(AnnotatedString(math.value))
            copied = true
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = math.expression,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.drawer_math_result, math.value),
                color = Color.White,
                fontSize = 24.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (copied) stringResource(R.string.drawer_math_copied) else stringResource(R.string.drawer_math_tap_to_copy),
                color = accent.copy(alpha = 0.8f),
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun AlphabetScrubber(
    apps: List<AppInfo>,
    listState: LazyListState,
    accent: Color,
    hazeState: HazeState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val letters = remember { listOf("#") + ('A'..'Z').map { it.toString() } }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val letterStyle = remember { TextStyle(fontSize = 10.sp, fontFamily = FontFamily.Monospace) }
    val bubbleStyle = remember { TextStyle(fontSize = 18.sp) }
    // Optical centering: advance-box centering leaves most glyphs looking
    // off-centre because their ink is not symmetric inside the advance.
    val opticalOffsets = remember(letters, textMeasurer, letterStyle, density) {
        letters.associateWith { letter ->
            opticalLetterOffset(letter, letterStyle, textMeasurer, density)
        }
    }
    var activeIndex by remember { mutableStateOf<Int?>(null) }
    var activePoint by remember { mutableStateOf<Offset?>(null) }
    var heightPx by remember { mutableStateOf(0f) }

    fun scrollToLetter(letter: String) {
        val appIndex = apps.indexOfFirst { scrubKey(it.label) == letter }
        if (appIndex >= 0) {
            scope.launch {
                runCatching { listState.animateScrollToItem(appIndex / GRID_CHUNK_SIZE) }
            }
        }
    }

    Box(
        modifier
            .width(22.dp)
            .fillMaxHeight()
            .onGloballyPositioned { heightPx = it.size.height.toFloat() }
            .pointerInput(apps, enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun update(position: Offset) {
                            val stripHeight = size.height.toFloat()
                            if (stripHeight <= 0f) return
                            val y = position.y.coerceIn(0f, stripHeight)
                            val index = (y / stripHeight * letters.size)
                                .toInt()
                                .coerceIn(0, letters.lastIndex)
                            // Keep the bubble next to the finger from the very
                            // first touch, rather than snapping to a slot centre.
                            activePoint = Offset(
                                position.x.coerceIn(0f, size.width.toFloat()),
                                y,
                            )
                            if (index != activeIndex) {
                                activeIndex = index
                                scrollToLetter(letters[index])
                            }
                        }
                        update(down.position)
                        down.consume()
                        while (true) {
                            val change = awaitPointerEvent()
                                .changes.firstOrNull { it.id == down.id }
                                ?: break
                            if (!change.pressed) break
                            update(change.position)
                            change.consume()
                        }
                        activeIndex = null
                        activePoint = null
                    }
                }
            },
    ) {
        NoriGlassCard(
            hazeState = hazeState,
            shape = RoundedCornerShape(24.dp),
            tint = Color.White,
            opacity = 0.1f,
            blurRadius = 16.dp,
            accent = accent,
            borderWidth = 0.5.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(vertical = 6.dp),
                // Column places narrow children at Start by default, which is
                // why the letters looked left even when their own box was
                // centred. Align them in the column first, then nudge optically.
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                letters.forEach { letter ->
                    Text(
                        text = letter,
                        style = letterStyle.copy(
                            color = if (letter == activeIndex?.let { letters[it] }) accent
                            else Color.White.copy(alpha = 0.7f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .align(Alignment.CenterHorizontally)
                            .offset(x = opticalOffsets[letter] ?: 0.dp),
                    )
                }
            }
        }
        val index = activeIndex
        val point = activePoint
        if (index != null && point != null) {
            val bubblePx = with(density) { 40.dp.toPx() }
            val gapPx = with(density) { 4.dp.toPx() }
            // Sit just left of the finger, with its centre on the touch Y from
            // the first frame and clamped so it never leaves the rail.
            val bubbleX = point.x - gapPx - bubblePx
            val bubbleY = (point.y - bubblePx / 2f)
                .coerceIn(0f, (heightPx - bubblePx).coerceAtLeast(0f))
            NoriGlassCard(
                hazeState = hazeState,
                shape = RoundedCornerShape(14.dp),
                tint = Color.White,
                opacity = 0.16f,
                blurRadius = 14.dp,
                accent = accent,
                modifier = Modifier
                    .size(40.dp)
                    .offset {
                        IntOffset(bubbleX.roundToInt(), bubbleY.roundToInt())
                    },
            ) {
                Text(
                    text = letters[index],
                    style = bubbleStyle.copy(color = Color.White),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(
                            x = opticalLetterOffset(
                                letters[index],
                                bubbleStyle,
                                textMeasurer,
                                density,
                            ),
                        ),
                )
            }
        }
    }
}

/**
 * Horizontal nudge that makes a glyph's *ink* centre sit on the layout centre.
 * Measuring the drawn path (rather than the advance box) is what makes the
 * scrubber look centred instead of merely being centred.
 */
private fun opticalLetterOffset(
    text: String,
    style: TextStyle,
    textMeasurer: TextMeasurer,
    density: Density,
): Dp {
    if (text.isEmpty()) return 0.dp
    val layout = textMeasurer.measure(text, style)
    val ink = layout.getPathForRange(0, text.length).getBounds()
    val inkCenter = (ink.left + ink.right) / 2f
    val offsetPx = layout.size.width / 2f - inkCenter
    return with(density) { offsetPx.toDp() }
}

private fun scrubKey(label: String): String {
    val first = label.trim().firstOrNull() ?: return "#"
    if (first.isDigit()) return "#"
    val upper = first.uppercaseChar()
    return if (upper in 'A'..'Z') upper.toString() else "#"
}

@Composable
private fun SearchGlyph(color: Color) {
    val size = 22.dp
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val unit = 1.dp.toPx()
        val ringOffset = Offset(9f * unit, 9f * unit)
        drawCircle(
            color = color,
            radius = 6f * unit,
            center = ringOffset,
            style = Stroke(width = 1.6f * unit),
        )
        drawLine(
            color = color,
            start = Offset(13f * unit, 13f * unit),
            end = Offset(17.5f * unit, 17.5f * unit),
            strokeWidth = 1.6f * unit,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun AppTile(
    app: AppInfo,
    enabled: Boolean,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongPress: (Rect) -> Unit = {},
) {
    var tileRect by remember { mutableStateOf<Rect?>(null) }
    Box(
        modifier = modifier.onGloballyPositioned { coordinates ->
            val position = coordinates.positionInRoot()
            val size = coordinates.size
            tileRect = Rect(
                position.x.toInt(),
                position.y.toInt(),
                (position.x + size.width).toInt(),
                (position.y + size.height).toInt(),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    enabled = enabled,
                    onClick = onClick,
                    onLongClick = { tileRect?.let(onLongPress) },
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                bitmap = app.displayIcon(iconPack, packPackage),
                contentDescription = null,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(iconRadius.dp)),
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = app.label,
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
