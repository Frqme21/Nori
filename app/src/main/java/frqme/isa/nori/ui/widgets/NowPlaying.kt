package frqme.isa.nori.ui.widgets

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import frqme.isa.nori.NoriMediaListener
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

data class NowPlayingState(
    val hasAccess: Boolean = false,
    val found: Boolean = false,
    val playing: Boolean = false,
    val title: String = "Nothing playing",
    val artist: String = "Start music on your device",
    val artwork: ImageBitmap? = null,
    val controller: MediaController? = null,
)

/**
 * Reads the active media session through the notification listener already
 * declared by Nori. Without notification access the widget still dispatches
 * media keys and offers a shortcut to enable it.
 */
@Composable
fun rememberNowPlaying(): androidx.compose.runtime.State<NowPlayingState> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(NowPlayingState()) }

    LaunchedEffect(context) {
        val listener = ComponentName(context, NoriMediaListener::class.java)
        val hasAccess = NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
        state.value = state.value.copy(hasAccess = hasAccess)
        if (!hasAccess) return@LaunchedEffect

        val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return@LaunchedEffect
        var controller: MediaController? = null
        var callback: MediaController.Callback? = null

        fun refresh() {
            val active = controller ?: return
            val metadata = active.metadata
            val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            val playing = active.playbackState?.state == PlaybackState.STATE_PLAYING
            state.value = NowPlayingState(
                hasAccess = true,
                found = true,
                playing = playing,
                title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() } ?: "Now playing",
                artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)
                    ?.takeIf { it.isNotBlank() }
                    ?: "Active media session",
                artwork = art?.asImageBitmap(),
                controller = active,
            )
        }

        try {
            while (isActive) {
                val sessions = runCatching { manager.getActiveSessions(listener) }
                    .getOrDefault(emptyList())
                val preferred = sessions.firstOrNull {
                    it.playbackState?.state == PlaybackState.STATE_PLAYING
                } ?: sessions.firstOrNull()

                if (preferred?.sessionToken != controller?.sessionToken) {
                    callback?.let { controller?.unregisterCallback(it) }
                    controller = preferred
                    callback = object : MediaController.Callback() {
                        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
                        override fun onPlaybackStateChanged(playbackState: PlaybackState?) = refresh()
                    }
                    preferred?.registerCallback(callback!!)
                }
                if (preferred == null) {
                    state.value = NowPlayingState(hasAccess = true)
                } else {
                    refresh()
                }
                delay(1500L)
            }
        } finally {
            callback?.let { controller?.unregisterCallback(it) }
        }
    }

    return state
}

internal fun mediaControl(context: Context, controller: MediaController?, action: MediaAction) {
    val transport = controller?.transportControls
    if (transport != null) {
        when (action) {
            MediaAction.PLAY_PAUSE -> {
                if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) transport.pause()
                else transport.play()
            }
            MediaAction.NEXT -> transport.skipToNext()
            MediaAction.PREVIOUS -> transport.skipToPrevious()
        }
        return
    }
    val keyCode = when (action) {
        MediaAction.PLAY_PAUSE -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        MediaAction.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
        MediaAction.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
    }
    val audio = context.getSystemService(AudioManager::class.java) ?: return
    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
}

internal enum class MediaAction { PLAY_PAUSE, NEXT, PREVIOUS }

internal fun openNotificationAccess(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
