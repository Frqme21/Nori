package frqme.isa.nori.drawer

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Loads launcher activities and rasterizes their icons off the main thread.
 * Called from the root so the work is finished before the user first drags
 * the drawer open.
 */
@Composable
fun rememberInstalledApps(iconPx: Int): List<AppInfo> {
    val context = LocalContext.current
    val px = iconPx.coerceAtLeast(1)
    return produceState(initialValue = emptyList<AppInfo>(), key1 = context, key2 = px) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN, null)
                .addCategory(Intent.CATEGORY_LAUNCHER)

            pm.queryIntentActivities(launcher, 0)
                .groupBy { it.activityInfo.packageName }
                .values
                .mapNotNull { it.firstOrNull() }
                .mapNotNull { resolveInfo ->
                    runCatching {
                        val label = resolveInfo.loadLabel(pm).toString()
                        val drawable = resolveInfo.loadIcon(pm)
                        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
                        drawable.bounds = Rect(0, 0, px, px)
                        drawable.draw(Canvas(bitmap))
                        label to AppInfo(
                            label = label,
                            packageName = resolveInfo.activityInfo.packageName,
                            className = resolveInfo.activityInfo.name,
                            icon = bitmap.asImageBitmap(),
                        )
                    }.getOrNull()
                }
                .sortedBy { it.first.lowercase(Locale.getDefault()) }
                .map { it.second }
        }
    }.value
}
