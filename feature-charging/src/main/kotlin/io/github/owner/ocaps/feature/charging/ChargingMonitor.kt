package io.github.owner.ocaps.feature.charging

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.owner.ocaps.core.events.ActionIconKey
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.core.events.IslandAction
import io.github.owner.ocaps.core.events.IslandEvent
import io.github.owner.ocaps.core.events.IslandEventType
import io.github.owner.ocaps.core.events.IslandPayload
import io.github.owner.ocaps.core.events.IslandStateMachine
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Monitors battery plug-in, fast-charging detection, and low-battery warnings via system broadcasts.
 */
@Singleton
class ChargingMonitor
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val stateMachine: IslandStateMachine,
    ) : FeatureMonitor {
        private var registered = false
        private var wasCharging: Boolean? = null
        private var wasFastCharging = false
        private var lowBatteryAlertShown = false

        private val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(
                    context: Context?,
                    intent: Intent?,
                ) {
                    if (intent == null) return
                    when (intent.action) {
                        Intent.ACTION_BATTERY_LOW -> emitLowBatteryWarning(readCurrentBatteryPercent())
                        Intent.ACTION_BATTERY_OKAY -> {
                            lowBatteryAlertShown = false
                            stateMachine.remove(LOW_BATTERY_EVENT_ID)
                        }

                        Intent.ACTION_POWER_CONNECTED,
                        Intent.ACTION_POWER_DISCONNECTED,
                        Intent.ACTION_BATTERY_CHANGED,
                        -> handleBatteryIntent(intent)
                    }
                }
            }

        override fun start() {
            if (registered) return
            val filter =
                IntentFilter().apply {
                    addAction(Intent.ACTION_BATTERY_CHANGED)
                    addAction(Intent.ACTION_POWER_CONNECTED)
                    addAction(Intent.ACTION_POWER_DISCONNECTED)
                    addAction(Intent.ACTION_BATTERY_LOW)
                    addAction(Intent.ACTION_BATTERY_OKAY)
                }
            val sticky =
                ContextCompat.registerReceiver(
                    context,
                    receiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED,
                )
            registered = true
            sticky?.let {
                val initial = ChargingStatusParser.parse(it, readCurrentNowMicroAmps())
                wasCharging = initial.isCharging
                wasFastCharging = initial.isFastCharging
            }
        }

        override fun stop() {
            if (!registered) return
            runCatching { context.unregisterReceiver(receiver) }
            registered = false
            stateMachine.remove(CHARGING_EVENT_ID)
            stateMachine.remove(LOW_BATTERY_EVENT_ID)
        }

        internal fun handleBatteryIntent(intent: Intent) {
            val snapshot = ChargingStatusParser.parse(intent, readCurrentNowMicroAmps())
            val previousCharging = wasCharging
            wasCharging = snapshot.isCharging

            if (snapshot.isCharging) {
                lowBatteryAlertShown = false
                stateMachine.remove(LOW_BATTERY_EVENT_ID)

                val justPluggedIn = previousCharging == false
                val upgradedToFast = !wasFastCharging && snapshot.isFastCharging
                wasFastCharging = snapshot.isFastCharging

                if (justPluggedIn || upgradedToFast) {
                    emitChargingPluggedIn(snapshot)
                }
            } else {
                wasFastCharging = false
                if (previousCharging == true) {
                    stateMachine.remove(CHARGING_EVENT_ID)
                }
                if (snapshot.percent <= ChargingStatusParser.LOW_BATTERY_THRESHOLD_PERCENT && !lowBatteryAlertShown) {
                    lowBatteryAlertShown = true
                    emitLowBatteryWarning(snapshot.percent)
                } else if (snapshot.percent >= ChargingStatusParser.LOW_BATTERY_RESET_PERCENT) {
                    lowBatteryAlertShown = false
                }
            }
        }

        private fun emitChargingPluggedIn(snapshot: BatteryStatusSnapshot) {
            val title = if (snapshot.isFastCharging) "Fast Charging" else "Charging"
            val subtitle =
                if (snapshot.isFastCharging) {
                    "High-speed charger connected (${snapshot.percent}%)"
                } else {
                    "Power connected (${snapshot.percent}%)"
                }
            stateMachine.submit(
                IslandEvent(
                    id = CHARGING_EVENT_ID,
                    type = IslandEventType.CHARGING,
                    priority = IslandEventType.CHARGING.defaultPriority,
                    ttlMs = CHARGING_TTL_MS,
                    payload =
                        IslandPayload.Charging(
                            batteryPercent = snapshot.percent,
                            isFastCharging = snapshot.isFastCharging,
                            isLowBatteryWarning = false,
                            title = title,
                            subtitle = subtitle,
                            badgeText = "${snapshot.percent}%",
                        ),
                    actions =
                        listOf(
                            IslandAction(IslandStateMachine.ACTION_DISMISS, "Dismiss", ActionIconKey.DISMISS),
                        ),
                ),
            )
        }

        private fun emitLowBatteryWarning(percent: Int) {
            stateMachine.submit(
                IslandEvent(
                    id = LOW_BATTERY_EVENT_ID,
                    type = IslandEventType.LOW_BATTERY,
                    priority = IslandEventType.LOW_BATTERY.defaultPriority,
                    ttlMs = LOW_BATTERY_TTL_MS,
                    payload =
                        IslandPayload.Charging(
                            batteryPercent = percent,
                            isFastCharging = false,
                            isLowBatteryWarning = true,
                            title = "Low Battery",
                            subtitle = "Battery at $percent% — connect charger",
                            badgeText = "$percent%",
                        ),
                    actions =
                        listOf(
                            IslandAction(
                                IslandStateMachine.ACTION_DISMISS,
                                "Dismiss",
                                ActionIconKey.DISMISS,
                                isPrimary = true,
                            ),
                        ),
                ),
            )
        }

        private fun readCurrentNowMicroAmps(): Int {
            val bm = context.getSystemService(BatteryManager::class.java) ?: return 0
            return runCatching { bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) }.getOrDefault(0)
        }

        private fun readCurrentBatteryPercent(): Int {
            val bm = context.getSystemService(BatteryManager::class.java) ?: return 15
            return runCatching {
                bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            }.getOrDefault(15)
        }

        companion object {
            const val CHARGING_EVENT_ID = "charging_plug"
            const val LOW_BATTERY_EVENT_ID = "low_battery"
            private const val CHARGING_TTL_MS = 4_500L
            private const val LOW_BATTERY_TTL_MS = 6_000L
        }
    }
