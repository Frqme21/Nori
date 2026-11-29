package frqme.isa.nori.notes

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject

/** A single point in a drawing stroke, normalised to the canvas bounds. */
data class QuickNotePoint(
    val x: Float,
    val y: Float,
)

/** One freehand stroke. Normalised points survive panel resizes and rotation. */
data class QuickNoteStroke(
    val colorArgb: Int,
    val widthDp: Float,
    val points: List<QuickNotePoint>,
)

/** Local quick-note content. Never bundled into a `.nori` theme export. */
data class QuickNote(
    val text: String = "",
    val colorArgb: Int = DEFAULT_QUICK_NOTE_COLOR,
    val strokes: List<QuickNoteStroke> = emptyList(),
)

private const val DEFAULT_QUICK_NOTE_COLOR = 0xFFFFFFFF.toInt()
private const val PREF_NAME = "nori_quick_note"
private const val KEY_NOTE = "note"
private const val MAX_TEXT_LENGTH = 4000
private const val MAX_STROKES = 120
private const val MAX_POINTS_PER_STROKE = 800

class QuickNoteStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    var saved by mutableStateOf(load())
        private set

    private fun load(): QuickNote {
        val raw = prefs.getString(KEY_NOTE, null) ?: return QuickNote()
        return runCatching {
            val obj = JSONObject(raw)
            val strokesArray = obj.optJSONArray("strokes") ?: JSONArray()
            val strokes = (0 until strokesArray.length()).mapNotNull { i ->
                val strokeObj = strokesArray.optJSONObject(i) ?: return@mapNotNull null
                val pointsArray = strokeObj.optJSONArray("points") ?: JSONArray()
                val points = (0 until pointsArray.length()).mapNotNull { p ->
                    val point = pointsArray.optJSONObject(p) ?: return@mapNotNull null
                    QuickNotePoint(
                        x = point.optDouble("x", 0.0).toFloat().coerceIn(0f, 1f),
                        y = point.optDouble("y", 0.0).toFloat().coerceIn(0f, 1f),
                    )
                }
                if (points.isEmpty()) return@mapNotNull null
                QuickNoteStroke(
                    colorArgb = strokeObj.optInt("color", DEFAULT_QUICK_NOTE_COLOR),
                    widthDp = strokeObj.optDouble("width", 3.5).toFloat().coerceIn(1f, 12f),
                    points = points.take(MAX_POINTS_PER_STROKE),
                )
            }
            QuickNote(
                text = obj.optString("text", "").take(MAX_TEXT_LENGTH),
                colorArgb = obj.optInt("color", DEFAULT_QUICK_NOTE_COLOR),
                strokes = strokes.takeLast(MAX_STROKES),
            )
        }.getOrDefault(QuickNote())
    }

    fun save(note: QuickNote) {
        val next = QuickNote(
            text = note.text.take(MAX_TEXT_LENGTH),
            colorArgb = note.colorArgb,
            strokes = note.strokes.takeLast(MAX_STROKES),
        )
        prefs.edit().putString(KEY_NOTE, next.toJson().toString()).apply()
        saved = next
    }

    private fun QuickNote.toJson(): JSONObject = JSONObject()
        .put("text", text)
        .put("color", colorArgb)
        .put("strokes", JSONArray().apply {
            strokes.forEach { stroke ->
                put(
                    JSONObject()
                        .put("color", stroke.colorArgb)
                        .put("width", stroke.widthDp.toDouble())
                        .put("points", JSONArray().apply {
                            stroke.points.forEach { point ->
                                put(JSONObject().put("x", point.x.toDouble()).put("y", point.y.toDouble()))
                            }
                        }),
                )
            }
        })
}

@Composable
fun rememberQuickNoteStore(): QuickNoteStore {
    val context = LocalContext.current
    return remember(context) { QuickNoteStore(context) }
}
