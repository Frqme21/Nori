package frqme.isa.nori.ui.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner

/** Stable host id for Nori's home-screen widget surface. */
const val NORI_APPWIDGET_HOST_ID = 4207

internal fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private fun Context.findHostLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findHostLifecycleOwner()
    else -> null
}

/**
 * Owns the single AppWidgetHost for the launcher. Listening is tied to the
 * Activity lifecycle so a third-party widget cannot keep updating while Nori
 * is in the background.
 */
@Composable
fun rememberNoriAppWidgetHost(): AppWidgetHost {
    val context = LocalContext.current
    val host = remember(context.applicationContext) {
        AppWidgetHost(context.applicationContext, NORI_APPWIDGET_HOST_ID)
    }
    val owner = remember(context) { context.findHostLifecycleOwner() }

    DisposableEffect(host, owner) {
        var listening = false
        fun start() {
            if (listening) return
            runCatching { host.startListening() }.onSuccess { listening = true }
        }
        fun stop() {
            if (!listening) return
            runCatching { host.stopListening() }
            listening = false
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> start()
                Lifecycle.Event.ON_STOP -> stop()
                else -> Unit
            }
        }
        if (owner != null) {
            owner.lifecycle.addObserver(observer)
            if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) start()
        } else {
            // Preview hosts have no Activity; behave as permanently started.
            start()
        }
        onDispose {
            if (owner != null) owner.lifecycle.removeObserver(observer)
            stop()
        }
    }
    return host
}

/**
 * Releases AppWidget ids that are no longer present in the saved layout.
 * Called on Save and on `.nori` import, never on editor Cancel: Cancel only
 * throws away the draft, so the persisted ids must stay bound.
 */
internal fun AppWidgetHost.deleteUnusedAppWidgetIds(items: List<WidgetItem>) {
    val keep = items.mapNotNull { item ->
        item.appWidgetId.takeIf { it >= 0 && item.type == WidgetType.EXTERNAL }
    }.toSet()
    getAppWidgetIds().toList().forEach { id ->
        if (id !in keep) runCatching { deleteAppWidgetId(id) }
    }
}
