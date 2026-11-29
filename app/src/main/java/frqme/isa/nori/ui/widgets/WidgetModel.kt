package frqme.isa.nori.ui.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import frqme.isa.nori.homeicons.normalizeHomePage
import java.util.UUID

/** Home-screen grid. Widgets occupy whole cells and snap when moved. */
const val WIDGET_COLUMNS = 4
const val WIDGET_ROWS = 5
const val MAX_WIDGET_HEIGHT = 3

/** How the visualizer widget draws its live spectrum. */
enum class VisualizerShape(val label: String) {
    BARS("Bars"),
    MIRROR("Mirror"),
    WAVE("Wave"),
}

/** What sits behind the spectrum. */
enum class VisualizerBackground(val label: String) {
    GLOW("Glow"),
    NONE("Transparent"),
}

enum class WidgetShape(val label: String) {
    SOFT("Soft"),
    SQUARE("Square"),
    PILL("Pill"),
}

/** Which search experience a Search widget opens. */
enum class SearchMode(val label: String) {
    APPS("App Search"),
    GOOGLE("Google Search"),
}

enum class WidgetType(
    val title: String,
    val description: String,
    val defaultWidth: Int,
    val defaultHeight: Int,
    val minWidth: Int,
    val minHeight: Int,
    val maxHeight: Int = MAX_WIDGET_HEIGHT,
    val defaultShape: WidgetShape = WidgetShape.SOFT,
) {
    CLOCK("Clock", "Paper, Material 3 or glass", 2, 1, 2, 1),
    MEDIA("Media", "Now playing controls", 2, 2, 2, 2),
    SHORTCUTS("Shortcuts", "Four pinned apps", 2, 1, 2, 1),
    VISUALIZER("Visualizer", "Live system audio", 2, 2, 2, 1),
    SEARCH(
        "Search",
        "App or Google search",
        4, 1, 2, 1,
        maxHeight = 1,
        defaultShape = WidgetShape.PILL,
    ),
    EXTERNAL(
        "System / App Widgets",
        "Installed Android widgets",
        2, 2, 1, 1,
    ),
}

enum class ClockTheme(val label: String) {
    PAPER("Paper"),
    MATERIAL("Material 3"),
    GLASS("Glass"),
}

data class WidgetItem(
    val id: String = UUID.randomUUID().toString(),
    val type: WidgetType,
    val column: Int,
    val row: Int,
    val width: Int,
    val height: Int,
    val shape: WidgetShape = WidgetShape.SOFT,
    /** Corner softness in dp, used by Soft and Square shapes. */
    val cornerRadius: Float = 20f,
    val clockTheme: ClockTheme = ClockTheme.PAPER,
    /** Scales only the clock typography, never the widget frame. */
    val clockScale: Float = 1f,
    /** Haze-blurs a compact plate around the clock face, not the widget frame. */
    val clockGlass: Boolean = false,
    val clockBlur: Float = 16f,
    val showTime: Boolean = true,
    val showDate: Boolean = true,
    val showSeconds: Boolean = false,
    val showArtwork: Boolean = true,
    val showMediaInfo: Boolean = true,
    val showMediaControls: Boolean = true,
    val showShortcutLabels: Boolean = false,
    /** Explicit shortcut apps. Empty falls back to the dock apps. */
    val shortcutPackages: List<String> = emptyList(),
    val visualizerShape: VisualizerShape = VisualizerShape.BARS,
    val visualizerBackground: VisualizerBackground = VisualizerBackground.GLOW,
    /** Search widget only: which search experience its tap opens. */
    val searchMode: SearchMode = SearchMode.APPS,
    /** Search widget only: draw a thin active-accent outline. */
    val showAccentBorder: Boolean = true,
    /** EXTERNAL widget only: AppWidgetHost id allocated for this instance. */
    val appWidgetId: Int = -1,
    /** Home page index. Missing values in old saved layouts load as 0. */
    val page: Int = 0,
)

fun WidgetItem.clamped(): WidgetItem {
    val w = width.coerceIn(type.minWidth, WIDGET_COLUMNS)
    val h = height.coerceIn(type.minHeight, type.maxHeight)
    return copy(
        width = w,
        height = h,
        column = column.coerceIn(0, WIDGET_COLUMNS - w),
        row = row.coerceIn(0, WIDGET_ROWS - h),
        cornerRadius = cornerRadius.coerceIn(0f, 40f),
        clockScale = clockScale.coerceIn(0.6f, 1.8f),
        clockBlur = clockBlur.coerceIn(6f, 30f),
        page = normalizeHomePage(page),
    )
}

internal fun overlaps(a: WidgetItem, b: WidgetItem): Boolean =
    a.page == b.page &&
        a.column < b.column + b.width &&
        a.column + a.width > b.column &&
        a.row < b.row + b.height &&
        a.row + a.height > b.row

internal fun fits(item: WidgetItem, others: List<WidgetItem>): Boolean =
    item.column >= 0 && item.row >= 0 &&
        item.column + item.width <= WIDGET_COLUMNS &&
        item.row + item.height <= WIDGET_ROWS &&
        others.none { it.id != item.id && overlaps(it, item) }

/** First free slot for a new widget, scanning top-left to bottom-right. */
fun nextFreePosition(
    type: WidgetType,
    items: List<WidgetItem>,
    page: Int = 0,
): Pair<Int, Int>? {
    val w = type.defaultWidth.coerceIn(type.minWidth, WIDGET_COLUMNS)
    val h = type.defaultHeight.coerceIn(type.minHeight, MAX_WIDGET_HEIGHT)
    val targetPage = normalizeHomePage(page)
    for (row in 0..WIDGET_ROWS - h) {
        for (column in 0..WIDGET_COLUMNS - w) {
            val probe = WidgetItem(
                type = type,
                column = column,
                row = row,
                width = w,
                height = h,
                page = targetPage,
            )
            if (fits(probe, items)) return column to row
        }
    }
    return null
}

private val DEFAULT_WIDGETS = listOf(
    WidgetItem(
        type = WidgetType.CLOCK,
        column = 1,
        row = 0,
        width = 2,
        height = 1,
        clockTheme = ClockTheme.PAPER,
    ),
)

/** Widget layout is stored as plain JSON so no serialization plugin is needed. */
class WidgetSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("nori_widgets", Context.MODE_PRIVATE)

    var saved by mutableStateOf(load())
        private set

    private fun load(): List<WidgetItem> {
        val raw = prefs.getString("items", null) ?: return DEFAULT_WIDGETS
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val obj = array.optJSONObject(index) ?: return@mapNotNull null
                // Old Battery/Note widgets are dropped instead of mutating
                // into a surprise Clock after the catalog was trimmed.
                val type = runCatching {
                    WidgetType.valueOf(obj.optString("type", WidgetType.CLOCK.name))
                }.getOrNull() ?: return@mapNotNull null
                WidgetItem(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    type = type,
                    column = obj.optInt("column", 0),
                    row = obj.optInt("row", 0),
                    width = obj.optInt("width", type.defaultWidth),
                    height = obj.optInt("height", type.defaultHeight),
                    shape = runCatching {
                        WidgetShape.valueOf(obj.optString("shape", WidgetShape.SOFT.name))
                    }.getOrDefault(WidgetShape.SOFT),
                    cornerRadius = obj.optDouble("cornerRadius", 20.0).toFloat(),
                    clockTheme = runCatching {
                        ClockTheme.valueOf(obj.optString("clockTheme", ClockTheme.PAPER.name))
                    }.getOrDefault(ClockTheme.PAPER),
                    clockScale = obj.optDouble("clockScale", 1.0).toFloat(),
                    clockGlass = obj.optBoolean("clockGlass", false),
                    clockBlur = obj.optDouble("clockBlur", 16.0).toFloat(),
                    showTime = obj.optBoolean("showTime", true),
                    showDate = obj.optBoolean("showDate", true),
                    showSeconds = obj.optBoolean("showSeconds", false),
                    showArtwork = obj.optBoolean("showArtwork", true),
                    showMediaInfo = obj.optBoolean("showMediaInfo", true),
                    showMediaControls = obj.optBoolean("showMediaControls", true),
                    showShortcutLabels = obj.optBoolean("showShortcutLabels", false),
                    shortcutPackages = obj.optJSONArray("shortcutPackages")
                        ?.let { array ->
                            (0 until array.length())
                                .map { array.optString(it) }
                                .filter { it.isNotBlank() }
                                .distinct()
                                .take(4)
                        }
                        ?: emptyList(),
                    visualizerShape = runCatching {
                        VisualizerShape.valueOf(
                            obj.optString("visualizerShape", VisualizerShape.BARS.name),
                        )
                    }.getOrDefault(VisualizerShape.BARS),
                    visualizerBackground = runCatching {
                        VisualizerBackground.valueOf(
                            obj.optString("visualizerBackground", VisualizerBackground.GLOW.name),
                        )
                    }.getOrDefault(VisualizerBackground.GLOW),
                    searchMode = runCatching {
                        SearchMode.valueOf(obj.optString("searchMode", SearchMode.APPS.name))
                    }.getOrDefault(SearchMode.APPS),
                    showAccentBorder = obj.optBoolean("showAccentBorder", true),
                    appWidgetId = obj.optInt("appWidgetId", -1),
                    page = obj.optInt("page", 0),
                ).clamped().takeIf { it.type != WidgetType.EXTERNAL || it.appWidgetId >= 0 }
            }
        }.getOrDefault(DEFAULT_WIDGETS)
    }

    fun save(items: List<WidgetItem>) {
        val next = items.map { it.clamped() }
        val array = JSONArray()
        next.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("type", item.type.name)
                    .put("column", item.column)
                    .put("row", item.row)
                    .put("width", item.width)
                    .put("height", item.height)
                    .put("shape", item.shape.name)
                    .put("cornerRadius", item.cornerRadius.toDouble())
                    .put("clockTheme", item.clockTheme.name)
                    .put("clockScale", item.clockScale.toDouble())
                    .put("clockGlass", item.clockGlass)
                    .put("clockBlur", item.clockBlur.toDouble())
                    .put("showTime", item.showTime)
                    .put("showDate", item.showDate)
                    .put("showSeconds", item.showSeconds)
                    .put("showArtwork", item.showArtwork)
                    .put("showMediaInfo", item.showMediaInfo)
                    .put("showMediaControls", item.showMediaControls)
                    .put("showShortcutLabels", item.showShortcutLabels)
                    .put("shortcutPackages", JSONArray(item.shortcutPackages))
                    .put("visualizerShape", item.visualizerShape.name)
                    .put("visualizerBackground", item.visualizerBackground.name)
                    .put("searchMode", item.searchMode.name)
                    .put("showAccentBorder", item.showAccentBorder)
                    .put("appWidgetId", item.appWidgetId)
                    .put("page", item.page),
            )
        }
        prefs.edit().putString("items", array.toString()).apply()
        saved = next
    }
}

@Composable
fun rememberWidgetSettingsStore(): WidgetSettingsStore {
    val context = LocalContext.current
    return remember(context) { WidgetSettingsStore(context) }
}
