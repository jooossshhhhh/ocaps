package io.github.owner.ocaps.core.overlay.recovery

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Synchronous lightweight state store used to detect unexpected OS/OEM service kills
 * across process restarts.
 */
object RecoveryStateStore {
    private const val PREFS_NAME = "ocaps_recovery_state"
    private const val KEY_SHOULD_RUN = "should_be_running"
    private const val KEY_CLEAN_SHUTDOWN = "clean_shutdown"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun markServiceActive(context: Context) {
        prefs(context).edit {
            putBoolean(KEY_SHOULD_RUN, true)
            putBoolean(KEY_CLEAN_SHUTDOWN, false)
        }
    }

    fun markCleanStop(context: Context) {
        prefs(context).edit {
            putBoolean(KEY_SHOULD_RUN, false)
            putBoolean(KEY_CLEAN_SHUTDOWN, true)
        }
    }

    fun shouldBeRunning(context: Context): Boolean = prefs(context).getBoolean(KEY_SHOULD_RUN, false)

    fun wasKilledUnexpectedly(
        context: Context,
        isCurrentlyRunning: Boolean,
    ): Boolean {
        val p = prefs(context)
        val shouldRun = p.getBoolean(KEY_SHOULD_RUN, false)
        val cleanStop = p.getBoolean(KEY_CLEAN_SHUTDOWN, true)
        return shouldRun && !cleanStop && !isCurrentlyRunning
    }
}
