package frqme.isa.nori.drawer

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.ColorUtils
import frqme.isa.nori.iconpack.IconPackLoader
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
    iconCornerRadiusPx: Float = 0f,
    iconPackPackage: String? = null,
): List<AppInfo> {
    val context = LocalContext.current
    val px = iconPx.coerceAtLeast(1)
    // Keep the previous list on screen while a reload runs: produceState
    // resets to its initial empty value on every key change, which would
    // briefly blank the dock and drawer when the wallpaper changes.
    val apps = remember { mutableStateOf(emptyList<AppInfo>()) }
    LaunchedEffect(context, px, themedColor, iconCornerRadiusPx, iconPackPackage) {
        apps.value = withContext(Dispatchers.IO) {
            val loader = iconPackPackage?.let { runCatching { IconPackLoader(context, it) }.getOrNull() }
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
                        val packageName = resolveInfo.activityInfo.packageName
                        val className = resolveInfo.activityInfo.name
                        val drawableName = loader?.drawableNameFor(packageName, className)
                        val isAdaptive = drawable is AdaptiveIconDrawable
                        val adaptiveBg = if (drawable is AdaptiveIconDrawable) {
                            drawable.background?.let { bg ->
                                val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
                                bg.bounds = Rect(0, 0, px, px)
                                bg.draw(Canvas(bmp))
                                bmp.asImageBitmap()
                            }
                        } else null
                        val adaptiveFg = if (drawable is AdaptiveIconDrawable) {
                            drawable.foreground?.let { fg ->
                                val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
                                fg.bounds = Rect(0, 0, px, px)
                                fg.draw(Canvas(bmp))
                                bmp.asImageBitmap()
                            }
                        } else null
                        label to AppInfo(
                            label = label,
                            packageName = packageName,
                            className = className,
                            icon = rasterize(drawable, px),
                            themedIcon = themedIcon(drawable, px, themedColor, iconCornerRadiusPx),
                            packIcon = drawableName?.let { loader.icon(it, px) },
                            isAdaptive = isAdaptive,
                            adaptiveBackground = adaptiveBg,
                            adaptiveForeground = adaptiveFg,
                            category = AppCategories.from(
                                packageName,
                                resolveInfo.activityInfo.applicationInfo,
                            ),
                        )
                    }.getOrNull()
                }
                .sortedBy { it.first.lowercase(Locale.getDefault()) }
                .map { it.second }
        }
    }
    return apps.value
}

internal fun rasterize(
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
    cornerRadiusPx: Float,
): ImageBitmap? {
    val mono = (drawable as? AdaptiveIconDrawable)?.monochrome ?: return null
    val foreground = ColorUtils.blendARGB(themedColor, Color.WHITE, 0.32f)
    val background = ColorUtils.blendARGB(themedColor, Color.BLACK, 0.76f)
    return runCatching {
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Draw the themed layer into our own rounded mask so the corner
        // radius is adjustable instead of fixed to the device's icon shape.
        val bounds = RectF(0f, 0f, px.toFloat(), px.toFloat())
        val mask = Path().apply {
            addRoundRect(bounds, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        }
        canvas.clipPath(mask)
        canvas.drawColor(background)
        val tintedForeground = mono.mutate().also {
            it.setTint(foreground)
            it.bounds = Rect(0, 0, px, px)
        }
        tintedForeground.draw(canvas)
        bitmap.asImageBitmap()
    }.getOrNull()
}
