package frqme.isa.nori.settings

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** True when Nori currently owns the HOME role. */
fun isNoriDefaultLauncher(context: Context): Boolean {
    val roleManager = context.getSystemService(RoleManager::class.java)
    if (roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true) return true

    // Some OEM builds do not report the role even when Nori is the home app.
    val home = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_HOME)
        .resolveActivity(context.packageManager)
    return home?.packageName == context.packageName
}

/**
 * Opens the default-home picker. HOME_SETTINGS goes straight to the "Default
 * home app" chooser on current Android; Manage Default Apps is the OEM-safe
 * fallback. RoleManager is used above to detect the held role, but its request
 * intent needs a startActivityForResult caller and silently aborts here, so we
 * deliberately avoid it.
 */
fun openDefaultLauncherSettings(context: Context): Boolean {
    val candidates = listOf(
        Intent("android.settings.HOME_SETTINGS"),
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )

    candidates.forEach { intent ->
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) != null) {
            runCatching { context.startActivity(intent) }.getOrNull()
            return true
        }
    }
    return false
}
