package frqme.isa.nori.drawer

import android.view.ViewConfiguration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import frqme.isa.nori.settings.IconPackStyle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

/**
 * All-apps drawer adapted from Murine Launcher's stock-like all-apps view:
 * a full-screen frosted sheet, floating rounded search field, real icons in a
 * dense grid, and pull-down-to-close from anywhere on the drawer.
 */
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
    onAddToHome: (String) -> Unit = {},
    onCreateFolder: () -> Unit = {},
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val screenHeightPx = context.resources.displayMetrics.heightPixels.toFloat()
    val topZonePx = with(density) { 160.dp.toPx() }
    val listState = rememberLazyListState()
    var query by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    var hasBeenOpen by remember { mutableStateOf(false) }

    LaunchedEffect(interactive) {
        ready = false
        if (interactive) {
            hasBeenOpen = true
            // Let the opening spring settle before taps can fall through.
            delay(220L)
            ready = true
        }
    }

    // The icon grid is composed only once the sheet is actually open. During
    // the opening drag we keep only the cheap backdrop/search shell alive.
    val showGrid = interactive || hasBeenOpen

    val filtered = remember(apps, query) { FuzzySearch.rank(apps, query) }
    val rows = remember(filtered) { filtered.chunked(5) }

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
                            val ownsClose = startY <= topZonePx || listAtTop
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
                alpha = 0x2E / 255f,
                modifier = Modifier.fillMaxSize(),
            )

        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(12.dp))

            // Floating rounded search pill with just enough fill to read
            // against the frosted sheet.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .hazeEffect(
                        state = hazeState,
                        style = HazeStyle(
                            backgroundColor = Color.Transparent,
                            tint = HazeTint(Color.White.copy(alpha = 0.1f)),
                            blurRadius = 12.dp,
                            noiseFactor = 0f,
                        ),
                    )
                    .border(0.5.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(24.dp))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = ready,
                    textStyle = LocalTextStyle.current.copy(
                        color = Color.White,
                        fontSize = 16.sp,
                    ),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            filtered.firstOrNull()?.let { launchApp(context, it) }
                        },
                    ),
                    decorationBox = { inner ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SearchGlyph(color = Color.White.copy(alpha = 0.62f))
                            Spacer(Modifier.size(12.dp))
                            Box(Modifier.weight(1f)) {
                                inner()
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search apps",
                                        color = Color.White.copy(alpha = 0.48f),
                                        fontSize = 16.sp,
                                    )
                                }
                            }
                            if (query.isNotEmpty()) {
                                Text(
                                    text = "×",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 20.sp,
                                    modifier = Modifier.clickable(enabled = ready) { query = "" },
                                )
                            }
                        }
                    },
                )
            }

            if (showGrid) {
                Spacer(Modifier.height(18.dp))

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 28.dp),
                ) {
                    items(
                        items = rows,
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
                                    onClick = { launchApp(context, app) },
                                    onLongPress = { onAddToHome(app.packageName) },
                                    onCreateFolder = onCreateFolder,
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

@Composable
private fun SearchGlyph(color: Color) {
    val size = 22.dp
    androidx.compose.foundation.Canvas(Modifier.size(size)) {
        val unit = 1.dp.toPx()
        val ringOffset = androidx.compose.ui.geometry.Offset(9f * unit, 9f * unit)
        drawCircle(
            color = color,
            radius = 6f * unit,
            center = ringOffset,
            style = Stroke(width = 1.6f * unit),
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(13f * unit, 13f * unit),
            end = androidx.compose.ui.geometry.Offset(17.5f * unit, 17.5f * unit),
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
    onLongPress: () -> Unit = {},
    onCreateFolder: () -> Unit = {},
) {
    var showMenu by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        if (showMenu) {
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    enabled = enabled,
                    onClick = onClick,
                    onLongClick = { showMenu = true },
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
        if (showMenu) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-70).dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1D2B))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                    .padding(4.dp),
            ) {
                Box(
                    Modifier
                        .clickable {
                            showMenu = false
                            onLongPress()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("Add to Home", color = Color.White, fontSize = 11.sp)
                }
                Box(
                    Modifier
                        .clickable {
                            showMenu = false
                            onCreateFolder()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text("New Folder", color = Color.White, fontSize = 11.sp)
                }
            }
        }
    }
}
