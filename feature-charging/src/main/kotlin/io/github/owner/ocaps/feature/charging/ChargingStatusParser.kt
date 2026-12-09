package io.github.owner.ocaps.feature.charging

import android.content.Intent
import android.os.BatteryManager
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Parsed battery and charger state derived from [Intent.ACTION_BATTERY_CHANGED] and [BatteryManager].
 */
data class BatteryStatusSnapshot(
    val percent: Int,
    val isCharging: Boolean,
    val isFastCharging: Boolean,
    val pluggedType: Int,
)

/**
 * Pure parser for Android and ColorOS battery/fast-charging telemetry.
 */
object ChargingStatusParser {
    const val LOW_BATTERY_THRESHOLD_PERCENT = 15
    const val LOW_BATTERY_RESET_PERCENT = 20
    private const val FAST_CHARGE_WATTS_THRESHOLD = 15.0
    private const val FAST_CHARGE_CURRENT_UA_THRESHOLD = 1_800_000

    fun parse(
        intent: Intent,
        currentNowMicroAmps: Int = 0,
    ): BatteryStatusSnapshot {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent =
            if (level >= 0) {
                ((level * 100f) / scale.toFloat()).roundToInt().coerceIn(0, 100)
            } else {
                100
            }

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging =
            plugged > 0 ||
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        val isFast = isCharging && detectFastCharging(intent, currentNowMicroAmps)

        return BatteryStatusSnapshot(
            percent = percent,
            isCharging = isCharging,
            isFastCharging = isFast,
            pluggedType = plugged,
        )
    }

    internal fun detectFastCharging(
        intent: Intent,
        currentNowMicroAmps: Int,
    ): Boolean {
        if (intent.getBooleanExtra("fast_charge", false)) return true
        if (intent.getIntExtra("charger_technology", 0) > 0) return true

        val maxCurrentUa = intent.getIntExtra("max_charging_current", -1)
        val maxVoltageUv = intent.getIntExtra("max_charging_voltage", -1)
        if (maxCurrentUa > 0 && maxVoltageUv > 0) {
            val watts = (maxCurrentUa / 1_000_000.0) * (maxVoltageUv / 1_000_000.0)
            if (watts >= FAST_CHARGE_WATTS_THRESHOLD) return true
        }

        return abs(currentNowMicroAmps) >= FAST_CHARGE_CURRENT_UA_THRESHOLD
    }
}
