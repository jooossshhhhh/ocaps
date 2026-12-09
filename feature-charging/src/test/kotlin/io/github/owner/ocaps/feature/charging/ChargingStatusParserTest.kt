package io.github.owner.ocaps.feature.charging

import android.content.Intent
import android.os.BatteryManager
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ChargingStatusParserTest {
    @Test
    fun `detects standard charging and fast charging via power metrics`() {
        val standardIntent =
            Intent(Intent.ACTION_BATTERY_CHANGED).apply {
                putExtra(BatteryManager.EXTRA_LEVEL, 45)
                putExtra(BatteryManager.EXTRA_SCALE, 100)
                putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
                putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_USB)
                putExtra("max_charging_current", 500_000)
                putExtra("max_charging_voltage", 5_000_000)
            }
        val standard = ChargingStatusParser.parse(standardIntent)
        standard.percent shouldBe 45
        standard.isCharging shouldBe true
        standard.isFastCharging shouldBe false

        val fastIntent =
            Intent(Intent.ACTION_BATTERY_CHANGED).apply {
                putExtra(BatteryManager.EXTRA_LEVEL, 46)
                putExtra(BatteryManager.EXTRA_SCALE, 100)
                putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
                putExtra(BatteryManager.EXTRA_PLUGGED, BatteryManager.BATTERY_PLUGGED_AC)
                putExtra("max_charging_current", 3_000_000)
                putExtra("max_charging_voltage", 11_000_000)
            }
        val fast = ChargingStatusParser.parse(fastIntent)
        fast.percent shouldBe 46
        fast.isCharging shouldBe true
        fast.isFastCharging shouldBe true
    }

    @Test
    fun `detects discharging low battery without fast charge flag`() {
        val intent =
            Intent(Intent.ACTION_BATTERY_CHANGED).apply {
                putExtra(BatteryManager.EXTRA_LEVEL, 12)
                putExtra(BatteryManager.EXTRA_SCALE, 100)
                putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_DISCHARGING)
                putExtra(BatteryManager.EXTRA_PLUGGED, 0)
                putExtra("fast_charge", true) // ignored when not plugged/charging
            }
        val snapshot = ChargingStatusParser.parse(intent)
        snapshot.percent shouldBe 12
        snapshot.isCharging shouldBe false
        snapshot.isFastCharging shouldBe false
    }
}
