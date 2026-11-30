package frqme.isa.nori.ui.widgets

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.R
import frqme.isa.nori.audio.VisualizerState
import frqme.isa.nori.audio.VisualizerStatus
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.drawer.FuzzySearch
import frqme.isa.nori.settings.IconPackStyle
import frqme.isa.nori.ui.glass.NoriGlassCard
import frqme.isa.nori.ui.home.GlassSlider
import frqme.isa.nori.ui.press.pressScale
import kotlin.math.roundToInt

/** Compact collapse/save/cancel pills in the editor sheet header. */
@Composable
private fun WidgetEditorActions(
    onCollapse: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.12f))
                .border(0.75.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                .clickable(onClick = onCollapse)
                .pressScale(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_rail_chevron),
                contentDescription = "Collapse widgets panel",
                colorFilter = ColorFilter.tint(Color.White.copy(alpha = 0.86f)),
                // The rail chevron points right; turn it down to mean "minimize".
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = 90f },
            )
        }
        Box(
            Modifier
                .clickable(onClick = onCancel)
                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                .border(0.75.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 7.dp),
        ) {
            Text(text = stringResource(R.string.widget_editor_cancel), color = Color.White.copy(alpha = 0.86f), fontSize = 11.sp)
        }
        Box(
            Modifier
                .clickable(onClick = onSave)
                .background(Color.White, RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 7.dp),
        ) {
            Text(text = stringResource(R.string.widget_editor_save), color = Color(0xFF0F172A), fontSize = 11.sp)
        }
    }
}

/** Bottom glass sheet: add widgets, then tune the selected one. */
@Composable
fun WidgetEditorSheet(
    items: List<WidgetItem>,
    selectedId: String?,
    apps: List<frqme.isa.nori.drawer.AppInfo>,
    iconPack: frqme.isa.nori.settings.IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    hazeState: HazeState,
    accent: Color = Color.White,
    visualizer: VisualizerState? = null,
    onSelect: (String) -> Unit,
    onAdd: (WidgetType) -> Unit,
    onAddSystemWidget: () -> Unit,
    onChange: (WidgetItem) -> Unit,
    onRemove: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onCollapse: () -> Unit,
    onEditShortcuts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var tab by remember { mutableIntStateOf(0) }
    val editScrollState = rememberScrollState()
    val selected = items.firstOrNull { it.id == selectedId }

    Box(
        modifier
            .fillMaxWidth()
            .height(320.dp),
    ) {
        NoriGlassCard(
            hazeState = hazeState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            tint = Color(0xFF0B101B),
            opacity = 0.42f,
            blurRadius = 22.dp,
            accent = accent,
            modifier = Modifier.fillMaxSize(),
        )

        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(text = stringResource(R.string.widget_editor_title), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = stringResource(R.string.widget_editor_hint),
                        color = Color.White.copy(alpha = 0.48f),
                        fontSize = 10.sp,
                        maxLines = 1,
                    )
                }
                WidgetEditorActions(
                    onCollapse = onCollapse,
                    onCancel = onCancel,
                    onSave = onSave,
                )
            }

            Spacer(Modifier.height(10.dp))

            Box(
                Modifier
                    .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                    .padding(4.dp),
            ) {
                Row {
                    EditorTab("Add", tab == 0) { tab = 0 }
                    EditorTab("Edit", tab == 1) { tab = 1 }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (tab == 0) {
                Text(
                    text = stringResource(R.string.widget_editor_add_to_home),
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        WidgetType.entries.filter { it != WidgetType.EXTERNAL },
                        key = { it.name },
                    ) { type ->
                        CatalogCard(type = type) {
                            onAdd(type)
                            tab = 1
                        }
                    }
                    item(key = "system-widgets") {
                        Column(
                            Modifier
                                .width(96.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                                .clickable(onClick = onAddSystemWidget)
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Widgets,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.widget_editor_system_widgets),
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 11.sp,
                                maxLines = 2,
                            )
                        }
                    }
                }
            } else {
                if (selected == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.widget_editor_tap_to_customize),
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 12.sp,
                        )
                    }
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(editScrollState)
                            .padding(bottom = 10.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = selected.type.title,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFFEF4444).copy(alpha = 0.18f))
                                    .border(
                                        0.75.dp,
                                        Color(0xFFEF4444).copy(alpha = 0.5f),
                                        RoundedCornerShape(50),
                                    )
                                    .clickable { onRemove(selected.id) }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                            ) {
                                Text(text = stringResource(R.string.widget_editor_remove), color = Color(0xFFFCA5A5), fontSize = 11.sp)
                            }
                        }

                        if (selected.type != WidgetType.EXTERNAL) {
                            Spacer(Modifier.height(12.dp))
                            Text(text = stringResource(R.string.widget_editor_shape), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val shapes = if (selected.type == WidgetType.SEARCH) {
                                    listOf(WidgetShape.SOFT, WidgetShape.PILL)
                                } else {
                                    WidgetShape.entries
                                }
                                shapes.forEach { shape ->
                                    GlassChip(
                                        label = shape.label,
                                        active = selected.shape == shape,
                                    ) { onChange(selected.copy(shape = shape)) }
                                }
                            }
                        }

                        when (selected.type) {
                            WidgetType.MEDIA -> {
                                Spacer(Modifier.height(12.dp))
                                Text(text = stringResource(R.string.widget_editor_media_parts), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                Spacer(Modifier.height(4.dp))
                                ToggleRow(stringResource(R.string.widget_editor_artwork), selected.showArtwork) {
                                    onChange(selected.copy(showArtwork = it))
                                }
                                ToggleRow(stringResource(R.string.widget_editor_track_info), selected.showMediaInfo) {
                                    onChange(selected.copy(showMediaInfo = it))
                                }
                                ToggleRow(stringResource(R.string.widget_editor_controls), selected.showMediaControls) {
                                    onChange(selected.copy(showMediaControls = it))
                                }
                            }

                            WidgetType.SHORTCUTS -> {
                                Spacer(Modifier.height(12.dp))
                                ToggleRow(stringResource(R.string.widget_editor_app_labels), selected.showShortcutLabels) {
                                    onChange(selected.copy(showShortcutLabels = it))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(text = stringResource(R.string.widget_editor_shortcut_apps), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                val count = selected.shortcutPackages.size
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(0.75.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                                        .clickable(onClick = onEditShortcuts)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = if (count == 0) {
                                            stringResource(R.string.widget_editor_change_apps_dock)
                                        } else {
                                            stringResource(R.string.widget_editor_change_apps_count, count)
                                        },
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                    )
                                }
                            }

                            WidgetType.VISUALIZER -> {
                                Spacer(Modifier.height(12.dp))
                                Text(text = stringResource(R.string.widget_editor_visualizer_shape), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VisualizerShape.entries.forEach { shape ->
                                        GlassChip(
                                            label = shape.label,
                                            active = selected.visualizerShape == shape,
                                        ) { onChange(selected.copy(visualizerShape = shape)) }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(text = stringResource(R.string.widget_editor_background), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VisualizerBackground.entries.forEach { background ->
                                        GlassChip(
                                            label = background.label,
                                            active = selected.visualizerBackground == background,
                                        ) { onChange(selected.copy(visualizerBackground = background)) }
                                    }
                                }
                                val hint = when {
                                    visualizer == null -> null
                                    visualizer.projectionActive -> stringResource(R.string.visualizer_capturing_audio)
                                    visualizer.status == VisualizerStatus.NO_PERMISSION ->
                                        stringResource(R.string.visualizer_no_permission)
                                    visualizer.projectionNeeded ->
                                        stringResource(R.string.visualizer_projection_needed)
                                    visualizer.waveformFallback ->
                                        stringResource(R.string.visualizer_waveform_fallback)
                                    else -> null
                                }
                                if (hint != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = hint,
                                        color = Color(0xFFFBBF24).copy(alpha = 0.85f),
                                        fontSize = 9.sp,
                                    )
                                }
                                if (visualizer != null &&
                                    visualizer.projectionNeeded &&
                                    !visualizer.projectionActive &&
                                    visualizer.status != VisualizerStatus.NO_PERMISSION
                                ) {
                                    Spacer(Modifier.height(8.dp))
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .border(0.75.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                                            .clickable { visualizer.enableSystemAudio() }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.widget_editor_enable_audio_capture),
                                            color = Color.White.copy(alpha = 0.9f),
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                            }

                            WidgetType.SEARCH -> {
                                Spacer(Modifier.height(12.dp))
                                Text(text = stringResource(R.string.widget_editor_search_mode), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SearchMode.entries.forEach { mode ->
                                        GlassChip(
                                            label = mode.label,
                                            active = selected.searchMode == mode,
                                        ) { onChange(selected.copy(searchMode = mode)) }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                ToggleRow("Show accent border", selected.showAccentBorder) {
                                    onChange(selected.copy(showAccentBorder = it))
                                }
                            }

                            WidgetType.CLOCK -> Unit

                            WidgetType.EXTERNAL -> {
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.widget_editor_android_widget_hint),
                                    color = Color.White.copy(alpha = 0.44f),
                                    fontSize = 10.sp,
                                )
                            }
                        }

                        if (selected.type == WidgetType.CLOCK) {
                            Spacer(Modifier.height(12.dp))
                            Text(text = stringResource(R.string.widget_editor_clock_theme), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ClockTheme.entries.forEach { theme ->
                                    GlassChip(
                                        label = theme.label,
                                        active = selected.clockTheme == theme,
                                    ) { onChange(selected.copy(clockTheme = theme)) }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = stringResource(R.string.widget_editor_clock_size),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                )
                                Text(
                                    text = stringResource(R.string.widget_editor_clock_percent, (selected.clockScale * 100).roundToInt()),
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 11.sp,
                                )
                            }
                            GlassSlider(
                                value = selected.clockScale,
                                range = 0.6f..1.8f,
                                steps = 12,
                                onValueChange = { onChange(selected.copy(clockScale = it)) },
                            )

                            Spacer(Modifier.height(10.dp))
                            Text(text = stringResource(R.string.widget_editor_clock_parts), color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                            Spacer(Modifier.height(4.dp))
                            ToggleRow(stringResource(R.string.widget_editor_show_time), selected.showTime) {
                                onChange(selected.copy(showTime = it))
                            }
                            ToggleRow(stringResource(R.string.widget_editor_show_date), selected.showDate) {
                                onChange(selected.copy(showDate = it))
                            }
                            ToggleRow(stringResource(R.string.widget_editor_show_seconds), selected.showSeconds) {
                                onChange(selected.copy(showSeconds = it))
                            }

                            Spacer(Modifier.height(8.dp))
                            ToggleRow(stringResource(R.string.widget_editor_clock_glass), selected.clockGlass) {
                                onChange(selected.copy(clockGlass = it))
                            }

                            if (selected.clockGlass) {
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = stringResource(R.string.widget_editor_face_blur),
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 11.sp,
                                    )
                                    Text(
                                        text = stringResource(R.string.widget_editor_blur_dp, selected.clockBlur.roundToInt()),
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 11.sp,
                                    )
                                }
                                GlassSlider(
                                    value = selected.clockBlur,
                                    range = 6f..30f,
                                    steps = 12,
                                    onValueChange = { onChange(selected.copy(clockBlur = it)) },
                                )
                            }
                        }

                        if (selected.shape != WidgetShape.PILL &&
                            selected.type != WidgetType.SEARCH &&
                            selected.type != WidgetType.EXTERNAL
                        ) {
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = stringResource(R.string.widget_editor_corners),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                )
                                Text(
                                    text = stringResource(R.string.widget_editor_corner_radius_dp, selected.cornerRadius.roundToInt()),
                                    color = Color.White.copy(alpha = 0.55f),
                                    fontSize = 11.sp,
                                )
                            }
                            GlassSlider(
                                value = selected.cornerRadius,
                                range = 0f..40f,
                                steps = 20,
                                onValueChange = { onChange(selected.copy(cornerRadius = it)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorTab(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clickable(onClick = onClick)
            .background(
                if (active) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.6f),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun CatalogCard(type: WidgetType, onClick: () -> Unit) {
    val icon = when (type) {
        WidgetType.CLOCK -> R.drawable.ic_widget_clock
        WidgetType.MEDIA -> R.drawable.ic_widget_media
        WidgetType.SHORTCUTS -> R.drawable.ic_widget_shortcuts
        WidgetType.VISUALIZER -> R.drawable.ic_widget_visualizer
        WidgetType.SEARCH -> R.drawable.ic_widget_search
        WidgetType.EXTERNAL -> R.drawable.ic_widget_shortcuts
    }
    Column(
        Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(icon),
                contentDescription = null,
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(text = type.title, color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp)
        Text(
            text = type.description,
            color = Color.White.copy(alpha = 0.42f),
            fontSize = 9.sp,
            maxLines = 2,
        )
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp,
        )
        Spacer(Modifier.weight(1f))
        GlassChip(
            label = if (checked) "On" else "Off",
            active = checked,
        ) { onChange(!checked) }
    }
}

@Composable
private fun GlassChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (active) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.08f),
            )
            .border(
                0.75.dp,
                Color.White.copy(alpha = if (active) 0.9f else 0.14f),
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (active) Color(0xFF0F172A) else Color.White.copy(alpha = 0.74f),
            fontSize = 11.sp,
        )
    }
}
