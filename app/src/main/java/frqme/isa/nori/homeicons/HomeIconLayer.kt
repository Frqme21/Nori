package frqme.isa.nori.homeicons

import android.graphics.Rect
import android.os.SystemClock
import android.graphics.Color as AndroidColor
import android.view.ViewConfiguration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.material3.Text
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import frqme.isa.nori.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.drawer.launchApp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import frqme.isa.nori.folders.FolderPreview
import frqme.isa.nori.settings.IconPackStyle
import frqme.isa.nori.ui.press.pressScale
import frqme.isa.nori.ui.widgets.DOCK_RESERVE

private const val DRAG_ACTIVATE_MS = 240L
private const val MENU_SHOW_MS = 500L
private const val EDGE_PAGE_DWELL_MS = 650L


private fun sampleBackgroundColor(icon: androidx.compose.ui.graphics.ImageBitmap): Color {
    return try {
        val bmp = icon.asAndroidBitmap()
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0) return Color(0xFF1E2230)
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0
        fun addPixel(px: Int) {
            val a = AndroidColor.alpha(px)
            if (a > 30) {
                r += AndroidColor.red(px)
                g += AndroidColor.green(px)
                b += AndroidColor.blue(px)
                n++
            }
        }
        val stepX = (w / 10).coerceAtLeast(1)
        val stepY = (h / 10).coerceAtLeast(1)
        var x = 0
        while (x < w) {
            addPixel(bmp.getPixel(x, 0))
            addPixel(bmp.getPixel(x, h - 1))
            x += stepX
        }
        var y = 0
        while (y < h) {
            addPixel(bmp.getPixel(0, y))
            addPixel(bmp.getPixel(w - 1, y))
            y += stepY
        }
        if (n == 0) Color(0xFF1E2230) else Color(
            red = (r / n).toInt() / 255f,
            green = (g / n).toInt() / 255f,
            blue = (b / n).toInt() / 255f,
            alpha = 1f
        )
    } catch (_: Throwable) {
        Color(0xFF1E2230)
    }
}

@Composable
fun HomeIconLayer(
    items: List<HomeIconItem>,
    apps: List<AppInfo>,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    iconSizeDp: Float = 48f,
    enabled: Boolean,
    hazeState: HazeState? = null,
    modifier: Modifier = Modifier,
    onBounds: (List<Rect>) -> Unit = {},
    onDragActive: (Boolean) -> Unit = {},
    onRemove: (String) -> Unit = {},
    onResize: (String, Int, Int) -> Unit = { _, _, _ -> },
    onDrag: (String, Float, Float, Int, Int) -> Unit = { _, _, _, _, _ -> },
    onMoveEnd: (String, Int, Int) -> Unit = { _, _, _ -> },
    onOpenFolder: (String, Rect) -> Unit = { _, _ -> },
    blockedCells: Set<Pair<Int, Int>> = emptySet(),
    /** Draw the drop grid even on pages that do not own the active drag. */
    showGrid: Boolean = false,
    /** Ghost state owned by another page while a drag crosses over. */
    externalDragId: String? = null,
    externalDragOffset: Offset = Offset.Zero,
    externalDragTarget: Pair<Int, Int>? = null,
    /** Page switching during a drag. Defaults keep preview surfaces static. */
    pageCount: Int = 1,
    currentPage: Int = 0,
    /** direction, col, row, and the page the gesture currently lives on. */
    onPageEdge: (String, Int, Int, Int, Int) -> Pair<Int, Int>? = { _, _, _, _, _ -> null },
) {
    if (!enabled) return
    val context = LocalContext.current
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val onBoundsState = rememberUpdatedState(onBounds)
    LaunchedEffect(Unit) {
        snapshotFlow { bounds.keys.toList().associateWith { key -> bounds[key] } }
            .collect { map -> onBoundsState.value(map.values.filterNotNull()) }
    }

    var resizingId by remember { mutableStateOf<String?>(null) }
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val density = LocalDensity.current
    var gridOrigin by remember { mutableStateOf(Offset.Zero) }
    val onDragActiveState = rememberUpdatedState(onDragActive)
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .padding(bottom = DOCK_RESERVE)
            .onGloballyPositioned { gridOrigin = it.positionInRoot() },
    ) {
        val cellWidth: Dp = maxWidth / HOME_ICON_COLUMNS
        val cellHeight: Dp = maxHeight / HOME_ICON_ROWS
        val cellPxW = with(density) { cellWidth.toPx() }
        val cellPxH = with(density) { cellHeight.toPx() }
        items.forEach { item ->
            key(item.id) {
            val app = apps.firstOrNull { it.packageName == item.packageName }
            val sizeW = cellWidth * item.width
            val sizeH = cellHeight * item.height
            var showMenu by remember(item.id) { mutableStateOf(false) }
            var cellOrigin by remember(item.id) { mutableStateOf(Offset.Zero) }
            val dragDpX = when {
                dragId == item.id -> (dragOffset.x / density.density).dp
                externalDragId == item.id -> (externalDragOffset.x / density.density).dp
                else -> 0.dp
            }
            val dragDpY = when {
                dragId == item.id -> (dragOffset.y / density.density).dp
                externalDragId == item.id -> (externalDragOffset.y / density.density).dp
                else -> 0.dp
            }
            Box(
                Modifier
                    .offset(
                        x = cellWidth * item.column + dragDpX,
                        y = cellHeight * item.row + dragDpY,
                    )
                    .size(sizeW, sizeH)
                    .zIndex(if (dragId == item.id) 2f else 1f)
                    .onGloballyPositioned { coordinates ->
                        val pos = coordinates.positionInRoot()
                        val s = coordinates.size
                        cellOrigin = pos
                        bounds[item.id] = Rect(
                            pos.x.toInt(),
                            pos.y.toInt(),
                            (pos.x + s.width).toInt(),
                            (pos.y + s.height).toInt(),
                        )
                    }
                    // Gesture lives on the unscaled cell: pressScale and the
                    // drag translation must not warp the pointer coordinates.
                    .iconDragGesture(
                        item = item,
                        cellPxW = cellPxW,
                        cellPxH = cellPxH,
                        gridOrigin = { gridOrigin },
                        cellOrigin = { cellOrigin },
                        resizing = { resizingId != null },
                        onResizeHandled = { resizingId = null },
                        onMenu = { showMenu = it },
                        onDragStart = {
                            dragId = item.id
                            dragOffset = Offset.Zero
                            dragTarget = item.column to item.row
                            onDragActiveState.value(true)
                        },
                        onDrag = { dx, dy, col, row ->
                            dragOffset = Offset(dx, dy)
                            dragTarget = col to row
                            onDrag(item.id, dx, dy, col, row)
                        },
                        onDragEnd = { col, row ->
                            dragId = null
                            dragOffset = Offset.Zero
                            dragTarget = null
                            onDragActiveState.value(false)
                            onMoveEnd(item.id, col, row)
                        },
                        onTap = {
                            if (item.isFolder) {
                                onOpenFolder(item.id, bounds[item.id] ?: Rect(0, 0, 0, 0))
                            } else if (app != null) {
                                launchApp(context, app)
                            }
                        },
                        pageCount = pageCount,
                        currentPage = currentPage,
                        gridWidthPx = with(density) { maxWidth.toPx() },
                        pageWidthPx = context.resources.displayMetrics.widthPixels.toFloat(),
                        edgePx = with(density) { 48.dp.toPx() },
                        onPageEdge = { direction, col, row, sourcePage ->
                            onPageEdge(item.id, direction, col, row, sourcePage)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (showMenu && app != null) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showMenu = false },
                            ),
                    )
                }
                val isExpanded = item.width > 1 || item.height > 1
                if (item.isFolder) {
                    val folderIconsBmps = item.folderPackages.mapNotNull { pkg ->
                        apps.firstOrNull { it.packageName == pkg }?.displayIcon(iconPack, packPackage)
                    }.take(4)
                    val folderShape = RoundedCornerShape(iconRadius.dp)
                    val folderMod = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .pressScale()
                        .clip(folderShape)
                        .then(
                            if (hazeState != null) Modifier.hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = Color.Transparent,
                                    tint = HazeTint(Color(0xFF1A1D2B).copy(alpha = 0.55f)),
                                    blurRadius = 14.dp,
                                    noiseFactor = 0f,
                                ),
                            ) else Modifier.background(Color(0xFF2A2E3F).copy(alpha = 0.85f))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.22f), folderShape)
                        .padding(if (!isExpanded) 8.dp else 10.dp)
                    Box(folderMod, contentAlignment = Alignment.Center) {
                        FolderPreview(
                            icons = folderIconsBmps,
                            iconCorner = iconRadius,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else if (app == null) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(RoundedCornerShape(iconRadius.dp))
                            .background(Color(0xFF1E2230))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(iconRadius.dp)),
                    )
                } else {
                    val iconBmp = app.displayIcon(iconPack, packPackage)
                    if (!isExpanded) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .pressScale()
                                .clip(RoundedCornerShape(iconRadius.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = iconBmp,
                                contentDescription = app.label,
                                modifier = Modifier.size(iconSizeDp.dp).clip(RoundedCornerShape(iconRadius.dp)),
                            )
                        }
                    } else {
                        val bg = remember(iconBmp) { sampleBackgroundColor(iconBmp) }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .pressScale()
                                .clip(RoundedCornerShape(iconRadius.dp))
                                .background(bg)
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(iconRadius.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(bitmap = iconBmp, contentDescription = app.label, modifier = Modifier.size(iconSizeDp.dp))
                        }
                    }
                }
                if (showMenu && (app != null || item.isFolder) && resizingId != item.id) {
                    val isTopRow = item.row == 0
                    Column(
                        Modifier
                            .align(if (isTopRow) Alignment.BottomCenter else Alignment.TopCenter)
                            .offset(y = if (isTopRow) 40.dp else (-40).dp)
                            .clip(RoundedCornerShape(10.dp))
                            .then(
                                if (hazeState != null) Modifier.hazeEffect(
                                    state = hazeState,
                                    style = HazeStyle(
                                        backgroundColor = Color.Transparent,
                                        tint = HazeTint(Color(0xFF1A1D2B).copy(alpha = 0.45f)),
                                        blurRadius = 16.dp,
                                        noiseFactor = 0f,
                                    ),
                                ) else Modifier.background(Color(0xFF1A1D2B))
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                            .padding(4.dp),
                    ) {
                        Box(
                            Modifier
                                .clickable {
                                    showMenu = false
                                    onRemove(item.id)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) { Text(stringResource(R.string.widget_remove), color = Color.White, fontSize = 11.sp) }
                        Box(
                            Modifier
                                .clickable {
                                    showMenu = false
                                    resizingId = item.id
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) { Text(stringResource(R.string.widget_shape), color = Color.White, fontSize = 11.sp) }
                    }
                }
                if (resizingId == item.id) {
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 6.dp, y = 6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.9f))
                            .pointerInput(item.id) {
                                var startW = item.width
                                var startH = item.height
                                var totalX = 0f
                                var totalY = 0f
                                detectDragGestures(
                                    onDragStart = {
                                        startW = item.width
                                        startH = item.height
                                        totalX = 0f
                                        totalY = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        totalX += amount.x
                                        totalY += amount.y
                                        val nextW = (startW + (totalX / cellPxW).roundToInt())
                                            .coerceIn(1, HOME_ICON_MAX_SPAN)
                                            .coerceAtMost(HOME_ICON_COLUMNS - item.column)
                                        val nextH = (startH + (totalY / cellPxH).roundToInt())
                                            .coerceIn(1, HOME_ICON_MAX_SPAN)
                                            .coerceAtMost(HOME_ICON_ROWS - item.row)
                                        onResize(item.id, nextW, nextH)
                                    },
                                    onDragEnd = { resizingId = null },
                                    onDragCancel = { resizingId = null },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_widget_resize),
                            contentDescription = stringResource(R.string.widget_shape),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            }
        }

        // Drop hints: white cells are free (including 1x1 folder merges),
        // red cells are blocked. The bright cell is the pending snap target.
        if (dragId != null || showGrid) {
            val dragged = items.firstOrNull { it.id == dragId }
                ?: items.firstOrNull { it.id == externalDragId }
                ?: items.firstOrNull()
            val activeDragTarget = if (dragId != null) dragTarget else externalDragTarget
            if (dragged != null) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .zIndex(1.5f),
                ) {
                    val cw = cellWidth.toPx()
                    val ch = cellHeight.toPx()
                    val others = items.filter { it.id != dragged.id }
                    for (row in 0 until HOME_ICON_ROWS) {
                        for (col in 0 until HOME_ICON_COLUMNS) {
                            val topLeft = Offset(col * cw, row * ch)
                            val cellSize = Size(cw, ch)
                            val candidate = dragged.copy(column = col, row = row)
                            val coveredByWidget = (0 until candidate.width).any { dx ->
                                (0 until candidate.height).any { dy ->
                                    (candidate.column + dx) to (candidate.row + dy) in blockedCells
                                }
                            }
                            val hits = others.filter { overlaps(candidate, it) }
                            // A 1x1 icon can be dropped onto another 1x1 icon
                            // to make a folder, so those cells are valid too.
                            val canDrop = !coveredByWidget && if (
                                candidate.width == 1 && candidate.height == 1
                            ) {
                                hits.isEmpty() ||
                                    (hits.size == 1 && hits[0].width == 1 && hits[0].height == 1)
                            } else {
                                hits.isEmpty()
                            }
                            drawRect(
                                color = if (canDrop) Color.White.copy(alpha = 0.05f)
                                else Color.Red.copy(alpha = 0.18f),
                                topLeft = topLeft,
                                size = cellSize,
                            )
                            drawRect(
                                color = if (canDrop) Color.White.copy(alpha = 0.30f)
                                else Color.Red.copy(alpha = 0.75f),
                                topLeft = topLeft,
                                size = cellSize,
                                style = Stroke(width = if (canDrop) 1f else 1.5f),
                            )
                            if (activeDragTarget?.first == col && activeDragTarget?.second == row) {
                                val targetColor = if (canDrop) Color.White else Color.Red
                                drawRect(
                                    color = targetColor.copy(alpha = 0.16f),
                                    topLeft = topLeft,
                                    size = cellSize,
                                )
                                drawRect(
                                    color = targetColor,
                                    topLeft = topLeft,
                                    size = cellSize,
                                    style = Stroke(width = 2.5f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared drag gesture for home icons.
 *
 * The gesture is attached to the outer, unscaled cell. The icon follows the
 * finger through a continuous translation, while the target cell is computed
 * from the absolute pointer position in grid space. Press feedback and the
 * drag translation therefore cannot warp the coordinates and make the icon
 * jump or lag.
 */
@Composable
private fun Modifier.iconDragGesture(
    item: HomeIconItem,
    cellPxW: Float,
    cellPxH: Float,
    gridOrigin: () -> Offset,
    cellOrigin: () -> Offset,
    resizing: () -> Boolean,
    onResizeHandled: () -> Unit,
    onMenu: (Boolean) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float, Float, Int, Int) -> Unit,
    onDragEnd: (Int, Int) -> Unit,
    onTap: () -> Unit,
    pageCount: Int,
    currentPage: Int,
    gridWidthPx: Float,
    pageWidthPx: Float,
    edgePx: Float,
    /** direction, col, row, and the page the gesture currently lives on. */
    onPageEdge: (Int, Int, Int, Int) -> Pair<Int, Int>?,
): Modifier {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val touchSlop = remember(context) {
        ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    }

    // Keyed on the id only; the cell translates mid-drag, so a key that
    // included its position would cancel the gesture on every recomposition.
    val itemState = rememberUpdatedState(item)
    val cellWState = rememberUpdatedState(cellPxW)
    val cellHState = rememberUpdatedState(cellPxH)
    val gridOriginState = rememberUpdatedState(gridOrigin)
    val cellOriginState = rememberUpdatedState(cellOrigin)
    val resizingState = rememberUpdatedState(resizing)
    val onResizeHandledState = rememberUpdatedState(onResizeHandled)
    val onMenuState = rememberUpdatedState(onMenu)
    val onDragStartState = rememberUpdatedState(onDragStart)
    val onDragState = rememberUpdatedState(onDrag)
    val onDragEndState = rememberUpdatedState(onDragEnd)
    val onTapState = rememberUpdatedState(onTap)
    val pageCountState = rememberUpdatedState(pageCount)
    val currentPageState = rememberUpdatedState(currentPage)
    val onPageEdgeState = rememberUpdatedState(onPageEdge)

    return pointerInput(item.id) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitFirstDown(requireUnconsumed = false)

                // A resize handle owns this gesture. Just wait for the up.
                if (resizingState.value()) {
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                    } while (true)
                    onResizeHandledState.value()
                    continue
                }

                var menuShown = false
                var didMove = false
                var swiped = false
                var lastX = down.position.x
                var lastY = down.position.y
                var grabX = lastX
                var grabY = lastY
                val downTime = SystemClock.uptimeMillis()
                // Frozen at drag start: the icon stays at this cell until drop.
                val startItem = itemState.value
                var baseLeft = cellWState.value * startItem.column
                var baseTop = cellHState.value * startItem.row
                var currentCol = startItem.column
                var currentRow = startItem.row
                var edgeDirection = 0
                var edgeTriggered = false
                var edgeJob: Job? = null
                // The gesture stays attached to the original cell, but after a
                // page switch that cell is shifted by whole screens. Track the
                // logical page and correct pointer coordinates by that shift.
                val startPage = currentPageState.value
                var dragPage = startPage
                var pageShiftPx = 0f

                val menuJob = scope.launch {
                    delay(MENU_SHOW_MS)
                    if (!didMove && !swiped && !resizingState.value()) {
                        onMenuState.value(true)
                        menuShown = true
                    }
                }

                try {
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastX = change.position.x
                        lastY = change.position.y
                        if (!didMove) {
                            val dx = change.position.x - down.position.x
                            val dy = change.position.y - down.position.y
                            if (dx * dx + dy * dy > touchSlop * touchSlop) {
                                if (SystemClock.uptimeMillis() - downTime >= DRAG_ACTIVATE_MS &&
                                    !resizingState.value()
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onMenuState.value(false)
                                    // Grab from the finger's current spot so the
                                    // icon never snaps when the drag begins.
                                    grabX = change.position.x
                                    grabY = change.position.y
                                    didMove = true
                                    onDragStartState.value()
                                } else {
                                    // A quick swipe is neither a menu press nor a tap.
                                    swiped = true
                                    menuJob.cancel()
                                }
                            }
                        }
                        if (didMove) {
                            change.consume()
                            val cellW = cellWState.value
                            val cellH = cellHState.value
                            if (cellW > 0f && cellH > 0f) {
                                // Absolute pointer in grid space. cellOrigin
                                // follows the translation, so adding the local
                                // pointer cancels it out and there is no lag.
                                val pointerX = cellOriginState.value().x +
                                    change.position.x - gridOriginState.value().x - pageShiftPx
                                val pointerY = cellOriginState.value().y +
                                    change.position.y - gridOriginState.value().y
                                val dragX = pointerX - baseLeft - grabX
                                val dragY = pointerY - baseTop - grabY
                                val nextCol = ((baseLeft + dragX) / cellW).roundToInt()
                                    .coerceIn(0, HOME_ICON_COLUMNS - startItem.width)
                                val nextRow = ((baseTop + dragY) / cellH).roundToInt()
                                    .coerceIn(0, HOME_ICON_ROWS - startItem.height)
                                onDragState.value(dragX, dragY, nextCol, nextRow)
                                currentCol = nextCol
                                currentRow = nextRow

                                // Use grid-relative coordinates: the parent
                                // slides a whole screen width on page change,
                                // so a root-space edge test flips direction
                                // immediately and snaps straight back.
                                val page = dragPage
                                val pages = pageCountState.value
                                val edge = when {
                                    pages > 1 && pointerX < edgePx && page > 0 -> -1
                                    pages > 1 && pointerX > gridWidthPx - edgePx && page < pages - 1 -> 1
                                    else -> 0
                                }
                                if (edge != edgeDirection) {
                                    edgeJob?.cancel()
                                    edgeDirection = edge
                                    edgeTriggered = false
                                    if (edge != 0) {
                                        edgeJob = scope.launch {
                                            delay(EDGE_PAGE_DWELL_MS)
                                            if (!didMove || edgeTriggered || edgeDirection != edge) return@launch
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            edgeTriggered = true
                                            val placed = onPageEdgeState.value(
                                                edge,
                                                currentCol,
                                                currentRow,
                                                dragPage,
                                            )
                                            if (placed != null) {
                                                currentCol = placed.first
                                                currentRow = placed.second
                                                dragPage += edge
                                                // The source cell slides by whole
                                                // screens as pages change. Correct
                                                // future pointer reads so the ghost
                                                // keeps following the finger.
                                                pageShiftPx = (dragPage - startPage) * pageWidthPx
                                                val cw = cellWState.value
                                                val ch = cellHState.value
                                                baseLeft = cw * placed.first
                                                baseTop = ch * placed.second
                                                onDragState.value(
                                                    pointerX - baseLeft - grabX,
                                                    pointerY - baseTop - grabY,
                                                    placed.first,
                                                    placed.second,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (!change.pressed) break
                    } while (true)
                } finally {
                    menuJob.cancel()
                    edgeJob?.cancel()
                    if (didMove) {
                        // Drop on the latest pointer-derived cell, not the
                        // cell from the moment the page switch happened.
                        onDragEndState.value(currentCol, currentRow)
                    }
                }

                if (!menuShown && !didMove && !swiped && !resizingState.value()) {
                    onTapState.value()
                }
            }
        }
    }
}
