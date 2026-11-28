package frqme.isa.nori.ui.widgets

import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.audio.VisualizerState
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.settings.IconPackStyle
import kotlin.math.roundToInt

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
    modifier: Modifier = Modifier,
) {
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val onBoundsState = rememberUpdatedState(onBounds)
    LaunchedEffect(Unit) {
        snapshotFlow { bounds.keys.toList().associateWith { key -> bounds[key] } }
            .collect { map -> onBoundsState.value(map.values.filterNotNull()) }
    }

    // The grid footprint never changes between normal and edit mode: the
    // editor sheet lives in the space already reserved at the bottom, so
    // closing it cannot make the widgets grow.
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .padding(bottom = 340.dp),
    ) {
        val cellWidth: Dp = maxWidth / WIDGET_COLUMNS
        val cellHeight: Dp = maxHeight / WIDGET_ROWS

        items.forEach { item ->
            WidgetCell(
                item = item,
                others = items,
                cellWidth = cellWidth,
                cellHeight = cellHeight,
                hazeState = hazeState,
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
            )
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
) {
    val density = LocalDensity.current
    val gap = 6.dp
    var col by remember { mutableIntStateOf(item.column) }
    var row by remember { mutableIntStateOf(item.row) }
    var widthCells by remember { mutableIntStateOf(item.width) }
    var heightCells by remember { mutableIntStateOf(item.height) }
    var moving by remember { mutableStateOf(false) }
    var resizing by remember { mutableStateOf(false) }

    LaunchedEffect(item.column, item.row, item.width, item.height) {
        col = item.column
        row = item.row
        widthCells = item.width
        heightCells = item.height
    }

    val rendered = item.copy(column = col, row = row, width = widthCells, height = heightCells)
    val size = androidx.compose.ui.unit.DpSize(
        cellWidth * widthCells - gap,
        cellHeight * heightCells - gap,
    )

    Box(
        Modifier
            .offset(
                x = cellWidth * col + gap / 2,
                y = cellHeight * row + gap / 2,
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
                val s = coordinates.size
                onBounds(
                    Rect(
                        position.x.toInt(),
                        position.y.toInt(),
                        (position.x + s.width).toInt(),
                        (position.y + s.height).toInt(),
                    ),
                )
            },
    ) {
        WidgetContent(
            item = rendered,
            size = size,
            palette = palette,
            hazeState = hazeState,
            apps = apps,
            dockPackages = dockPackages,
            iconPack = iconPack,
            iconRadius = iconRadius,
            packPackage = packPackage,
            selected = editing && selected,
            accent = accent,
            visualizer = visualizer,
        )

        if (editing && selected) {
            // Paper clocks have no glass frame, so give every selected widget
            // the same quiet outline while editing.
            Box(
                Modifier
                    .matchParentSize()
                    .border(
                        1.25.dp,
                        Color.White.copy(alpha = 0.62f),
                        RoundedCornerShape(18.dp),
                    ),
            )
        }

        if (editing) {
            // Transparent input surface above the content: widgets stay fully
            // visible but their own buttons cannot steal the edit gestures.
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(item.id, cellWidth, cellHeight, others) {
                        val cellPxWidth = with(density) { cellWidth.toPx() }
                        val cellPxHeight = with(density) { cellHeight.toPx() }
                        var startCol = 0
                        var startRow = 0
                        var totalX = 0f
                        var totalY = 0f
                        detectDragGestures(
                            onDragStart = {
                                startCol = col
                                startRow = row
                                totalX = 0f
                                totalY = 0f
                                moving = true
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                if (!resizing) {
                                    totalX += amount.x
                                    totalY += amount.y
                                    val nextCol = (
                                        startCol + (totalX / cellPxWidth).roundToInt()
                                        ).coerceIn(0, WIDGET_COLUMNS - widthCells)
                                    val nextRow = (
                                        startRow + (totalY / cellPxHeight).roundToInt()
                                        ).coerceIn(0, WIDGET_ROWS - heightCells)
                                    // Only cross into a cell that is actually free,
                                    // so widgets never visually sit on top of each other.
                                    if (fits(item.copy(column = nextCol, row = nextRow), others)) {
                                        col = nextCol
                                        row = nextRow
                                    }
                                }
                            },
                            onDragEnd = {
                                moving = false
                                val candidate = item.copy(column = col, row = row)
                                if (fits(candidate, others)) {
                                    onChange(candidate)
                                } else {
                                    col = item.column
                                    row = item.row
                                }
                            },
                            onDragCancel = {
                                moving = false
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
                    Text(text = "−", color = Color.White, fontSize = 15.sp)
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
                                        ).coerceIn(item.type.minHeight, MAX_WIDGET_HEIGHT)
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
                                    val candidate = item.copy(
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
                                    widthCells = item.width
                                    heightCells = item.height
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_widget_resize),
                        contentDescription = "Resize widget",
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF0F172A)),
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}
