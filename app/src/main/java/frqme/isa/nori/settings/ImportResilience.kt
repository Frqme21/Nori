package frqme.isa.nori.settings

import android.content.Context
import android.content.Intent
import frqme.isa.nori.homeicons.HomeIconItem
import frqme.isa.nori.ui.home.DockSettings
import frqme.isa.nori.ui.home.clamped

/** Launchable packages on this device, including system apps. */
fun installedLauncherPackages(context: Context): Set<String> {
    val launcher = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
    return context.packageManager.queryIntentActivities(launcher, 0)
        .map { it.activityInfo.packageName }
        .toSet()
}

/**
 * Imported icons must point at apps that actually exist here. A folder with no
 * installed apps left is dropped entirely; partially populated folders survive.
 */
fun sanitizeImportedIcons(
    items: List<HomeIconItem>,
    installed: Set<String>,
): List<HomeIconItem> = items.mapNotNull { item ->
    when {
        item.isFolder -> {
            val packages = item.folderPackages
                .filter { it in installed }
                .distinct()
            if (packages.isEmpty()) null else item.copy(folderPackages = packages)
        }
        item.packageName in installed -> item
        else -> null
    }
}

private val DOCK_FALLBACKS = listOf(
    listOf(
        "com.google.android.dialer",
        "com.android.dialer",
        "com.android.phone",
        "com.google.android.GoogleDialer",
    ),
    listOf(
        "com.google.android.apps.messaging",
        "com.android.messaging",
        "com.samsung.android.messaging",
        "com.motorola.messaging",
        "com.android.sms",
    ),
    listOf(
        "com.android.chrome",
        "com.google.android.chrome",
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.opera.browser",
        "com.google.android.gms",
    ),
    listOf(
        "com.nothing.camera",
        "com.android.camera2",
        "com.google.android.GoogleCamera",
        "com.android.camera",
    ),
)

/**
 * Keeps the imported dock close to its original theme, then fills every dead
 * or empty slot with installed dialer/messages/browser/camera apps. Any last
 * empty slots use other installed apps so a theme never shows blank icons.
 */
fun resolveImportedDock(context: Context, imported: DockSettings): DockSettings {
    val installed = installedLauncherPackages(context)
    val slots = imported.slotCount.coerceIn(3, 6)
    val packages = imported.packages
        .filter { it in installed }
        .distinct()
        .take(slots)
        .toMutableList()

    DOCK_FALLBACKS.forEach { candidates ->
        if (packages.size >= slots) return@forEach
        candidates.firstOrNull { it in installed && it !in packages }?.let(packages::add)
    }

    if (packages.size < slots) {
        installed.filter { it !in packages }.take(slots - packages.size).let(packages::addAll)
    }

    return imported.copy(packages = packages, slotCount = slots).clamped()
}
