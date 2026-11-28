package frqme.isa.nori.drawer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.ImageBitmap
import frqme.isa.nori.settings.IconPackStyle
import java.util.Locale

data class AppInfo(
    val label: String,
    val packageName: String,
    val className: String,
    // Pre-rasterized off the main thread so composing the grid never stalls.
    val icon: ImageBitmap,
    /** Wallpaper-tinted icon built from the app's monochrome layer, if it has one. */
    val themedIcon: ImageBitmap? = null,
    /** Icon supplied by the selected third-party icon pack, if it has one. */
    val packIcon: ImageBitmap? = null,
    val isAdaptive: Boolean = false,
    val adaptiveBackground: ImageBitmap? = null,
    val adaptiveForeground: ImageBitmap? = null,
    val category: AppCategory = AppCategory.TOOLS,
) {
    val searchKey: String = "$label $packageName".lowercase(Locale.getDefault())

    fun displayIcon(pack: IconPackStyle, packPackage: String?): ImageBitmap = when {
        packPackage != null -> packIcon ?: icon
        pack == IconPackStyle.THEMED -> themedIcon ?: icon
        else -> icon
    }
}

fun launchApp(context: Context, app: AppInfo) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName(app.packageName, app.className))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
