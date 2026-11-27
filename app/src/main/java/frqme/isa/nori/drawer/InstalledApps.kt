package frqme.isa.nori.drawer

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Loads launcher activities off the main thread. Package manager label/icon
 * lookups for every installed app are the main source of drawer jank, so they
 * happen once in the background and only for unique packages.
 */
@Composable
fun rememberInstalledApps(): List<AppInfo> {
    val context = LocalContext.current
    return produceState(initialValue = emptyList<AppInfo>(), key1 = context) {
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
                        label to AppInfo(
                            label = label,
                            packageName = resolveInfo.activityInfo.packageName,
                            className = resolveInfo.activityInfo.name,
                            icon = resolveInfo.loadIcon(pm),
                        )
                    }.getOrNull()
                }
                .sortedBy { it.first.lowercase(Locale.getDefault()) }
                .map { it.second }
        }
    }.value
}
