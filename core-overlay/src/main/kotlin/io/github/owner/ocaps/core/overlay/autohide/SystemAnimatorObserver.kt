package io.github.owner.ocaps.core.overlay.autohide

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Observes Android's `Settings.Global.ANIMATOR_DURATION_SCALE` ("Remove animations" accessibility option)
 * so the capsule immediately snaps state transitions when system animations are disabled.
 */
@Singleton
class SystemAnimatorObserver
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val _animationsDisabled = MutableStateFlow(readAnimationsDisabled())
        val animationsDisabled: StateFlow<Boolean> = _animationsDisabled.asStateFlow()

        private val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    _animationsDisabled.value = readAnimationsDisabled()
                }
            }

        private var registered = false

        fun start() {
            if (registered) return
            val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
            runCatching {
                context.contentResolver.registerContentObserver(uri, false, observer)
                registered = true
                _animationsDisabled.value = readAnimationsDisabled()
            }
        }

        fun stop() {
            if (!registered) return
            runCatching {
                context.contentResolver.unregisterContentObserver(observer)
            }
            registered = false
        }

        private fun readAnimationsDisabled(): Boolean {
            val scale =
                runCatching {
                    Settings.Global.getFloat(
                        context.contentResolver,
                        Settings.Global.ANIMATOR_DURATION_SCALE,
                        1f,
                    )
                }.getOrDefault(1f)
            return scale <= 0f
        }
    }
