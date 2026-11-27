package frqme.isa.nori.homeicons

import android.graphics.Bitmap
import android.graphics.Rect
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import frqme.isa.nori.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.drawer.launchApp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import frqme.isa.nori.settings.IconPackStyle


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
    onRemove: (String) -> Unit = {},
    onResize: (String, Int, Int) -> Unit = { _, _, _ -> },
    onMove: (String, Int, Int) -> Unit = { _, _, _ -> },
    onUpdateFolder: (String, String, List<String>) -> Unit = { _, _, _ -> },
) {
    if (!enabled) return
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    val onBoundsState = rememberUpdatedState(onBounds)
    LaunchedEffect(Unit) {
        snapshotFlow { bounds.keys.toList().associateWith { key -> bounds[key] } }
            .collect { map -> onBoundsState.value(map.values.filterNotNull()) }
    }

    var resizingId by remember { mutableStateOf<String?>(null) }
    var movingId by remember { mutableStateOf<String?>(null) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .padding(bottom = 340.dp),
    ) {
        val cellWidth: Dp = maxWidth / HOME_ICON_COLUMNS
        val cellHeight: Dp = maxHeight / HOME_ICON_ROWS
        val cellPxW = with(density) { cellWidth.toPx() }
        val cellPxH = with(density) { cellHeight.toPx() }
        items.forEach { item ->
            val app = apps.firstOrNull { it.packageName == item.packageName }
            val sizeW = cellWidth * item.width
            val sizeH = cellHeight * item.height
            var showMenu by remember(item.id) { mutableStateOf(false) }
            Box(
                Modifier
                    .offset(
                        x = cellWidth * item.column,
                        y = cellHeight * item.row,
                    )
                    .size(sizeW, sizeH)
                    .onGloballyPositioned { coordinates ->
                        val pos = coordinates.positionInRoot()
                        val s = coordinates.size
                        bounds[item.id] = Rect(
                            pos.x.toInt(),
                            pos.y.toInt(),
                            (pos.x + s.width).toInt(),
                            (pos.y + s.height).toInt(),
                        )
                    },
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
                    // Folder tile rendering (bento)
                    val folderIconsBmps = item.folderPackages.mapNotNull { pkg ->
                        apps.firstOrNull { it.packageName == pkg }?.displayIcon(iconPack, packPackage)
                    }.take(4)
                    if (!isExpanded) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .clip(RoundedCornerShape(iconRadius.dp))
                                .background(Color(0xFF2A2E3F).copy(alpha = 0.85f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(iconRadius.dp))
                                .padding(6.dp)
                                .pointerInput(item.id, resizingId) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            if (resizingId != null) {
                                                do {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) break
                                                } while (true)
                                                resizingId = null
                                                continue
                                            }
                                            var menuShown = false
                                            var didMove = false
                                            var startCol = item.column
                                            var startRow = item.row
                                            var totalX = 0f
                                            var totalY = 0f
                                            val menuJob = scope.launch {
                                                delay(400L)
                                                if (!didMove && resizingId == null) {
                                                    showMenu = true
                                                    menuShown = true
                                                }
                                            }
                                            val moveJob = scope.launch {
                                                delay(900L)
                                                if (down.pressed && resizingId == null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showMenu = false
                                                    movingId = item.id
                                                    didMove = true
                                                    startCol = item.column
                                                    startRow = item.row
                                                    totalX = 0f
                                                    totalY = 0f
                                                }
                                            }
                                            try {
                                                do {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (didMove) {
                                                        ch.consume()
                                                        totalX += (ch.position.x - ch.previousPosition.x)
                                                        totalY += (ch.position.y - ch.previousPosition.y)
                                                        val newCol = (startCol + (totalX / cellPxW).roundToInt()).coerceIn(0, HOME_ICON_COLUMNS - item.width)
                                                        val newRow = (startRow + (totalY / cellPxH).roundToInt()).coerceIn(0, HOME_ICON_ROWS - item.height)
                                                        onMove(item.id, newCol, newRow)
                                                    }
                                                    if (!ch.pressed) break
                                                } while (true)
                                            } finally {
                                                menuJob.cancel()
                                                moveJob.cancel()
                                                if (didMove) movingId = null
                                            }
                                            if (!menuShown && !didMove && movingId != item.id && resizingId == null) {
                                                openFolderId = item.id
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row {
                                    for (i in 0 until 2) {
                                        val bmp = folderIconsBmps.getOrNull(i)
                                        Box(Modifier.size(14.dp).padding(1.dp), contentAlignment = Alignment.Center) {
                                            if (bmp != null) Image(bitmap = bmp, contentDescription = null, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(3.dp)))
                                        }
                                    }
                                }
                                Row {
                                    for (i in 2 until 4) {
                                        val bmp = folderIconsBmps.getOrNull(i)
                                        Box(Modifier.size(14.dp).padding(1.dp), contentAlignment = Alignment.Center) {
                                            if (bmp != null) Image(bitmap = bmp, contentDescription = null, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(3.dp)))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Expanded folder: show 2-column grid
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .clip(RoundedCornerShape(iconRadius.dp))
                                .background(Color(0xFF2A2E3F).copy(alpha = 0.85f))
                                .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(iconRadius.dp))
                                .padding(8.dp)
                                .pointerInput(item.id, resizingId) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            if (resizingId != null) {
                                                do {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) break
                                                } while (true)
                                                resizingId = null
                                                continue
                                            }
                                            var menuShown = false
                                            var didMove = false
                                            var startCol = item.column
                                            var startRow = item.row
                                            var totalX = 0f
                                            var totalY = 0f
                                            val menuJob = scope.launch {
                                                delay(400L)
                                                if (!didMove && resizingId == null) {
                                                    showMenu = true
                                                    menuShown = true
                                                }
                                            }
                                            val moveJob = scope.launch {
                                                delay(900L)
                                                if (down.pressed && resizingId == null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showMenu = false
                                                    movingId = item.id
                                                    didMove = true
                                                    startCol = item.column
                                                    startRow = item.row
                                                    totalX = 0f
                                                    totalY = 0f
                                                }
                                            }
                                            try {
                                                do {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (didMove) {
                                                        ch.consume()
                                                        totalX += (ch.position.x - ch.previousPosition.x)
                                                        totalY += (ch.position.y - ch.previousPosition.y)
                                                        val newCol = (startCol + (totalX / cellPxW).roundToInt()).coerceIn(0, HOME_ICON_COLUMNS - item.width)
                                                        val newRow = (startRow + (totalY / cellPxH).roundToInt()).coerceIn(0, HOME_ICON_ROWS - item.height)
                                                        onMove(item.id, newCol, newRow)
                                                    }
                                                    if (!ch.pressed) break
                                                } while (true)
                                            } finally {
                                                menuJob.cancel()
                                                moveJob.cancel()
                                                if (didMove) movingId = null
                                            }
                                            if (!menuShown && !didMove && movingId != item.id && resizingId == null) {
                                                openFolderId = item.id
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                folderIconsBmps.chunked(2).take(2).forEach { rowIcons ->
                                    Row {
                                        rowIcons.forEach { bmp ->
                                            Box(Modifier.size(18.dp).padding(2.dp), contentAlignment = Alignment.Center) {
                                                Image(bitmap = bmp, contentDescription = null, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)))
                                            }
                                        }
                                    }
                                }
                            }
                        }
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
                                .clip(RoundedCornerShape(iconRadius.dp))
                                .pointerInput(item.id, resizingId) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            if (resizingId != null) {
                                                do {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) break
                                                } while (true)
                                                resizingId = null
                                                continue
                                            }
                                            var menuShown = false
                                            var didMove = false
                                            var startCol = item.column
                                            var startRow = item.row
                                            var totalX = 0f
                                            var totalY = 0f
                                            val menuJob = scope.launch {
                                                delay(400L)
                                                if (!didMove && resizingId == null) {
                                                    showMenu = true
                                                    menuShown = true
                                                }
                                            }
                                            val moveJob = scope.launch {
                                                delay(900L)
                                                if (down.pressed && resizingId == null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showMenu = false
                                                    movingId = item.id
                                                    didMove = true
                                                    startCol = item.column
                                                    startRow = item.row
                                                    totalX = 0f
                                                    totalY = 0f
                                                }
                                            }
                                            try {
                                                do {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (didMove) {
                                                        ch.consume()
                                                        totalX += (ch.position.x - ch.previousPosition.x)
                                                        totalY += (ch.position.y - ch.previousPosition.y)
                                                        val newCol = (startCol + (totalX / cellPxW).roundToInt()).coerceIn(0, HOME_ICON_COLUMNS - item.width)
                                                        val newRow = (startRow + (totalY / cellPxH).roundToInt()).coerceIn(0, HOME_ICON_ROWS - item.height)
                                                        onMove(item.id, newCol, newRow)
                                                    }
                                                    if (!ch.pressed) break
                                                } while (true)
                                            } finally {
                                                menuJob.cancel()
                                                moveJob.cancel()
                                                if (didMove) movingId = null
                                            }
                                            if (!menuShown && !didMove && movingId != item.id && resizingId == null && app != null) {
                                                launchApp(context, app)
                                            }
                                        }
                                    }
                                },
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
                                .clip(RoundedCornerShape(iconRadius.dp))
                                .background(bg)
                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(iconRadius.dp))
                                .pointerInput(item.id, resizingId) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            if (resizingId != null) {
                                                do {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) break
                                                } while (true)
                                                resizingId = null
                                                continue
                                            }
                                            var menuShown = false
                                            var didMove = false
                                            var startCol = item.column
                                            var startRow = item.row
                                            var totalX = 0f
                                            var totalY = 0f
                                            val menuJob = scope.launch {
                                                delay(400L)
                                                if (!didMove && resizingId == null) {
                                                    showMenu = true
                                                    menuShown = true
                                                }
                                            }
                                            val moveJob = scope.launch {
                                                delay(900L)
                                                if (down.pressed && resizingId == null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showMenu = false
                                                    movingId = item.id
                                                    didMove = true
                                                    startCol = item.column
                                                    startRow = item.row
                                                    totalX = 0f
                                                    totalY = 0f
                                                }
                                            }
                                            try {
                                                do {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (didMove) {
                                                        ch.consume()
                                                        totalX += (ch.position.x - ch.previousPosition.x)
                                                        totalY += (ch.position.y - ch.previousPosition.y)
                                                        val newCol = (startCol + (totalX / cellPxW).roundToInt()).coerceIn(0, HOME_ICON_COLUMNS - item.width)
                                                        val newRow = (startRow + (totalY / cellPxH).roundToInt()).coerceIn(0, HOME_ICON_ROWS - item.height)
                                                        onMove(item.id, newCol, newRow)
                                                    }
                                                    if (!ch.pressed) break
                                                } while (true)
                                            } finally {
                                                menuJob.cancel()
                                                moveJob.cancel()
                                                if (didMove) movingId = null
                                            }
                                            if (!menuShown && !didMove && movingId != item.id && resizingId == null && app != null) {
                                                launchApp(context, app)
                                            }
                                        }
                                    }
                                },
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
                        ) { Text("Remove from Home", color = Color.White, fontSize = 11.sp) }
                        Box(
                            Modifier
                                .clickable {
                                    showMenu = false
                                    resizingId = item.id
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) { Text("Resize", color = Color.White, fontSize = 11.sp) }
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
                            contentDescription = "Resize",
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
       }

    // Folder popup
    openFolderId?.let { fid ->
        val folderItem = items.firstOrNull { it.id == fid && it.isFolder }
        if (folderItem != null) {
            var editedName by remember(folderItem.id) { mutableStateOf(folderItem.folderName) }
            var showAddPicker by remember(folderItem.id) { mutableStateOf(false) }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { openFolderId = null }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier
                        .padding(24.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1A1D2B))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Text("Folder", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    OutlinedTextField(
                        value = editedName,
                        onValueChange = { editedName = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    )
                    TextButton(onClick = {
                        onUpdateFolder(folderItem.id, editedName.ifBlank { "Folder" }, folderItem.folderPackages)
                    }) { Text("Save name") }
                    Text("Apps (${folderItem.folderPackages.size}):", color = Color.White, modifier = Modifier.padding(top = 8.dp))
                    folderItem.folderPackages.forEach { pkg ->
                        val appInfo = apps.firstOrNull { it.packageName == pkg }
                        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(appInfo?.label ?: pkg, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
                            TextButton(onClick = {
                                val ai = apps.firstOrNull { it.packageName == pkg }
                                if (ai != null) launchApp(context, ai)
                            }) { Text("Open") }
                            TextButton(onClick = {
                                val newPkgs = folderItem.folderPackages - pkg
                                onUpdateFolder(folderItem.id, editedName.ifBlank { "Folder" }, newPkgs)
                            }) { Text("Remove") }
                        }
                    }
                    TextButton(onClick = { showAddPicker = true }) { Text("+ Add Apps") }
                    TextButton(onClick = { openFolderId = null }) { Text("Close") }
                }
            }
            if (showAddPicker) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { showAddPicker = false }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier
                            .padding(24.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1A1D2B))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                            .padding(16.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                    ) {
                        Text("Add to folder", color = Color.White, fontSize = 16.sp)
                        apps.filter { it.packageName !in folderItem.folderPackages }.take(30).forEach { appInfo ->
                            TextButton(onClick = {
                                val newPkgs = folderItem.folderPackages + appInfo.packageName
                                onUpdateFolder(folderItem.id, editedName.ifBlank { "Folder" }, newPkgs)
                                showAddPicker = false
                            }) { Text(appInfo.label, color = Color.White) }
                        }
                        TextButton(onClick = { showAddPicker = false }) { Text("Cancel") }
                    }
                }
            }
        } else {
            openFolderId = null
        }
    }
}