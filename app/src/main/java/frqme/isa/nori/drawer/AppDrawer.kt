package frqme.isa.nori.drawer

import android.graphics.Bitmap
import android.graphics.Rect
import android.view.ViewConfiguration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.asImageBitmap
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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

/**
 * All-apps drawer adapted from Murine Launcher's stock-like all-apps view:
 * a full-screen frosted sheet, floating rounded search field, real icons in a
 * dense grid, and pull-down-to-close from anywhere on the drawer.
 */
@Composable
fun AppDrawer(
    progress: Float,
    accent: Color,
    palette: List<Int>,
    controller: DrawerController,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
) {
    val context = LocalContext.current
    val screenHeightPx = context.resources.displayMetrics.heightPixels.toFloat()
    val apps = rememberInstalledApps()
    var query by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }

    LaunchedEffect(interactive) {
        ready = false
        if (interactive) {
            // Let the opening spring settle before taps can fall through.
            delay(220L)
            ready = true
        }
    }

    val filtered = remember(apps, query) { FuzzySearch.rank(apps, query) }

    // The input box never moves. Only the visual layer below is translated,
    // so pointer coordinates stay stable while the sheet is scrubbing.
    Box(
        modifier
            .fillMaxSize()
            // Pull down anywhere to close. Upward moves are left to the list.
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
                            var lastY = first.position.y
                            var lastTime = first.uptimeMillis
                            var dragging = false
                            var totalDown = 0f
                            var velocity = 0f

                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial)
                                    .changes.firstOrNull { it.id == pointerId }
                                    ?: break
                                val dy = change.position.y - lastY

                                if (!dragging && dy > touchSlop) {
                                    dragging = true
                                }

                                if (dragging) {
                                    totalDown += dy
                                    val now = change.uptimeMillis
                                    val dt = (now - lastTime).coerceAtLeast(1L)
                                    lastTime = now
                                    velocity = (dy / dt) * 1000f
                                    val next = 1f - totalDown / (screenHeightPx * 0.55f)
                                    controller.scrub(next.coerceIn(0f, 1f))
                                    change.consume()
                                }

                                lastY = change.position.y
                                if (!change.pressed) break
                            }

                            if (dragging) {
                                if (totalDown > 96f || velocity > 420f) {
                                    onDismiss()
                                } else {
                                    controller.open()
                                }
                            }
                        }
                    }
                }
            }
            // Deepen the blurred wallpaper without a milky grey wash.
            .background(Color(0x33000000)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.coerceIn(0f, 1f)
                    translationY = (1f - p) * size.height
                    alpha = p
                },
        ) {
            // Dark frosted sheet rendered as a smooth AGSL gradient.
            DrawerBackdrop(
                alpha = 0x8C / 255f,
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
                    .background(Color.White.copy(alpha = 0.05f))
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

            Spacer(Modifier.height(18.dp))

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                items(
                    items = filtered.chunked(5),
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
                                modifier = Modifier.weight(1f),
                                onClick = { launchApp(context, app) },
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(
            icon = app.icon,
            modifier = Modifier.size(52.dp),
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

@Composable
private fun AppIcon(
    icon: android.graphics.drawable.Drawable,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val bitmap = remember(icon, density) {
        val px = with(density) { 52.dp.toPx().toInt().coerceAtLeast(1) }
        Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also { bmp ->
            icon.bounds = Rect(0, 0, px, px)
            icon.draw(android.graphics.Canvas(bmp))
        }.asImageBitmap()
    }
    Image(
        bitmap = bitmap,
        contentDescription = null,
        modifier = modifier,
    )
}
