package frqme.isa.nori.folders

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import frqme.isa.nori.drawer.AppInfo
import frqme.isa.nori.drawer.launchApp
import frqme.isa.nori.homeicons.HomeIconItem
import frqme.isa.nori.settings.IconPackStyle

private val CardShape = RoundedCornerShape(28.dp)

/**
 * Folder popup in the Launcher3/Murine style: a compact, centred squircle card
 * holding a 3x3 grid of apps, with the editable folder name floating above it.
 * Apps launch on tap, are removed on hold, and are added from the picker behind
 * the small + button.
 */
@Composable
fun FolderPopup(
    open: Boolean,
    folder: HomeIconItem?,
    tileRect: Rect?,
    apps: List<AppInfo>,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    hazeState: HazeState? = null,
    onUpdate: (String, List<String>) -> Unit = { _, _ -> },
    onDismiss: () -> Unit = {},
) {
    // Keep the last folder around so the closing animation still has something
    // to draw after the parent has dropped its id.
    val last = remember { mutableStateOf<HomeIconItem?>(null) }
    LaunchedEffect(folder) { if (folder != null) last.value = folder }
    val current = folder ?: last.value ?: return

    val progress = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 150),
            )
            last.value = null
        }
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val byPackage = remember(apps) { apps.associateBy { it.packageName } }
    val folderApps = current.folderPackages.mapNotNull { byPackage[it] }

    var name by remember(current.id) { mutableStateOf(current.folderName) }
    var adding by remember(current.id) { mutableStateOf(false) }

    fun persist(packages: List<String>) {
        onUpdate(name.trim().ifBlank { "Folder" }, packages)
    }

    fun close() {
        if (name.trim().ifBlank { "Folder" } != current.folderName) {
            persist(current.folderPackages)
        }
        onDismiss()
    }

    BackHandler {
        if (adding) adding = false else close()
    }

    // Dim scrim; the home layer behind it is blurred by the caller.
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { close() },
            ),
    )

    var cardCenter by remember { mutableStateOf(Offset.Zero) }
    var cardSize by remember { mutableStateOf(IntSize.Zero) }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val cardWidth = minOf(maxWidth - 44.dp, 280.dp)
        // Three rows of 52.dp icons; anything past nine scrolls inside the card.
        val gridMaxHeight = minOf(maxHeight * 0.46f, 264.dp).coerceAtLeast(150.dp)

        Column(
            modifier = Modifier.width(cardWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Borderless, editable title floating above the glass card.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        // The title arrives once the card has claimed the space.
                        val a = ((progress.value - 0.4f) / 0.6f).coerceIn(0f, 1f)
                        alpha = a
                        translationY = (1f - a) * 6.dp.toPx()
                    }
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.size(34.dp))
                BasicTextField(
                    value = name,
                    onValueChange = { value -> name = value.take(24) },
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth()) {
                            inner()
                            if (name.isEmpty()) {
                                Text(
                                    text = "Folder",
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    },
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (adding) Color.White.copy(alpha = 0.92f)
                            else Color.White.copy(alpha = 0.12f),
                        )
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .clickable { adding = !adding },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (adding) "✓" else "+",
                        color = if (adding) Color(0xFF0F172A) else Color.White.copy(alpha = 0.9f),
                        fontSize = if (adding) 15.sp else 21.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        val bounds = coordinates.boundsInRoot()
                        cardCenter = bounds.center
                        cardSize = IntSize(bounds.width.toInt(), bounds.height.toInt())
                    },
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        // The card starts life as the folder tile and grows out of
                        // it on all four sides into the screen centre.
                        .graphicsLayer {
                            val tile = tileRect
                            if (tile != null && cardSize.width > 0 && cardSize.height > 0) {
                                val p = progress.value.coerceIn(0f, 1.06f)
                                val fromX = tile.width().toFloat() / cardSize.width
                                val fromY = tile.height().toFloat() / cardSize.height
                                scaleX = fromX + (1f - fromX) * p
                                scaleY = fromY + (1f - fromY) * p
                                translationX = (tile.exactCenterX() - cardCenter.x) * (1f - p)
                                translationY = (tile.exactCenterY() - cardCenter.y) * (1f - p)
                                alpha = 1f
                            } else {
                                val p = progress.value.coerceIn(0f, 1f)
                                val scale = 0.9f + 0.1f * p
                                scaleX = scale
                                scaleY = scale
                                alpha = p
                            }
                        }
                        .clip(CardShape)
                        .then(
                            if (hazeState != null) Modifier.hazeEffect(
                                state = hazeState,
                                style = HazeStyle(
                                    backgroundColor = Color.Transparent,
                                    tint = HazeTint(Color(0xFF141824).copy(alpha = 0.62f)),
                                    blurRadius = 20.dp,
                                    noiseFactor = 0f,
                                ),
                            ) else Modifier.background(Color(0xFF141824).copy(alpha = 0.72f))
                        )
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), CardShape)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    val gridApps = if (adding) apps else folderApps
                    // Apps settle in only after the card has opened up, so the
                    // middle of the expansion stays clean instead of squeezing
                    // a distorted grid.
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = gridMaxHeight)
                            .graphicsLayer {
                                val a = ((progress.value - 0.35f) / 0.5f).coerceIn(0f, 1f)
                                alpha = a
                                val scale = 0.94f + 0.06f * a
                                scaleX = scale
                                scaleY = scale
                            },
                    ) {
                        items(gridApps, key = { it.packageName }) { app ->
                            FolderAppCell(
                                app = app,
                                iconPack = iconPack,
                                iconRadius = iconRadius,
                                packPackage = packPackage,
                                selected = adding && app.packageName in current.folderPackages,
                                onClick = {
                                    if (adding) {
                                        val packages = if (app.packageName in current.folderPackages) {
                                            current.folderPackages - app.packageName
                                        } else {
                                            current.folderPackages + app.packageName
                                        }
                                        persist(packages)
                                    } else {
                                        launchApp(context, app)
                                        close()
                                    }
                                },
                                onLongClick = {
                                    if (!adding) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        persist(current.folderPackages - app.packageName)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderAppCell(
    app: AppInfo,
    iconPack: IconPackStyle,
    iconRadius: Float,
    packPackage: String?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Image(
                bitmap = app.displayIcon(iconPack, packPackage),
                contentDescription = app.label,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(iconRadius.dp)),
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "✓",
                        color = Color(0xFF0F172A),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Text(
            text = app.label,
            color = Color.White.copy(alpha = 0.86f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, start = 1.dp, end = 1.dp),
        )
    }
}
