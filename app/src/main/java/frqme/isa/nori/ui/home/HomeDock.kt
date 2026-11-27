package frqme.isa.nori.ui.home

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

/**
 * Default pinned dock. Package order is a preference list so the same slot
 * still works on devices that use a different camera or dialer package.
 */
private data class DockSlot(
    val label: String,
    val packageNames: List<String>,
)

private data class DockApp(
    val label: String,
    val intent: Intent,
    val icon: Drawable,
)

private val DEFAULT_DOCK_SLOTS = listOf(
    DockSlot(
        label = "Camera",
        packageNames = listOf(
            "com.nothing.camera",
            "com.android.camera2",
            "com.google.android.GoogleCamera",
            "com.android.camera",
        ),
    ),
    DockSlot("Discord", listOf("com.discord")),
    DockSlot(
        label = "Phone",
        packageNames = listOf(
            "com.google.android.dialer",
            "com.android.dialer",
            "com.android.phone",
        ),
    ),
    DockSlot("WhatsApp", listOf("com.whatsapp")),
)

/**
 * Frosted pinned dock. Icons are real launcher icons; the whole pill scales
 * and tilts with the home layer while the wallpaper belt is open.
 */
@Composable
fun HomeDock(
    modifier: Modifier = Modifier,
    onBounds: (Rect) -> Unit = {},
) {
    val context = LocalContext.current
    val apps = remember(context) { resolveDockApps(context) }

    Box(
        modifier
            .height(72.dp)
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.2f),
            )
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.13f),
                        Color.White.copy(alpha = 0.055f),
                    ),
                ),
                shape = RoundedCornerShape(28.dp),
            )
            .border(
                width = 0.75.dp,
                color = Color.White.copy(alpha = 0.17f),
                shape = RoundedCornerShape(28.dp),
            )
            .padding(horizontal = 16.dp)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInRoot()
                val size = coordinates.size
                onBounds(
                    Rect(
                        position.x.toInt(),
                        position.y.toInt(),
                        (position.x + size.width).toInt(),
                        (position.y + size.height).toInt(),
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            apps.forEach { app ->
                DockIcon(
                    app = app,
                    onClick = {
                        context.startActivity(Intent(app.intent).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                )
            }
        }
    }
}

@Composable
private fun DockIcon(
    app: DockApp,
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val bitmap = remember(app.icon, density) {
        val px = with(density) { 44.dp.toPx().toInt().coerceAtLeast(1) }
        Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also { bmp ->
            app.icon.bounds = Rect(0, 0, px, px)
            app.icon.draw(Canvas(bmp))
        }.asImageBitmap()
    }

    Image(
        bitmap = bitmap,
        contentDescription = app.label,
        modifier = Modifier
            .size(44.dp)
            .clickable(onClick = onClick),
    )
}

private fun resolveDockApps(context: Context): List<DockApp> {
    val pm = context.packageManager
    return DEFAULT_DOCK_SLOTS.mapNotNull { slot ->
        for (packageName in slot.packageNames) {
            val intent = pm.getLaunchIntentForPackage(packageName) ?: continue
            val icon = runCatching {
                intent.resolveActivityInfo(pm, 0)?.loadIcon(pm)
                    ?: pm.getApplicationIcon(packageName)
            }.getOrNull() ?: continue
            return@mapNotNull DockApp(label = slot.label, intent = intent, icon = icon)
        }
        null
    }
}
