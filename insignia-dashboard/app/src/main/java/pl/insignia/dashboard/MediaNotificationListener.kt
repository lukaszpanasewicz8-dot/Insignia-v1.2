package pl.insignia.dashboard

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService

data class NowPlayingInfo(
    val title: String,
    val artist: String,
    val source: String,
    val isPlaying: Boolean
)

/**
 * Lekka usługa odczytująca aktualnie grany utwór (Spotify, YT Music, Bluetooth A2DP).
 * Wymaga jednorazowego włączenia w Ustawieniach Androida -> Dostęp do powiadomień.
 */
class MediaNotificationListener : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushUpdate(activeController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushUpdate(activeController)
        }
    }

    private val sessionsChangedListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attachController(controllers?.firstOrNull())
        }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            sessionManager = manager
            val component = ComponentName(this, MediaNotificationListener::class.java)
            manager.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            attachController(manager.getActiveSessions(component).firstOrNull())
        } catch (_: SecurityException) {
            // Brak uprawnienia do powiadomień
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Exception) {
        }
    }

    private fun attachController(controller: MediaController?) {
        activeController?.unregisterCallback(controllerCallback)
        activeController = controller
        if (controller != null) {
            controller.registerCallback(controllerCallback)
            pushUpdate(controller)
        }
    }

    private fun pushUpdate(controller: MediaController?) {
        if (controller == null) return
        val metadata = controller.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() } ?: return
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() } ?: "Odtwarzacz audio"
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        val source = friendlyAppName(controller.packageName)

        lastInfo = NowPlayingInfo(title, artist, source, isPlaying)
        listener?.invoke(lastInfo!!)
    }

    private fun friendlyAppName(pkg: String): String = when {
        pkg.contains("spotify", true) -> "Spotify"
        pkg.contains("youtube.music", true) -> "YT Music"
        pkg.contains("youtube", true) || pkg.contains("teamsmart", true) -> "YouTube"
        pkg.contains("bt", true) || pkg.contains("bluetooth", true) -> "Bluetooth"
        else -> "Audio"
    }

    companion object {
        @Volatile
        var lastInfo: NowPlayingInfo? = null

        @Volatile
        var listener: ((NowPlayingInfo) -> Unit)? = null

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            return enabled.contains(context.packageName)
        }
    }
}
