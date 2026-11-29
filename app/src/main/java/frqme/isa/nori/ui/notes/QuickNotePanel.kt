package frqme.isa.nori.ui.notes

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import frqme.isa.nori.notes.QuickNote
import frqme.isa.nori.notes.QuickNotePoint
import frqme.isa.nori.notes.QuickNoteStroke
import frqme.isa.nori.notes.rememberQuickNoteStore
import frqme.isa.nori.ui.glass.NoriGlassCard
import kotlin.math.hypot

private enum class QuickNoteMode { WRITE, DRAW }

private val CanvasShape = RoundedCornerShape(20.dp)

/**
 * Compact side sheet for capturing an idea without leaving the home screen.
 * Content is saved locally by [rememberQuickNoteStore] and is deliberately not
 * part of `.nori` exports.
 */
@Composable
fun QuickNotePanel(
    sideFromLeft: Boolean,
    hazeState: HazeState?,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val store = rememberQuickNoteStore()
    val note = store.saved
    var mode by remember { mutableStateOf(QuickNoteMode.WRITE) }
    var clearArmed by remember { mutableStateOf(false) }

    LaunchedEffect(note) { clearArmed = false }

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
    val selectedColor = Color(note.colorArgb)

    fun update(next: QuickNote) = store.save(next)

    Box(Modifier.fillMaxSize()) {
        // A soft scrim keeps focus on the panel without hiding the wallpaper.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )

        BoxWithConstraints(
            Modifier
                .align(if (sideFromLeft) Alignment.CenterStart else Alignment.CenterEnd)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp),
        ) {
            val panelWidth = minOf(maxWidth * 0.9f, 340.dp)
            val panelShape = if (sideFromLeft) {
                RoundedCornerShape(0.dp, 28.dp, 28.dp, 0.dp)
            } else {
                RoundedCornerShape(28.dp, 0.dp, 0.dp, 28.dp)
            }

            NoriGlassCard(
                hazeState = hazeState,
                shape = panelShape,
                tint = Color(0xFF0B101B),
                opacity = 0.52f,
                blurRadius = 24.dp,
                accent = accent,
                modifier = Modifier
                    .width(panelWidth)
                    .height(maxHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(Modifier.fillMaxSize().padding(18.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "Quick note",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Saved on this device",
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 10.sp,
                            )
                        }
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "×",
                                color = Color.White.copy(alpha = 0.82f),
                                fontSize = 20.sp,
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoteModeChip(
                            label = "Write",
                            active = mode == QuickNoteMode.WRITE,
                            accent = accent,
                            onClick = { mode = QuickNoteMode.WRITE },
                        )
                        NoteModeChip(
                            label = "Draw",
                            active = mode == QuickNoteMode.DRAW,
                            accent = accent,
                            onClick = { mode = QuickNoteMode.DRAW },
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "INK COLOR",
                        color = Color.White.copy(alpha = 0.42f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        palette.forEach { color ->
                            val isSelected = color.toArgb() == note.colorArgb
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.75.dp,
                                        color = if (isSelected) accent else Color.White.copy(alpha = 0.2f),
                                        shape = CircleShape,
                                    )
                                    .clickable { update(note.copy(colorArgb = color.toArgb())) },
                            )
                        }
                    }

                    Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 16.dp)) {
                        when (mode) {
                            QuickNoteMode.WRITE -> BasicTextField(
                                value = note.text,
                                onValueChange = { value -> update(note.copy(text = value)) },
                                maxLines = Int.MAX_VALUE,
                                cursorBrush = SolidColor(selectedColor),
                                textStyle = TextStyle(
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CanvasShape)
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), CanvasShape)
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                                decorationBox = { inner ->
                                    if (note.text.isEmpty()) {
                                        Text(
                                            text = "Drop an idea here...",
                                            color = Color.White.copy(alpha = 0.34f),
                                            fontSize = 14.sp,
                                        )
                                    }
                                    inner()
                                },
                            )

                            QuickNoteMode.DRAW -> QuickNoteDrawingSurface(
                                note = note,
                                selectedColor = selectedColor,
                                onStrokesChange = { strokes -> update(note.copy(strokes = strokes)) },
                            )
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Undo",
                            color = if (note.strokes.isEmpty()) {
                                Color.White.copy(alpha = 0.28f)
                            } else {
                                Color.White.copy(alpha = 0.78f)
                            },
                            fontSize = 12.sp,
                            modifier = Modifier.clickable(enabled = note.strokes.isNotEmpty()) {
                                update(note.copy(strokes = note.strokes.dropLast(1)))
                            },
                        )
                        Text(
                            text = if (clearArmed) "Tap again to clear" else "Clear all",
                            color = if (clearArmed) Color(0xFFFFB4AB) else Color.White.copy(alpha = 0.58f),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                if (clearArmed) {
                                    update(QuickNote(colorArgb = note.colorArgb))
                                } else {
                                    clearArmed = true
                                }
                            },
                        )
                        Text(
                            text = "Done",
                            color = accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable(onClick = onDismiss),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteModeChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
            .border(
                0.75.dp,
                if (active) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                RoundedCornerShape(50),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (active) Color.White else Color.White.copy(alpha = 0.62f),
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun QuickNoteDrawingSurface(
    note: QuickNote,
    selectedColor: Color,
    onStrokesChange: (List<QuickNoteStroke>) -> Unit,
) {
    val noteState = rememberUpdatedState(note)
    val colorState = rememberUpdatedState(selectedColor)
    val onChangeState = rememberUpdatedState(onStrokesChange)
    var activePoints by remember { mutableStateOf(emptyList<QuickNotePoint>()) }
    var activeColorArgb by remember { mutableStateOf(note.colorArgb) }

    Box(
        Modifier
            .fillMaxSize()
            .clip(CanvasShape)
            .background(Color.White.copy(alpha = 0.05f))
            .border(0.75.dp, Color.White.copy(alpha = 0.12f), CanvasShape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val downEvent = awaitPointerEvent()
                        val down = downEvent.changes.firstOrNull { it.pressed && !it.isConsumed }
                            ?: continue
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        val height = size.height.toFloat().coerceAtLeast(1f)
                        val strokeColor = colorState.value.toArgb()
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
            note.strokes.forEach { stroke ->
                drawQuickStroke(stroke, stroke.colorArgb, 1f)
            }
            if (activePoints.isNotEmpty()) {
                drawQuickStroke(
                    stroke = QuickNoteStroke(
                        colorArgb = activeColorArgb,
                        widthDp = 3.5f,
                        points = activePoints,
                    ),
                    colorArgb = activeColorArgb,
                    alpha = 0.92f,
                )
            }
        }
    }
}

private fun DrawScope.drawQuickStroke(
    stroke: QuickNoteStroke,
    colorArgb: Int,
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
        color = Color(colorArgb).copy(alpha = alpha),
        style = Stroke(
            width = stroke.widthDp.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}
