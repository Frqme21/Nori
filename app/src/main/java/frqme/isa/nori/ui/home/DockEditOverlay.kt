package frqme.isa.nori.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.drawer.FuzzySearch
import frqme.isa.nori.settings.IconPackStyle
import frqme.isa.nori.wallpaper.WallpaperPreset
import frqme.isa.nori.wallpaper.WallpaperSource
import kotlin.math.roundToInt

/**
 * Spatial dock editor: the pill glides up, save/cancel pills appear, and the
 * expanding island holds the app picker and style controls.
 */
@Composable
fun DockEditOverlay(
    apps: List<AppInfo>,
    preset: WallpaperPreset,
    presets: List<WallpaperPreset>,
    draft: DockSettings,
    hazeState: HazeState,
    onDraftChange: (DockSettings) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    onWallpaperPreview: (Int) -> Unit,
    editProgress: () -> Float,
    accent: Color = Color.White,
    iconPack: IconPackStyle = IconPackStyle.SYSTEM,
    iconRadius: Float = 14f,
    packPackage: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val screenHeightPx = context.resources.displayMetrics.heightPixels.toFloat()
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }

    fun update(block: (DockSettings) -> DockSettings) {
        onDraftChange(block(draft).clamped())
    }

    fun resolvedPackages(): List<String> =
        dockEntries(apps, draft).filterNotNull().map { it.packageName }

    fun addApp(app: AppInfo) {
        val current = resolvedPackages()
        if (current.size >= draft.slotCount || current.contains(app.packageName)) return
        update { it.copy(packages = current + app.packageName) }
    }

    fun removeAt(index: Int) {
        val current = resolvedPackages()
        if (index !in current.indices) return
        update { it.copy(packages = current.toMutableList().also { it.removeAt(index) }) }
    }

    fun move(from: Int, to: Int) {
        val current = resolvedPackages().toMutableList()
        if (from !in current.indices || to !in current.indices) return
        val item = current.removeAt(from)
        current.add(to, item)
        update { it.copy(packages = current) }
    }

    Box(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp)
                .graphicsLayer {
                    val p = editProgress()
                    alpha = p
                    translationY = (1f - p) * -56f
                },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .clickable(onClick = onCancel)
                    .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .padding(horizontal = 20.dp, vertical = 11.dp),
            ) {
                Text(text = stringResource(R.string.dock_edit_cancel), color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
            }
            Box(
                modifier = Modifier
                    .clickable(onClick = onSave)
                    .background(Color.White, RoundedCornerShape(50))
                    .padding(horizontal = 24.dp, vertical = 11.dp),
            ) {
                Text(text = stringResource(R.string.dock_edit_save), color = Color(0xFF0F172A), fontSize = 14.sp)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp)
                .graphicsLayer {
                    val p = editProgress()
                    alpha = p
                    // At rest this sits where the home dock lives; at full
                    // progress the dock + island are centered on screen.
                    translationY = (1f - p) * screenHeightPx * 0.62f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GlassDockPill(
                entries = dockEntries(apps, draft),
                settings = draft,
                preset = preset,
                hazeState = hazeState,
                blurRadius = draft.blur,
                editing = true,
                iconPack = iconPack,
                iconRadius = iconRadius,
                packPackage = packPackage,
                onAppClick = { index, _ -> removeAt(index) },
                onEmptyClick = { tab = 0 },
                onReorder = { from, to -> move(from, to) },
            )

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFF141824).copy(alpha = 0.34f),
                                Color(0xFF0B0F18).copy(alpha = 0.24f),
                            ),
                        ),
                        shape = RoundedCornerShape(28.dp),
                    )
                    .border(
                        0.75.dp,
                        Color.White.copy(alpha = 0.26f),
                        RoundedCornerShape(28.dp),
                    )
                    .padding(16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.dock_edit_hint),
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 11.sp,
                    )
                    Text(
                        text = stringResource(R.string.dock_edit_slots_format, resolvedPackages().size, draft.slotCount),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                        .padding(4.dp),
                ) {
                    TabButton(
                        label = "All Apps",
                        active = tab == 0,
                        modifier = Modifier.weight(1f),
                        onClick = { tab = 0 },
                    )
                    TabButton(
                        label = "Customize",
                        active = tab == 1,
                        modifier = Modifier.weight(1f),
                        onClick = { tab = 1 },
                    )
                }

                Spacer(Modifier.height(14.dp))

                if (tab == 0) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .background(
                                Color.White.copy(alpha = 0.06f),
                                RoundedCornerShape(14.dp),
                            )
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            decorationBox = { inner ->
                                if (query.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.dock_edit_search_apps),
                                        color = Color.White.copy(alpha = 0.4f),
                                        fontSize = 14.sp,
                                    )
                                }
                                inner()
                            },
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    val filtered = remember(apps, query) { FuzzySearch.rank(apps, query) }
                    val rows = remember(filtered) { filtered.chunked(4) }
                    val inDock = remember(draft, apps) { resolvedPackages().toSet() }

                    LazyColumn(
                        modifier = Modifier.height(240.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(rows.size) { rowIndex ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rows[rowIndex].forEach { app ->
                                    AppPickerTile(
                                        app = app,
                                        selected = inDock.contains(app.packageName),
                                        iconPack = iconPack,
                                        iconRadius = iconRadius,
                                        packPackage = packPackage,
                                        modifier = Modifier.weight(1f),
                                        onClick = { addApp(app) },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    CustomizePanel(
                        draft = draft,
                        presets = presets,
                        accent = accent,
                        onDraftChange = onDraftChange,
                        onWallpaperPreview = onWallpaperPreview,
                        modifier = Modifier.height(300.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabButton(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clickable(onClick = onClick)
            .background(
                if (active) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun AppPickerTile(
    app: AppInfo,
    selected: Boolean,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                bitmap = app.displayIcon(iconPack, packPackage),
                contentDescription = app.label,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(iconRadius.dp))
                    .graphicsLayer { alpha = if (selected) 0.45f else 1f },
            )
            if (selected) {
                Text(
                    text = stringResource(R.string.dock_edit_checkmark),
                    color = Color(0xFF34D399),
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = app.label,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun CustomizePanel(
    draft: DockSettings,
    presets: List<WallpaperPreset>,
    accent: Color,
    onDraftChange: (DockSettings) -> Unit,
    onWallpaperPreview: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SettingSlider(
            label = stringResource(R.string.dock_edit_dock_slots),
            valueText = "${draft.slotCount}",
            value = draft.slotCount.toFloat(),
            range = 3f..6f,
            steps = 3,
            accent = accent,
        ) { value ->
            val count = value.roundToInt()
            onDraftChange(
                draft.copy(
                    slotCount = count,
                    packages = draft.packages.take(count),
                ).clamped(),
            )
        }

        SettingSlider(
            label = stringResource(R.string.dock_edit_glass_opacity),
            valueText = "${(draft.opacity * 100).roundToInt()}%",
            value = draft.opacity,
            range = 0.05f..0.4f,
            steps = 7,
            accent = accent,
        ) { value -> onDraftChange(draft.copy(opacity = value)) }

        SettingSlider(
            label = stringResource(R.string.dock_edit_backdrop_blur),
            valueText = "${draft.blur.roundToInt()}dp",
            value = draft.blur,
            range = 0f..24f,
            steps = 12,
            accent = accent,
        ) { value -> onDraftChange(draft.copy(blur = value)) }

        SettingSlider(
            label = stringResource(R.string.dock_edit_corner_radius),
            valueText = "${draft.radius.roundToInt()}dp",
            value = draft.radius,
            range = 12f..36f,
            steps = 12,
            accent = accent,
        ) { value -> onDraftChange(draft.copy(radius = value)) }

        Text(
            text = stringResource(R.string.dock_edit_wallpaper_theme),
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 12.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            presets.forEachIndexed { index, preset ->
                val selected = draft.wallpaperIndex == index
                val ring = Modifier.border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                    shape = CircleShape,
                )
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .then(ring)
                        .clickable {
                            onDraftChange(draft.copy(wallpaperIndex = index))
                            onWallpaperPreview(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when (val source = preset.source) {
                        is WallpaperSource.Resource -> Image(
                            painter = painterResource(source.resId),
                            contentDescription = preset.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(42.dp),
                        )
                        else -> Box(Modifier.fillMaxSize().background(Color(0xFF334155)))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            Text(text = valueText, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        }
        Spacer(Modifier.height(2.dp))
        Slider(
            value = value.coerceIn(range),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = accentSliderColors(accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Material 3 slider colours keyed to the wallpaper accent, as in Settings. */
@Composable
private fun accentSliderColors(accent: Color) = SliderDefaults.colors(
    thumbColor = accent,
    activeTrackColor = accent,
    inactiveTrackColor = Color.White.copy(alpha = 0.12f),
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent,
)

/** Minimal glass slider kept for the widget editor's compact controls. */
@Composable
internal fun GlassSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    onInteractionChange: (Boolean) -> Unit = {},
) {
    val density = LocalDensity.current
    val onValueChangeState = rememberUpdatedState(onValueChange)
    val onInteractionChangeState = rememberUpdatedState(onInteractionChange)
    val thumbDiameter = 18.dp
    val thumbPx = with(density) { thumbDiameter.toPx() }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }

    val fraction = ((value - range.start) / (range.endInclusive - range.start))
        .coerceIn(0f, 1f)

    fun applyX(x: Float) {
        val usable = (trackWidthPx - thumbPx).coerceAtLeast(1f)
        val nextFraction = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
        val raw = range.start + nextFraction * (range.endInclusive - range.start)
        val snapped = if (steps > 0) {
            val step = (range.endInclusive - range.start) / steps
            range.start + ((raw - range.start) / step).roundToInt() * step
        } else {
            raw
        }
        onValueChangeState.value(snapped.coerceIn(range.start, range.endInclusive))
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .onGloballyPositioned { trackWidthPx = it.size.width.toFloat() }
            .pointerInput(range, steps) {
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitPointerEvent()
                            .changes
                            .firstOrNull { it.pressed } ?: continue
                        onInteractionChangeState.value(true)
                        applyX(down.position.x)
                        down.consume()
                        while (true) {
                            val change = awaitPointerEvent()
                                .changes
                                .firstOrNull { it.id == down.id } ?: break
                            applyX(change.position.x)
                            change.consume()
                            if (!change.pressed) break
                        }
                        onInteractionChangeState.value(false)
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f)),
        )
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(3.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.9f),
                        ),
                    ),
                ),
        )
        Box(
            Modifier
                .offset {
                    IntOffset(
                        ((trackWidthPx - thumbPx) * fraction - thumbPx / 2f).roundToInt(),
                        0,
                    )
                }
                .size(thumbDiameter)
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    ambientColor = Color.White.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.4f),
                )
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.78f))
                .border(0.75.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        )
    }
}
