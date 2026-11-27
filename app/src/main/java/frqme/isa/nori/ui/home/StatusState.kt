package frqme.isa.nori.ui.home

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import frqme.isa.nori.NoriMediaListener
import kotlinx.coroutines.delay
import java.util.Locale

data class BatteryState(
    val level: Int = -1,
    val isCharging: Boolean = false,
    val isPowerSave: Boolean = false,
)

data class QuickState(
    val wifi: Boolean = false,
    val sound: Boolean = true,
    val powerSave: Boolean = false,
)

@Composable
fun rememberBatteryState(): BatteryState {
    val context = LocalContext.current
    var state = remember { mutableStateOf(BatteryState()) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                val powerManager = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
                state.value = BatteryState(
                    level = if (level >= 0 && scale > 0) level * 100 / scale else -1,
                    isCharging = plugged != 0,
                    isPowerSave = powerManager.isPowerSaveMode,
                )
            }
        }
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (sticky != null) receiver.onReceive(context, sticky)
        onDispose { context.unregisterReceiver(receiver) }
    }

    return state.value
}

@Suppress("DEPRECATION")
@Composable
fun rememberNetworkSpeed(): String {
    var label = remember { mutableStateOf("—") }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        var lastRx = android.net.TrafficStats.getTotalRxBytes()
        var lastTx = android.net.TrafficStats.getTotalTxBytes()
        var lastTime = SystemClock.elapsedRealtime()

        while (true) {
            delay(1000L)
            val rx = android.net.TrafficStats.getTotalRxBytes()
            val tx = android.net.TrafficStats.getTotalTxBytes()
            val now = SystemClock.elapsedRealtime()
            if (lastRx >= 0 && rx >= lastRx && now > lastTime) {
                val bytesPerSecond = ((rx - lastRx) + (tx - lastTx)) * 1000f / (now - lastTime)
                label.value = formatSpeed(bytesPerSecond)
            }
            lastRx = rx
            lastTx = tx
            lastTime = now
        }
    }

    return label.value
}

@Composable
fun rememberMediaPlaying(): Boolean {
    val context = LocalContext.current
    var playing = remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val listenerComponent = ComponentName(context, NoriMediaListener::class.java)
        var disposed = false
        val listener = object : MediaSessionManager.OnActiveSessionsChangedListener {
            override fun onActiveSessionsChanged(controllers: MutableList<MediaController>?) {
                if (disposed) return
                playing.value = controllers?.any { controller ->
                    controller.playbackState?.state == PlaybackState.STATE_PLAYING
                } == true
            }
        }

        try {
            manager.addOnActiveSessionsChangedListener(listener, listenerComponent)
            listener.onActiveSessionsChanged(manager.getActiveSessions(listenerComponent))
        } catch (_: SecurityException) {
            playing.value = false
        }

        onDispose {
            disposed = true
            try {
                manager.removeOnActiveSessionsChangedListener(listener)
            } catch (_: Exception) {
                // Listener was never registered (notification access denied).
            }
        }
    }

    return playing.value
}

@Suppress("DEPRECATION")
@Composable
fun rememberQuickState(): QuickState {
    val context = LocalContext.current
    var state = remember { mutableStateOf(QuickState()) }

    DisposableEffect(context) {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager

        fun update() {
            val network = connectivity.activeNetwork
            val capabilities = network?.let { connectivity.getNetworkCapabilities(it) }
            state.value = QuickState(
                wifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
                sound = audio.ringerMode != AudioManager.RINGER_MODE_SILENT,
                powerSave = power.isPowerSaveMode,
            )
        }

        val filter = IntentFilter().apply {
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) = update()
        }
        context.registerReceiver(receiver, filter)
        update()
        onDispose { context.unregisterReceiver(receiver) }
    }

    return state.value
}

private fun formatSpeed(bytesPerSecond: Float): String = when {
    bytesPerSecond >= 1_000_000f -> String.format(Locale.US, "%.1f MB/s", bytesPerSecond / 1_000_000f)
    bytesPerSecond >= 1_000f -> String.format(Locale.US, "%.0f KB/s", bytesPerSecond / 1_000f)
    bytesPerSecond >= 1f -> String.format(Locale.US, "%.0f B/s", bytesPerSecond)
    else -> "—"
}
