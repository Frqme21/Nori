package frqme.isa.nori.drawer

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Loads launcher activities once per composition with the package manager. */
@Composable
fun rememberInstalledApps(): List<AppInfo> {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(emptyList<AppInfo>()) }

    DisposableEffect(context) {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = pm.queryIntentActivities(launcher, 0)
            .mapNotNull { resolveInfo ->
                runCatching {
                    AppInfo(
                        label = resolveInfo.loadLabel(pm).toString(),
                        packageName = resolveInfo.activityInfo.packageName,
                        className = resolveInfo.activityInfo.name,
                        icon = resolveInfo.loadIcon(pm),
                    )
                }.getOrNull()
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
        onDispose { }
    }

    return apps
}
