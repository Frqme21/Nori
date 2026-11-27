package frqme.isa.nori.drawer

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Loads launcher activities and rasterizes their icons off the main thread.
 * Called from the root so the work is finished before the user first drags
 * the drawer open. "Themed" icons are built from the app's own monochrome
 * layer, so apps without one simply keep their normal icon.
 */
@Composable
fun rememberInstalledApps(
    iconPx: Int,
    themedColor: Int = Color.WHITE,
): List<AppInfo> {
    val context = LocalContext.current
    val px = iconPx.coerceAtLeast(1)
    // Keep the previous list on screen while a reload runs: produceState
    // resets to its initial empty value on every key change, which would
    // briefly blank the dock and drawer when the wallpaper changes.
    val apps = remember { mutableStateOf(emptyList<AppInfo>()) }
    LaunchedEffect(context, px, themedColor) {
        apps.value = withContext(Dispatchers.IO) {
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
                        label to AppInfo(
                            label = label,
                            packageName = resolveInfo.activityInfo.packageName,
                            className = resolveInfo.activityInfo.name,
                            icon = rasterize(drawable, px),
                            themedIcon = themedIcon(drawable, px, themedColor),
                        )
                    }.getOrNull()
                }
                .sortedBy { it.first.lowercase(Locale.getDefault()) }
                .map { it.second }
        }
    }
    return apps.value
}

private fun rasterize(
    drawable: Drawable,
    px: Int,
): ImageBitmap {
    val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    drawable.bounds = Rect(0, 0, px, px)
    drawable.draw(Canvas(bitmap))
    return bitmap.asImageBitmap()
}

private fun themedIcon(
    drawable: Drawable,
    px: Int,
    themedColor: Int,
): ImageBitmap? {
    val mono = (drawable as? AdaptiveIconDrawable)?.monochrome ?: return null
    val foreground = ColorUtils.blendARGB(themedColor, Color.WHITE, 0.32f)
    val background = ColorUtils.blendARGB(themedColor, Color.BLACK, 0.76f)
    val tintedForeground = mono.mutate().also { it.setTint(foreground) }
    val themed = AdaptiveIconDrawable(ColorDrawable(background), tintedForeground)
    return runCatching { rasterize(themed, px) }.getOrNull()
}
