package io.github.owner.ocaps.setup

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import io.github.owner.ocaps.core.overlay.service.OcapsAccessibilityService
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PermissionAndOemHelperTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `launchFirstResolved skips failing intents and succeeds on fallback`() {
        val primary = Intent("com.example.MISSING_OEM_SCREEN")
        val restricted = Intent("com.example.RESTRICTED_SCREEN")
        val fallback = Intent(Settings.ACTION_SETTINGS)
        val launched = mutableListOf<String?>()

        val result =
            PermissionAndOemHelper.launchFirstResolved(
                context = context,
                candidates = listOf(primary, restricted, fallback),
                launcher = { intent ->
                    when (intent.action) {
                        primary.action -> throw ActivityNotFoundException("missing")
                        restricted.action -> throw SecurityException("not exported")
                        else -> launched += intent.action
                    }
                },
            )

        result shouldBe true
        launched shouldBe listOf(Settings.ACTION_SETTINGS)
    }

    @Test
    fun `launchFirstResolved returns false when every candidate fails`() {
        val result =
            PermissionAndOemHelper.launchFirstResolved(
                context = context,
                candidates = listOf(Intent("com.example.NONE")),
                launcher = { throw ActivityNotFoundException("none") },
            )

        result shouldBe false
    }

    @Test
    fun `isAccessibilityEnabled reflects enabled service setting`() {
        Settings.Secure.putString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            "",
        )
        PermissionAndOemHelper.isAccessibilityEnabled(context) shouldBe false

        val component =
            ComponentName(context, OcapsAccessibilityService::class.java).flattenToString()
        Settings.Secure.putString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            component,
        )
        PermissionAndOemHelper.isAccessibilityEnabled(context) shouldBe true
    }

    @Test
    fun `derived permission readiness flags match expected requirements`() {
        PermissionStatusSnapshot().hasAnyOverlayHost shouldBe false
        PermissionStatusSnapshot(overlayEnabled = true).hasAnyOverlayHost shouldBe true
        PermissionStatusSnapshot(
            accessibilityEnabled = true,
            notificationAccessEnabled = true,
        ).isCoreSetupReady shouldBe true

        val ready =
            PermissionStatusSnapshot(
                accessibilityEnabled = true,
                notificationAccessEnabled = true,
                postNotificationsGranted = true,
                ignoringBatteryOptimizations = true,
            )
        ready.isFullyReadyForColorOs shouldBe true
    }

    @Test
    fun `coloros battery and autostart candidates include expected targets`() {
        PermissionAndOemHelper.colorOsBatteryIntents().shouldNotBeEmpty()
        PermissionAndOemHelper.colorOsAutoStartIntents().shouldNotBeEmpty()
    }
}
