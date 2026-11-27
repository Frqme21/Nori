package frqme.isa.nori.drawer

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import java.util.Locale

data class AppInfo(
    val label: String,
    val packageName: String,
    val className: String,
    val icon: Drawable,
) {
    val searchKey: String = "$label $packageName".lowercase(Locale.getDefault())
}

fun launchApp(context: Context, app: AppInfo) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName(app.packageName, app.className))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
