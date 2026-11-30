package frqme.isa.nori.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import frqme.isa.nori.R
import frqme.isa.nori.wallpaper.WallpaperPreset
import frqme.isa.nori.wallpaper.WallpaperPreview

/** Grid-style manager for the wallpapers that appear in the selector belt. */
@Composable
fun WallpaperManagerScreen(
    presets: List<WallpaperPreset>,
    activeId: String,
    hiddenIds: Set<String>,
    hazeState: HazeState,
    accent: Color = Color.White,
    onBack: () -> Unit,
    onSelect: (String, Offset) -> Unit,
    onToggleHidden: (String) -> Unit,
    onDelete: (String) -> Unit,
    onAddWallpaper: () -> Unit,
    onOpenMarketplace: () -> Unit,
    depthAvailable: Boolean = false,
    onMakeDepth: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var deleteCandidate by remember { mutableStateOf<String?>(null) }

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = Color.Transparent,
                        tint = HazeTint(Color(0xFF070B14).copy(alpha = 0.52f)),
                        blurRadius = 24.dp,
                        noiseFactor = 0f,
                    ),
                ),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A0E17).copy(alpha = 0.3f),
                            Color(0xFF05070C).copy(alpha = 0.62f),
                        ),
                    ),
                ),
        )

        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        )

        LazyColumn(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_rail_back),
                            contentDescription = "Back",
                            colorFilter = ColorFilter.tint(Color.White),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.wallpaper_title),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.wallpaper_add_hint),
                            color = Color.White.copy(alpha = 0.48f),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                            .clickable(onClick = onAddWallpaper)
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.wallpaper_add_button),
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(0.75.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(24.dp))
                            .clickable(onClick = onOpenMarketplace)
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.wallpaper_marketplace),
                            color = accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    if (depthAvailable) {
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                                .clickable(onClick = onMakeDepth)
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.wallpaper_make_depth),
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            items(items = presets, key = { it.id }) { preset ->
                WallpaperCard(
                    preset = preset,
                    active = preset.id == activeId,
                    hidden = preset.id in hiddenIds,
                    onSelect = { offset -> onSelect(preset.id, offset) },
                    onToggleHidden = { onToggleHidden(preset.id) },
                    onRequestDelete = { deleteCandidate = preset.id },
                )
            }

            item { Spacer(Modifier.height(28.dp)) }
        }

        val candidate = deleteCandidate
        if (candidate != null) {
            AlertDialog(
                onDismissRequest = { deleteCandidate = null },
                title = { Text(text = stringResource(R.string.wallpaper_delete_confirm_title), color = Color.White) },
                text = {
                    Text(
                        text = stringResource(R.string.wallpaper_delete_confirm_message),
                        color = Color.White.copy(alpha = 0.72f),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDelete(candidate)
                            deleteCandidate = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF8A80)),
                    ) {
                        Text(stringResource(R.string.wallpaper_delete))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { deleteCandidate = null },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                    ) {
                        Text(stringResource(R.string.wallpaper_cancel))
                    }
                },
                containerColor = Color(0xFF111827),
                textContentColor = Color.White,
                shape = RoundedCornerShape(24.dp),
            )
        }
    }
}

@Composable
private fun WallpaperCard(
    preset: WallpaperPreset,
    active: Boolean,
    hidden: Boolean,
    onSelect: (Offset) -> Unit,
    onToggleHidden: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    var cardPos by remember { mutableStateOf(Offset.Zero) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF1B2233).copy(alpha = 0.46f),
                        Color(0xFF0B101B).copy(alpha = 0.38f),
                    ),
                ),
            )
            .border(0.75.dp, Color.White.copy(alpha = if (active) 0.32f else 0.14f), shape)
            .onGloballyPositioned { cardPos = it.positionInRoot() }
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 104.dp, height = 72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp)),
            ) {
                WallpaperPreview(
                    source = preset.source,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    color = Color.White.copy(alpha = 0.94f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = when {
                        active -> stringResource(R.string.wallpaper_active)
                        hidden -> stringResource(R.string.wallpaper_hidden)
                        else -> stringResource(R.string.wallpaper_available)
                    },
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                )
            }
        }

        Spacer(Modifier.height(13.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ManagerPill(
                label = if (active) stringResource(R.string.wallpaper_active_label) else stringResource(R.string.wallpaper_use),
                filled = !active,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(cardPos + Offset(80f, 80f)) },
            )
            ManagerPill(
                label = if (hidden) stringResource(R.string.wallpaper_show) else stringResource(R.string.wallpaper_hide),
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = onToggleHidden,
            )
            ManagerPill(
                label = stringResource(R.string.wallpaper_delete),
                filled = false,
                danger = true,
                modifier = Modifier.weight(1f),
                onClick = onRequestDelete,
            )
        }
    }
}

@Composable
private fun ManagerPill(
    label: String,
    filled: Boolean,
    danger: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint = if (danger) Color(0xFFFF8A80) else Color.White
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(
                when {
                    filled -> Color.White.copy(alpha = 0.9f)
                    danger -> tint.copy(alpha = 0.10f)
                    else -> Color.White.copy(alpha = 0.08f)
                },
            )
            .border(
                0.75.dp,
                when {
                    filled -> Color.White.copy(alpha = 0.9f)
                    danger -> tint.copy(alpha = 0.34f)
                    else -> Color.White.copy(alpha = 0.14f)
                },
                RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (filled) Color(0xFF0F172A) else tint.copy(alpha = 0.78f),
            fontSize = 13.sp,
        )
    }
}
