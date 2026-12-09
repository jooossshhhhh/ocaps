package io.github.owner.ocaps.feature.media

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.core.events.IslandAssetSink
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandStateMachine
import io.github.owner.ocaps.core.events.NotificationListenerComponent
import io.github.owner.ocaps.core.events.TypedActionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Observes active system media sessions via [MediaSessionManager] and feeds live metadata,
 * downscaled album art, waveform state, and playback progress into [IslandStateMachine].
 */
@Singleton
class MediaSessionMonitor
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val stateMachine: IslandStateMachine,
        private val assetSink: IslandAssetSink,
        private val listenerComponent: NotificationListenerComponent,
    ) : FeatureMonitor,
        TypedActionHandler {
        override val supportedTypes: Set<IslandEventType> = setOf(IslandEventType.MEDIA)

        private val mainHandler = Handler(Looper.getMainLooper())
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        private var activeController: MediaController? = null
        private var sessionsListenerRegistered = false
        private var tickerJob: Job? = null

        private val listenerComponentName =
            ComponentName(
                listenerComponent.packageName,
                listenerComponent.className,
            )

        private val controllerCallback =
            object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    publishCurrentControllerState()
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    publishCurrentControllerState()
                }

                override fun onSessionDestroyed() {
                    clearMediaSession()
                }
            }

        private val activeSessionsListener =
            MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                onSessionsUpdated(controllers.orEmpty())
            }

        override fun start() {
            refreshSessions()
        }

        override fun refresh() {
            refreshSessions()
        }

        override fun stop() {
            tickerJob?.cancel()
            tickerJob = null
            detachController()
            if (sessionsListenerRegistered) {
                runCatching {
                    context
                        .getSystemService(MediaSessionManager::class.java)
                        ?.removeOnActiveSessionsChangedListener(activeSessionsListener)
                }
                sessionsListenerRegistered = false
            }
            stateMachine.remove(MediaStateFormatter.MEDIA_EVENT_ID)
            assetSink.remove(MediaStateFormatter.MEDIA_EVENT_ID)
        }

        /**
         * Re-queries [MediaSessionManager]; safe to call when Notification Access permission changes.
         */
        fun refreshSessions() {
            val manager = context.getSystemService(MediaSessionManager::class.java) ?: return
            runCatching {
                if (!sessionsListenerRegistered) {
                    manager.addOnActiveSessionsChangedListener(
                        activeSessionsListener,
                        listenerComponentName,
                        mainHandler,
                    )
                    sessionsListenerRegistered = true
                }
                onSessionsUpdated(manager.getActiveSessions(listenerComponentName))
            }.onFailure { err ->
                Log.d(TAG, "MediaSessionManager unavailable (notification access pending): ${err.message}")
            }
        }

        override fun handle(
            event: IslandEvent,
            actionId: String,
        ): Boolean {
            val controller = activeController ?: return false
            return when (actionId) {
                MediaStateFormatter.ACTION_PLAY_PAUSE -> {
                    val isPlaying =
                        MediaStateFormatter.isPlaybackActiveState(
                            controller.playbackState?.state ?: PlaybackState.STATE_NONE,
                        )
                    if (isPlaying) controller.transportControls.pause() else controller.transportControls.play()
                    true
                }

                MediaStateFormatter.ACTION_NEXT -> {
                    controller.transportControls.skipToNext()
                    true
                }

                MediaStateFormatter.ACTION_PREVIOUS -> {
                    controller.transportControls.skipToPrevious()
                    true
                }

                MediaStateFormatter.ACTION_OPEN -> {
                    val sessionIntent = controller.sessionActivity
                    if (sessionIntent != null) {
                        runCatching {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                                val opts =
                                    ActivityOptions
                                        .makeBasic()
                                        .setPendingIntentBackgroundActivityStartMode(
                                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS,
                                        )
                                sessionIntent.send(opts.toBundle())
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                @Suppress("DEPRECATION")
                                val opts =
                                    ActivityOptions
                                        .makeBasic()
                                        .setPendingIntentBackgroundActivityStartMode(
                                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                                        )
                                sessionIntent.send(opts.toBundle())
                            } else {
                                sessionIntent.send()
                            }
                        }.onFailure { err ->
                            Log.w(TAG, "Failed to open media player activity", err)
                        }
                    }
                    true
                }

                else -> false
            }
        }

        private fun onSessionsUpdated(controllers: List<MediaController>) {
            val chosen =
                controllers.firstOrNull {
                    MediaStateFormatter.isPlaybackActiveState(
                        it.playbackState?.state ?: PlaybackState.STATE_NONE,
                    )
                } ?: controllers.firstOrNull {
                    val state = it.playbackState?.state ?: PlaybackState.STATE_NONE
                    !MediaStateFormatter.isPlaybackEndedState(state) && it.metadata != null
                }

            if (chosen == null) {
                clearMediaSession()
                return
            }

            if (activeController?.sessionToken != chosen.sessionToken) {
                detachController()
                activeController = chosen
                chosen.registerCallback(controllerCallback, mainHandler)
            }
            publishCurrentControllerState()
        }

        private fun publishCurrentControllerState() {
            val controller = activeController ?: return
            val playback = controller.playbackState
            val stateCode = playback?.state ?: PlaybackState.STATE_NONE
            if (MediaStateFormatter.isPlaybackEndedState(stateCode)) {
                clearMediaSession()
                return
            }

            val metadata = controller.metadata
            val title =
                metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: ""
            val artist =
                metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
                    ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                    ?: ""
            val durationMs = (metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
            val isPlaying = MediaStateFormatter.isPlaybackActiveState(stateCode)

            val rawArt =
                metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            assetSink.putBitmap(MediaStateFormatter.MEDIA_EVENT_ID, downscaleAlbumArt(rawArt))

            val positionMs =
                MediaStateFormatter.computePositionMs(
                    basePositionMs = playback?.position ?: 0L,
                    lastUpdateElapsedMs = playback?.lastPositionUpdateTime ?: 0L,
                    currentElapsedMs = SystemClock.elapsedRealtime(),
                    playbackSpeed = playback?.playbackSpeed ?: 1f,
                    isPlaying = isPlaying,
                    durationMs = durationMs,
                )

            stateMachine.submit(
                MediaStateFormatter.buildMediaEvent(
                    packageName = controller.packageName,
                    title = title,
                    artist = artist,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                ),
            )

            if (isPlaying) {
                ensureProgressTicker()
            } else {
                tickerJob?.cancel()
                tickerJob = null
            }
        }

        private fun ensureProgressTicker() {
            if (tickerJob?.isActive == true) return
            tickerJob =
                scope.launch {
                    while (isActive) {
                        delay(PROGRESS_TICK_MS)
                        publishCurrentControllerState()
                    }
                }
        }

        private fun clearMediaSession() {
            tickerJob?.cancel()
            tickerJob = null
            detachController()
            assetSink.remove(MediaStateFormatter.MEDIA_EVENT_ID)
            stateMachine.remove(MediaStateFormatter.MEDIA_EVENT_ID)
        }

        private fun detachController() {
            activeController?.let { controller ->
                runCatching { controller.unregisterCallback(controllerCallback) }
            }
            activeController = null
        }

        private fun downscaleAlbumArt(source: Bitmap?): Bitmap? {
            if (source == null || source.isRecycled) return null
            val w = source.width
            val h = source.height
            if (w <= 0 || h <= 0) return null
            return runCatching {
                val safe =
                    if (source.config == Bitmap.Config.HARDWARE) {
                        source.copy(Bitmap.Config.ARGB_8888, false) ?: return null
                    } else {
                        source
                    }
                if (w <= MAX_ART_PX && h <= MAX_ART_PX) {
                    if (safe === source) source.copy(Bitmap.Config.ARGB_8888, false) else safe
                } else {
                    val scale = MAX_ART_PX.toFloat() / maxOf(w, h).toFloat()
                    Bitmap.createScaledBitmap(
                        safe,
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1),
                        true,
                    )
                }
            }.getOrNull()
        }

        private companion object {
            const val TAG = "OcapsMediaMonitor"
            const val MAX_ART_PX = 96
            const val PROGRESS_TICK_MS = 1_000L
        }
    }
