package frqme.isa.nori.ui.widgets

import android.appwidget.AppWidgetHost
import android.graphics.Rect
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import frqme.isa.nori.R
import frqme.isa.nori.audio.VisualizerState
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.settings.IconPackStyle
import frqme.isa.nori.wallpaper.DepthSubjectImage
import kotlin.math.roundToInt

/**
 * Bottom room kept clear for the dock line: 72 dp of dock, its 16 dp lift and
 * the navigation bar underneath. Everything above the dock belongs to the grid.
 */
val DOCK_RESERVE = 136.dp

private const val EDGE_PAGE_DWELL_MS = 650L

/**
 * The live home grid. In edit mode each widget can be dragged between cells
 * and dragged by its corner handle to span more cells. Layout is snapped to
 * the grid and collision-checked so widgets never stack on each other.
 */
@Composable
fun WidgetLayer(
    items: List<WidgetItem>,
    apps: List<AppInfo>,
    dockPackages: List<String>,
    hazeState: HazeState,
    host: AppWidgetHost,
    palette: List<Int>,
    accent: Color,
    visualizer: VisualizerState,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    editing: Boolean,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onChange: (WidgetItem) -> Unit,
    onBounds: (List<Rect>) -> Unit,
    /** True while a widget is being dragged or resized. */
    onDragActive: (Boolean) -> Unit = {},
    /** Opens Nori's own Spotlight with the keyboard already focused. */
    onOpenSearch: () -> Unit = {},
    /** Opens the app drawer when a home widget is swiped up. */
    onSwipeUp: () -> Unit = {},
    /** Double tap on a widget body opens the desktop cube overview. */
    onDoubleTap: () -> Unit = {},
    /** Page switching while a widget is dragged in edit mode. */
    pageCount: Int = 1,
    currentPage: Int = 0,
    onDrag: (String, Float, Float, Int, Int) -> Unit = { _, _, _, _, _ -> },
    /** Ghost state owned by another page while a drag crosses over. */
    externalDragId: String? = null,
    externalDragOffset: Offset = Offset.Zero,
    externalDragTarget: Pair<Int, Int>? = null,
    onPageEdge: (String, Int, Int, Int, Int) -> Pair<Int, Int>? = { _, _, _, _, _ -> null },
    /** Transparent subject PNG, drawn over clocks but under other home UI. */
    depthCutout: Uri? = null,
    depthCutoutAlpha: () -> Float = { 1f },
    modifier: Modifier = Modifier,
) {
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val density = LocalDensity.current
    var gridOrigin by remember { mutableStateOf(Offset.Zero) }
    val onBoundsState = rememberUpdatedState(onBounds)
    LaunchedEffect(Unit) {
        snapshotFlow { bounds.keys.toList().associateWith { key -> bounds[key] } }
            .collect { map -> onBoundsState.value(map.values.filterNotNull()) }
    }

    val clockItems = items.filter { it.type == WidgetType.CLOCK }
    val foregroundItems = items.filterNot { it.type == WidgetType.CLOCK }

    // The full-screen cutout sits between the two widget passes: clocks go
    // behind the detected subject, everything else stays in front of it.
    Box(modifier.fillMaxSize()) {
        // The grid only reserves the dock, never the editor sheet: the sheet is
        // an overlay, so opening or closing it cannot move a widget.
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 12.dp)
                .padding(bottom = DOCK_RESERVE)
                .onGloballyPositioned { gridOrigin = it.positionInRoot() },
        ) {
            val cellWidth: Dp = maxWidth / WIDGET_COLUMNS
            val cellHeight: Dp = maxHeight / WIDGET_ROWS

            clockItems.forEach { item ->
                key(item.id) {
                WidgetCell(
                    item = item,
                    others = items,
                    cellWidth = cellWidth,
                    cellHeight = cellHeight,
                    hazeState = hazeState,
                    host = host,
                    palette = palette,
                    accent = accent,
                    visualizer = visualizer,
                    apps = apps,
                    dockPackages = dockPackages,
                    iconPack = iconPack,
                    iconRadius = iconRadius,
                    packPackage = packPackage,
                    editing = editing,
                    selected = selectedId == item.id,
                    onSelect = onSelect,
                    onRemove = onRemove,
                    onChange = onChange,
                    onBounds = { rect -> bounds[item.id] = rect },
                    onDragActive = onDragActive,
                    onOpenSearch = onOpenSearch,
                    onSwipeUp = onSwipeUp,
                    onDoubleTap = onDoubleTap,
                    pageCount = pageCount,
                    currentPage = currentPage,
                    onDrag = onDrag,
                    externalDragId = externalDragId,
                    externalDragOffset = externalDragOffset,
                    externalDragTarget = externalDragTarget,
                    onPageEdge = { direction, col, row, sourcePage ->
                        onPageEdge(item.id, direction, col, row, sourcePage)
                    },
                    gridOrigin = gridOrigin,
                    gridWidthPx = with(density) { maxWidth.toPx() },
                )
                }
            }
        }

        if (depthCutout != null) {
            DepthSubjectImage(
                uri = depthCutout,
                alpha = depthCutoutAlpha,
                modifier = Modifier.fillMaxSize(),
            )
        }

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 12.dp)
                .padding(bottom = DOCK_RESERVE),
        ) {
            val cellWidth: Dp = maxWidth / WIDGET_COLUMNS
            val cellHeight: Dp = maxHeight / WIDGET_ROWS

            foregroundItems.forEach { item ->
                key(item.id) {
                WidgetCell(
                    item = item,
                    others = items,
                    cellWidth = cellWidth,
                    cellHeight = cellHeight,
                    hazeState = hazeState,
                    host = host,
                    palette = palette,
                    accent = accent,
                    visualizer = visualizer,
                    apps = apps,
                    dockPackages = dockPackages,
                    iconPack = iconPack,
                    iconRadius = iconRadius,
                    packPackage = packPackage,
                    editing = editing,
                    selected = selectedId == item.id,
                    onSelect = onSelect,
                    onRemove = onRemove,
                    onChange = onChange,
                    onBounds = { rect -> bounds[item.id] = rect },
                    onDragActive = onDragActive,
                    onOpenSearch = onOpenSearch,
                    onSwipeUp = onSwipeUp,
                    onDoubleTap = onDoubleTap,
                    pageCount = pageCount,
                    currentPage = currentPage,
                    onDrag = onDrag,
                    externalDragId = externalDragId,
                    externalDragOffset = externalDragOffset,
                    externalDragTarget = externalDragTarget,
                    onPageEdge = { direction, col, row, sourcePage ->
                        onPageEdge(item.id, direction, col, row, sourcePage)
                    },
                    gridOrigin = gridOrigin,
                    gridWidthPx = with(density) { maxWidth.toPx() },
                )
                }
            }
        }
    }
}

@Composable
private fun WidgetCell(
    item: WidgetItem,
    others: List<WidgetItem>,
    cellWidth: Dp,
    cellHeight: Dp,
    hazeState: HazeState,
    host: AppWidgetHost,
    palette: List<Int>,
    accent: Color,
    visualizer: VisualizerState,
    apps: List<AppInfo>,
    dockPackages: List<String>,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    editing: Boolean,
    selected: Boolean,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onChange: (WidgetItem) -> Unit,
    onBounds: (Rect) -> Unit,
    onDragActive: (Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onSwipeUp: () -> Unit,
    onDoubleTap: () -> Unit,
    pageCount: Int,
    currentPage: Int,
    onDrag: (String, Float, Float, Int, Int) -> Unit,
    externalDragId: String?,
    externalDragOffset: Offset,
    externalDragTarget: Pair<Int, Int>?,
    onPageEdge: (Int, Int, Int, Int) -> Pair<Int, Int>?,
    gridOrigin: Offset,
    gridWidthPx: Float,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val edgePx = with(density) { 48.dp.toPx() }
    val gap = 6.dp
    val gapPx = with(density) { gap.toPx() }
    var col by remember { mutableIntStateOf(item.column) }
    var row by remember { mutableIntStateOf(item.row) }
    var widthCells by remember { mutableIntStateOf(item.width) }
    var heightCells by remember { mutableIntStateOf(item.height) }
    var moving by remember { mutableStateOf(false) }
    var resizing by remember { mutableStateOf(false) }
    var cellOrigin by remember { mutableStateOf(Offset.Zero) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val pageWidthPx = LocalContext.current.resources.displayMetrics.widthPixels.toFloat()

    // Read fresh each event so the dragging gesture survives the grid growing
    // under it, and so positions stay pinned to the finger.
    val cellPxWidth = rememberUpdatedState(with(density) { cellWidth.toPx() })
    val cellPxHeight = rememberUpdatedState(with(density) { cellHeight.toPx() })
    val gridOriginState = rememberUpdatedState(gridOrigin)
    val othersState = rememberUpdatedState(others)
    val pageCountState = rememberUpdatedState(pageCount)
    val currentPageState = rememberUpdatedState(currentPage)
    val onPageEdgeState = rememberUpdatedState(onPageEdge)

    LaunchedEffect(item.column, item.row, item.width, item.height) {
        col = item.column
        row = item.row
        widthCells = item.width
        heightCells = item.height
    }

    val isExternalGhost = externalDragId == item.id
    val shownCol = if (isExternalGhost) externalDragTarget?.first ?: col else col
    val shownRow = if (isExternalGhost) externalDragTarget?.second ?: row else row
    val shownOffset = if (isExternalGhost) externalDragOffset else dragOffset
    val rendered = item.copy(
        column = shownCol,
        row = shownRow,
        width = widthCells,
        height = heightCells,
    )
    val size = androidx.compose.ui.unit.DpSize(
        cellWidth * widthCells - gap,
        cellHeight * heightCells - gap,
    )

    Box(
        Modifier
            .offset(
                x = cellWidth * shownCol + gap / 2 + (shownOffset.x / density.density).dp,
                y = cellHeight * shownRow + gap / 2 + (shownOffset.y / density.density).dp,
            )
            .size(size)
            .graphicsLayer {
                val lift = if (moving || resizing) 1.035f else 1f
                scaleX = lift
                scaleY = lift
            }
            .zIndex(if (moving || resizing || selected && editing) 2f else 1f)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                cellOrigin = position
                val s = coordinates.size
                onBounds(
                    Rect(
                        position.x.toInt(),
                        position.y.toInt(),
                        (position.x + s.width).toInt(),
                        (position.y + s.height).toInt(),
                    ),
                )
            }
            // The root home gesture skips widget bounds so taps and widget
            // controls stay untouched. A deliberate upward drag still opens
            // the drawer, matching the same gesture on empty home space.
            .pointerInput(item.id, editing) {
                if (editing) return@pointerInput
                var opened = false
                detectVerticalDragGestures(
                    onDragStart = { opened = false },
                    onVerticalDrag = { change, dragAmount ->
                        if (!opened && dragAmount < 0f) {
                            opened = true
                            change.consume()
                            onSwipeUp()
                        }
                    },
                )
            }
            // Separate detector: the drag modifier above consumes its own
            // gestures, so double tap needs its own pointer input pass.
            .pointerInput(item.id, editing, onDoubleTap) {
                if (editing) return@pointerInput
                detectTapGestures(onDoubleTap = { onDoubleTap() })
            },
    ) {
        WidgetContent(
            item = rendered,
            size = size,
            palette = palette,
            hazeState = hazeState,
            host = host,
            apps = apps,
            dockPackages = dockPackages,
            iconPack = iconPack,
            iconRadius = iconRadius,
            packPackage = packPackage,
            selected = editing && selected,
            accent = accent,
            visualizer = visualizer,
            onOpenSearch = onOpenSearch,
        )

        if (editing && selected) {
            // Paper clocks have no glass frame, so give every selected widget
            // the same quiet outline while editing. Search bars stay slim, so
            // outline the actual bar rather than the whole tall grid cell.
            val outlineShape = if (item.type == WidgetType.SEARCH) {
                if (item.shape == WidgetShape.PILL) {
                    RoundedCornerShape(50)
                } else {
                    RoundedCornerShape(iconRadius.dp)
                }
            } else {
                RoundedCornerShape(18.dp)
            }
            Box(
                Modifier
                    .then(
                        if (item.type == WidgetType.SEARCH) {
                            Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .height(SEARCH_BAR_HEIGHT)
                        } else {
                            Modifier.matchParentSize()
                        },
                    )
                    .border(
                        1.25.dp,
                        Color.White.copy(alpha = 0.62f),
                        outlineShape,
                    ),
            )
        }

        if (editing) {
            // Transparent input surface above the content: widgets stay fully
            // visible but their own buttons cannot steal the edit gestures.
            Box(
                Modifier
                    .matchParentSize()
                    // Keyed on the widget alone: the grid resizes mid-drag when
                    // the editor sheet steps aside, and a key that included the
                    // cell size would cancel the gesture.
                    .pointerInput(item.id) {
                        var grabX = 0f
                        var grabY = 0f
                        var edgeDirection = 0
                        var edgeTriggered = false
                        var edgeJob: Job? = null
                        // The gesture stays on the source cell; correct pointer
                        // reads by the number of whole screens it has shifted.
                        val startPage = currentPageState.value
                        var dragPage = startPage
                        var pageShiftPx = 0f
                        detectDragGestures(
                            onDragStart = { offset ->
                                grabX = offset.x
                                grabY = offset.y
                                dragOffset = Offset.Zero
                                moving = true
                                edgeDirection = 0
                                edgeTriggered = false
                                edgeJob?.cancel()
                                // Collapse the editor sheet and leave it away so
                                // the widget can reach and stay in the lower rows.
                                onDragActive(true)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (resizing) return@detectDragGestures
                                val cellW = cellPxWidth.value
                                val cellH = cellPxHeight.value
                                if (cellW <= 0f || cellH <= 0f) return@detectDragGestures
                                // Absolute pointer position: the widget stays
                                // under the finger even while cells grow.
                                val pointerX = cellOrigin.x + change.position.x - pageShiftPx
                                val pointerY = cellOrigin.y + change.position.y
                                val origin = gridOriginState.value
                                // Grid-relative pointer: the parent slides a
                                // screen width on page change, which would flip
                                // a root-space edge test back to the old page.
                                val gridX = pointerX - origin.x
                                val gridY = pointerY - origin.y
                                val left = gridX - grabX
                                val top = gridY - grabY
                                val nextCol = (left / cellW).roundToInt()
                                    .coerceIn(0, WIDGET_COLUMNS - widthCells)
                                val nextRow = (top / cellH).roundToInt()
                                    .coerceIn(0, WIDGET_ROWS - heightCells)
                                dragOffset = Offset(
                                    left - (cellW * col + gapPx / 2f),
                                    top - (cellH * row + gapPx / 2f),
                                )
                                onDrag(item.id, dragOffset.x, dragOffset.y, nextCol, nextRow)
                                // Collision-check the size the widget has *now*,
                                // not the size it was first created with. A
                                // visualizer resized to one row must be able to
                                // occupy the last row.
                                val candidate = rendered.copy(column = nextCol, row = nextRow)
                                if (fits(candidate, othersState.value)) {
                                    col = nextCol
                                    row = nextRow
                                }

                                // Hold the widget at an edge for a beat to carry
                                // it to the next page without dropping it.
                                val page = dragPage
                                val pages = pageCountState.value
                                val edge = when {
                                    pages > 1 && gridX < edgePx && page > 0 -> -1
                                    pages > 1 && gridX > gridWidthPx - edgePx && page < pages - 1 -> 1
                                    else -> 0
                                }
                                if (edge != edgeDirection) {
                                    edgeJob?.cancel()
                                    edgeDirection = edge
                                    edgeTriggered = false
                                    if (edge != 0) {
                                        edgeJob = scope.launch {
                                            delay(EDGE_PAGE_DWELL_MS)
                                            if (edgeTriggered || edgeDirection != edge) return@launch
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            edgeTriggered = true
                                            val placed = onPageEdgeState.value(
                                                edge,
                                                col,
                                                row,
                                                dragPage,
                                            )
                                            if (placed != null) {
                                                col = placed.first
                                                row = placed.second
                                                dragPage += edge
                                                pageShiftPx = (dragPage - startPage) * pageWidthPx
                                                dragOffset = Offset(
                                                    gridX - grabX - (cellW * col + gapPx / 2f),
                                                    gridY - grabY - (cellH * row + gapPx / 2f),
                                                )
                                                onDrag(
                                                    item.id,
                                                    dragOffset.x,
                                                    dragOffset.y,
                                                    placed.first,
                                                    placed.second,
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            onDragEnd = {
                                edgeJob?.cancel()
                                moving = false
                                dragOffset = Offset.Zero
                                onDragActive(false)
                                // Persist the live size too, so a resize made in
                                // this edit session survives the move. Drop on
                                // the latest pointer-derived cell, not the one
                                // from the page-switch moment.
                                val candidate = rendered.copy(column = col, row = row)
                                if (fits(candidate, others)) {
                                    onChange(candidate)
                                } else {
                                    col = item.column
                                    row = item.row
                                }
                            },
                            onDragCancel = {
                                edgeJob?.cancel()
                                moving = false
                                dragOffset = Offset.Zero
                                onDragActive(false)
                                col = item.column
                                row = item.row
                            },
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onSelect(item.id) },
                    ),
            )

            if (selected) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-5).dp)
                        .zIndex(3f)
                        .size(24.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .clickable { onRemove(item.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = stringResource(R.string.widget_delete), color = Color.White, fontSize = 15.sp)
                }

                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 5.dp, y = 5.dp)
                        .zIndex(3f)
                        .size(28.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .pointerInput(item.id, cellWidth, cellHeight, others) {
                            val cellPxWidth = with(density) { cellWidth.toPx() }
                            val cellPxHeight = with(density) { cellHeight.toPx() }
                            var startWidth = 0
                            var startHeight = 0
                            var totalX = 0f
                            var totalY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    startWidth = widthCells
                                    startHeight = heightCells
                                    totalX = 0f
                                    totalY = 0f
                                    resizing = true
                                    onDragActive(true)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    totalX += amount.x
                                    totalY += amount.y
                                    val nextWidth = (
                                        startWidth + (totalX / cellPxWidth).roundToInt()
                                        ).coerceIn(
                                        item.type.minWidth,
                                        WIDGET_COLUMNS - col,
                                    )
                                    val nextHeight = (
                                        startHeight + (totalY / cellPxHeight).roundToInt()
                                        ).coerceIn(item.type.minHeight, item.type.maxHeight)
                                    // Resize stops at the first occupied cell instead
                                    // of growing through a neighbour.
                                    val candidate = item.copy(
                                        column = col,
                                        row = row,
                                        width = nextWidth,
                                        height = nextHeight,
                                    ).clamped()
                                    if (fits(candidate, others)) {
                                        widthCells = candidate.width
                                        heightCells = candidate.height
                                    }
                                },
                                onDragEnd = {
                                    resizing = false
                                    onDragActive(false)
                                    val candidate = rendered.copy(
                                        width = widthCells,
                                        height = heightCells,
                                    ).clamped()
                                    if (fits(candidate, others)) {
                                        onChange(candidate)
                                    } else {
                                        widthCells = item.width
                                        heightCells = item.height
                                    }
                                },
                                onDragCancel = {
                                    resizing = false
                                    onDragActive(false)
                                    widthCells = item.width
                                    heightCells = item.height
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_widget_resize),
                        contentDescription = stringResource(R.string.widget_shape),
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF0F172A)),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}
