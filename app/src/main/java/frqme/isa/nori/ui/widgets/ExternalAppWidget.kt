package frqme.isa.nori.ui.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.util.SizeF
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.viewinterop.AndroidView
import frqme.isa.nori.R

/**
 * Hosts a real Android AppWidget inside a Nori grid cell. The size handed to
 * the provider is the cell span in dp, so responsive widgets can lay out for a
 * 2x2 slot just as they would on a stock launcher.
 */
@Composable
internal fun ExternalAppWidget(
    item: WidgetItem,
    size: DpSize,
    host: AppWidgetHost,
) {
    val context = LocalContext.current
    val appWidgetId = item.appWidgetId
    // AppWidgetHostView is tied to an id; force a fresh view when it changes.
    key(appWidgetId) {
        AndroidView(
            modifier = Modifier,
            factory = { ctx ->
                val info = runCatching {
                    AppWidgetManager.getInstance(ctx).getAppWidgetInfo(appWidgetId)
                }.getOrNull()
                if (info == null) {
                    TextView(ctx).apply {
                        text = ctx.getString(R.string.widget_unavailable)
                        setTextColor(android.graphics.Color.WHITE)
                        textSize = 12f
                    }
                } else {
                    runCatching { host.createView(ctx, appWidgetId, info) }.getOrNull()
                        ?: TextView(ctx).apply {
                            text = ctx.getString(R.string.widget_unavailable)
                            setTextColor(android.graphics.Color.WHITE)
                            textSize = 12f
                        }
                }.apply {
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { view ->
                if (view is AppWidgetHostView) {
                    val width = size.width.value.coerceAtLeast(1f)
                    val height = size.height.value.coerceAtLeast(1f)
                    runCatching {
                        view.updateAppWidgetSize(Bundle(), listOf(SizeF(width, height)))
                    }
                }
            },
        )
    }
}
