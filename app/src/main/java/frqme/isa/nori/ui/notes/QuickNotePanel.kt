package frqme.isa.nori.ui.notes

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Note
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.notes.QuickNote
import frqme.isa.nori.notes.QuickNotePoint
import frqme.isa.nori.notes.QuickNoteStroke
import frqme.isa.nori.notes.rememberQuickNoteStore
import frqme.isa.nori.ui.glass.NoriGlassCard
import kotlin.math.hypot

private enum class QuickNoteMode { WRITE, DRAW }

private val IslandWidth = 48.dp
private val IslandHeight = 136.dp
private val PillRadius = 26.dp
private val SheetRadius = 28.dp

/**
 * One morphing surface with two states: a slim edge island and the note sheet.
 * The swipe only reveals the island; tapping it grows the same surface into the
 * editor, so there is no second window fading in over the first.
 */
@Composable
fun QuickNoteOverlay(
    sideFromLeft: Boolean,
    hazeState: HazeState?,
    accent: Color,
    expanded: Boolean,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit,
) {
    val store = rememberQuickNoteStore()
    val note = store.saved

    fun update(next: QuickNote) = store.save(next)

    val scrimAlpha by animateFloatAsState(
        targetValue = if (expanded) 0.34f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quick-note-scrim",
    )

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = if (expanded) onCollapse else onDismiss,
                ),
        )

        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val morph = spring<Dp>(
                stiffness = Spring.StiffnessMediumLow,
                dampingRatio = 0.88f,
            )
            val width by animateDpAsState(
                targetValue = if (expanded) minOf(maxWidth * 0.88f, 340.dp) else IslandWidth,
                animationSpec = morph,
                label = "quick-note-width",
            )
            val height by animateDpAsState(
                targetValue = if (expanded) maxHeight else IslandHeight,
                animationSpec = morph,
                label = "quick-note-height",
            )

            // Rounded on every side as an island, then flattened against the
            // edge it came from as it becomes a sheet.
            val topStart by animateDpAsState(
                targetValue = if (!expanded) PillRadius else if (sideFromLeft) 0.dp else SheetRadius,
                animationSpec = morph,
                label = "quick-note-top-start",
            )
            val topEnd by animateDpAsState(
                targetValue = if (!expanded) PillRadius else if (sideFromLeft) SheetRadius else 0.dp,
                animationSpec = morph,
                label = "quick-note-top-end",
            )
            val bottomEnd by animateDpAsState(
                targetValue = if (!expanded) PillRadius else if (sideFromLeft) SheetRadius else 0.dp,
                animationSpec = morph,
                label = "quick-note-bottom-end",
            )
            val bottomStart by animateDpAsState(
                targetValue = if (!expanded) PillRadius else if (sideFromLeft) 0.dp else SheetRadius,
                animationSpec = morph,
                label = "quick-note-bottom-start",
            )
            val shape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

            NoriGlassCard(
                hazeState = hazeState,
                shape = shape,
                tint = Color(0xFF0D111B),
                opacity = if (expanded) 0.62f else 0.5f,
                blurRadius = 24.dp,
                accent = accent,
                modifier = Modifier
                    .align(if (sideFromLeft) Alignment.CenterStart else Alignment.CenterEnd)
                    .width(width)
                    .height(height),
                onClick = if (expanded) null else onExpand,
            ) {
                Crossfade(targetState = expanded) { isExpanded ->
                    if (isExpanded) {
                        ExpandedNoteContent(
                            note = note,
                            accent = accent,
                            onUpdate = ::update,
                            onCollapse = onCollapse,
                        )
                    } else {
                        IslandContent(note = note, accent = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun IslandContent(
    note: QuickNote,
    accent: Color,
) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Note,
            contentDescription = "Open quick note",
            tint = accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .size(width = 3.dp, height = 34.dp)
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.72f)),
        )
        Spacer(Modifier.height(14.dp))
        Box(
            Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(Color(note.colorArgb))
                .border(0.75.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        )
    }
}

@Composable
private fun ExpandedNoteContent(
    note: QuickNote,
    accent: Color,
    onUpdate: (QuickNote) -> Unit,
    onCollapse: () -> Unit,
) {
    var mode by remember { mutableStateOf(QuickNoteMode.WRITE) }
    var clearArmed by remember { mutableStateOf(false) }
    LaunchedEffect(note) { clearArmed = false }

    val selectedColor = Color(note.colorArgb)
    val palette = remember(accent) {
        listOf(
            accent,
            Color(0xFFF8FAFC),
            Color(0xFF7DD3FC),
            Color(0xFF86EFAC),
            Color(0xFFFDE68A),
            Color(0xFFF9A8D4),
        )
    }
    val buttonColors = IconButtonDefaults.iconButtonColors(
        contentColor = Color.White.copy(alpha = 0.72f),
        disabledContentColor = Color.White.copy(alpha = 0.24f),
    )

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 34.dp, height = 4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.2f))
                .clickable(onClick = onCollapse),
        )

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Quick note",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onCollapse, colors = buttonColors) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Collapse quick note",
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoteModeChip(
                label = "Write",
                icon = Icons.AutoMirrored.Rounded.Note,
                active = mode == QuickNoteMode.WRITE,
                accent = accent,
                onClick = { mode = QuickNoteMode.WRITE },
            )
            NoteModeChip(
                label = "Draw",
                icon = Icons.Rounded.Brush,
                active = mode == QuickNoteMode.DRAW,
                accent = accent,
                onClick = { mode = QuickNoteMode.DRAW },
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            palette.forEach { color ->
                val isSelected = color.toArgb() == note.colorArgb
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.dp else 0.75.dp,
                            color = if (isSelected) accent else Color.White.copy(alpha = 0.22f),
                            shape = CircleShape,
                        )
                        .clickable { onUpdate(note.copy(colorArgb = color.toArgb())) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when (mode) {
                QuickNoteMode.WRITE -> BasicTextField(
                    value = note.text,
                    onValueChange = { value -> onUpdate(note.copy(text = value)) },
                    maxLines = Int.MAX_VALUE,
                    cursorBrush = SolidColor(accent),
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.045f))
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    decorationBox = { inner ->
                        if (note.text.isEmpty()) {
                            Text(
                                text = "Write something...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.32f),
                            )
                        }
                        inner()
                    },
                )

                QuickNoteMode.DRAW -> QuickNoteDrawingSurface(
                    note = note,
                    onStrokesChange = { strokes -> onUpdate(note.copy(strokes = strokes)) },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Saved locally",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { onUpdate(note.copy(strokes = note.strokes.dropLast(1))) },
                enabled = note.strokes.isNotEmpty(),
                colors = buttonColors,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo last stroke",
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = {
                    if (clearArmed) {
                        onUpdate(QuickNote(colorArgb = note.colorArgb))
                    } else {
                        clearArmed = true
                    }
                },
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = if (clearArmed) {
                        Color(0xFFFFB4AB)
                    } else {
                        Color.White.copy(alpha = 0.72f)
                    },
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = if (clearArmed) "Tap again to clear note" else "Clear note",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun NoteModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quick-note-chip-background",
    )
    val outline by animateColorAsState(
        targetValue = if (active) accent.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.12f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quick-note-chip-outline",
    )
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .border(0.75.dp, outline, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = if (active) accent else Color.White.copy(alpha = 0.6f),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) Color.White else Color.White.copy(alpha = 0.66f),
        )
    }
}

@Composable
private fun QuickNoteDrawingSurface(
    note: QuickNote,
    onStrokesChange: (List<QuickNoteStroke>) -> Unit,
) {
    val noteState = rememberUpdatedState(note)
    val onChangeState = rememberUpdatedState(onStrokesChange)
    var activePoints by remember { mutableStateOf(emptyList<QuickNotePoint>()) }
    var activeColorArgb by remember { mutableStateOf(note.colorArgb) }

    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val downEvent = awaitPointerEvent()
                        val down = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed }
                            ?: continue
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        val strokeColor = Color(noteState.value.colorArgb).toArgb()
                        val points = mutableListOf<QuickNotePoint>()
                        var lastDrawnX = down.position.x
                        var lastDrawnY = down.position.y

                        fun appendPoint(position: Offset) {
                            val nx = (position.x / width).coerceIn(0f, 1f)
                            val ny = (position.y / height).coerceIn(0f, 1f)
                            val px = nx * width
                            val py = ny * height
                            if (points.isEmpty() || hypot(px - lastDrawnX, py - lastDrawnY) >= 1.5f) {
                                if (points.size < 800) {
                                    points.add(QuickNotePoint(nx, ny))
                                    lastDrawnX = px
                                    lastDrawnY = py
                                }
                            }
                        }

                        appendPoint(down.position)
                        activeColorArgb = strokeColor
                        activePoints = points.toList()
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            appendPoint(change.position)
                            activePoints = points.toList()
                            change.consume()
                            if (!change.pressed) break
                        }

                        if (points.isNotEmpty()) {
                            val stroke = QuickNoteStroke(
                                colorArgb = strokeColor,
                                widthDp = 3.5f,
                                points = points.toList(),
                            )
                            onChangeState.value(noteState.value.strokes + stroke)
                        }
                        activePoints = emptyList()
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            note.strokes.forEach { stroke -> drawQuickStroke(stroke, 1f) }
            if (activePoints.isNotEmpty()) {
                drawQuickStroke(
                    stroke = QuickNoteStroke(
                        colorArgb = activeColorArgb,
                        widthDp = 3.5f,
                        points = activePoints,
                    ),
                    alpha = 0.92f,
                )
            }
        }
    }
}

private fun DrawScope.drawQuickStroke(
    stroke: QuickNoteStroke,
    alpha: Float,
) {
    val points = stroke.points
    if (points.isEmpty()) return
    val path = Path().apply {
        val first = Offset(points.first().x * size.width, points.first().y * size.height)
        moveTo(first.x, first.y)
        if (points.size == 1) {
            lineTo(first.x + 0.01f, first.y)
        } else {
            points.drop(1).forEach { point ->
                lineTo(point.x * size.width, point.y * size.height)
            }
        }
    }
    drawPath(
        path = path,
        color = Color(stroke.colorArgb).copy(alpha = alpha),
        style = Stroke(
            width = stroke.widthDp.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}
