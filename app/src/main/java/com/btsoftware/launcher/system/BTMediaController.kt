package com.btsoftware.launcher.system

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import com.btsoftware.launcher.data.MediaTelemetry
import com.btsoftware.launcher.service.BTNotificationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Reads and controls sessions only after the user grants notification-listener access. */
class BTMediaController(context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(MediaSessionManager::class.java)
    private val component = ComponentName(appContext, BTNotificationService::class.java)
    private val state = MutableStateFlow(MediaTelemetry())
    val media: StateFlow<MediaTelemetry> = state.asStateFlow()
    private val controllers = mutableListOf<MediaController>()
    private val callbacks = mutableMapOf<MediaController, MediaController.Callback>()
    private var listening = false

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { sessions -> attach(sessions.orEmpty()) }

    @Synchronized fun start() {
        if (listening) return
        listening = true
        runCatching { manager.addOnActiveSessionsChangedListener(sessionsListener, component) }
        refresh()
    }

    @Synchronized fun stop() {
        if (!listening) return
        listening = false
        runCatching { manager.removeOnActiveSessionsChangedListener(sessionsListener) }
        detachAll()
        state.value = MediaTelemetry()
    }

    private fun refresh() {
        val sessions = runCatching { manager.getActiveSessions(component) }.getOrDefault(emptyList())
        attach(sessions)
    }

    @Synchronized private fun attach(sessions: List<MediaController>) {
        val active = sessions.filter { it.playbackState?.state in setOf(
            PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_PAUSED
        ) }
        (controllers - active).forEach { controller -> callbacks.remove(controller)?.let { controller.unregisterCallback(it) } }
        controllers.clear(); controllers.addAll(active)
        active.forEach { controller ->
            if (controller !in callbacks) {
                val callback = object : MediaController.Callback() {
                    override fun onMetadataChanged(metadata: android.media.MediaMetadata?) = publish()
                    override fun onPlaybackStateChanged(playbackState: PlaybackState?) = publish()
                    override fun onSessionDestroyed() { refresh() }
                }
                callbacks[controller] = callback
                runCatching { controller.registerCallback(callback) }
            }
        }
        publish()
    }

    @Synchronized private fun detachAll() {
        callbacks.forEach { (controller, callback) -> runCatching { controller.unregisterCallback(callback) } }
        callbacks.clear(); controllers.clear()
    }

    @Synchronized private fun publish() {
        val current = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: controllers.firstOrNull()
        if (current == null) { state.value = MediaTelemetry(); return }
        val metadata = current.metadata
        val playback = current.playbackState
        val duration = metadata?.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val rawPosition = playback?.position ?: 0L
        val position = if (playback?.state == PlaybackState.STATE_PLAYING) {
            (rawPosition + ((SystemClock.elapsedRealtime() - playback.lastPositionUpdateTime).coerceAtLeast(0) * playback.playbackSpeed).toLong()).coerceAtMost(duration)
        } else rawPosition
        val rawArt = metadata?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART)
        val art = rawArt?.let { bitmap -> runCatching { android.graphics.Bitmap.createScaledBitmap(bitmap, 96, 96, true) }.getOrNull() }
        state.value = MediaTelemetry(
            title = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            artist = metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
            packageName = current.packageName,
            playing = playback?.state == PlaybackState.STATE_PLAYING,
            positionMs = position.coerceAtLeast(0), durationMs = duration.coerceAtLeast(0), artwork = art
        )
    }

    fun playPause() { current()?.let { if (it.playbackState?.state == PlaybackState.STATE_PLAYING) it.transportControls.pause() else it.transportControls.play() } }
    fun next() { current()?.transportControls?.skipToNext() }
    fun previous() { current()?.transportControls?.skipToPrevious() }
    fun seek(position: Long) { current()?.transportControls?.seekTo(position.coerceAtLeast(0)) }
    private fun current(): MediaController? = controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: controllers.firstOrNull()
}
