package io.github.owner.ocaps.setup

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import io.github.owner.ocaps.core.overlay.service.OcapsAccessibilityService
import io.github.owner.ocaps.feature.notifications.OcapsNotificationListenerService

/**
 * Snapshot of runtime permissions, system service bindings, and battery optimization exemptions
 * required or optionally used by Ocaps on the OPPO A76 (ColorOS / Android 11+).
 */
data class PermissionStatusSnapshot(
    val accessibilityEnabled: Boolean = false,
    val overlayEnabled: Boolean = false,
    val notificationAccessEnabled: Boolean = false,
    val postNotificationsGranted: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = false,
    val bluetoothGranted: Boolean = true,
    val phoneStateGranted: Boolean = false,
) {
    val hasAnyOverlayHost: Boolean
        get() = accessibilityEnabled || overlayEnabled

    val isCoreSetupReady: Boolean
        get() = hasAnyOverlayHost && notificationAccessEnabled

    val isFullyReadyForColorOs: Boolean
        get() = isCoreSetupReady && postNotificationsGranted && ignoringBatteryOptimizations

    val missingEssentialCount: Int
        get() =
            listOf(
                !hasAnyOverlayHost,
                !notificationAccessEnabled,
                !postNotificationsGranted,
                !ignoringBatteryOptimizations,
            ).count { it }
}

/**
 * Detects permission status and launches system or ColorOS/Oplus settings screens safely,
 * always falling back to standard AOSP settings or App Info on unsupported builds.
 */
object PermissionAndOemHelper {
    fun inspectPermissions(context: Context): PermissionStatusSnapshot {
        val accessibility = isAccessibilityEnabled(context)
        val overlay = Settings.canDrawOverlays(context)
        val notifications = isNotificationAccessEnabled(context)
        val postNotifications = hasPostNotificationsPermission(context)
        val batteryUnrestricted =
            context
                .getSystemService(PowerManager::class.java)
                ?.isIgnoringBatteryOptimizations(context.packageName) == true
        val bluetooth = hasBluetoothConnectPermission(context)
        val phoneState =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE,
            ) == PackageManager.PERMISSION_GRANTED

        return PermissionStatusSnapshot(
            accessibilityEnabled = accessibility,
            overlayEnabled = overlay,
            notificationAccessEnabled = notifications,
            postNotificationsGranted = postNotifications,
            ignoringBatteryOptimizations = batteryUnrestricted,
            bluetoothGranted = bluetooth,
            phoneStateGranted = phoneState,
        )
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val manager = context.getSystemService(AccessibilityManager::class.java)
        val enabledByManager =
            manager
                ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?.any { info ->
                    val svc = info.resolveInfo?.serviceInfo
                    svc?.packageName == context.packageName &&
                        svc.name == OcapsAccessibilityService::class.java.name
                } == true
        if (enabledByManager) return true

        val enabledList =
            runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                )
            }.getOrNull().orEmpty()
        val expectedComponent =
            ComponentName(context, OcapsAccessibilityService::class.java).flattenToString()
        val shortComponent =
            ComponentName(context, OcapsAccessibilityService::class.java).flattenToShortString()
        return enabledList.contains(expectedComponent) || enabledList.contains(shortComponent)
    }

    fun isNotificationAccessEnabled(context: Context): Boolean {
        if (OcapsNotificationListenerService.isConnected.value) return true
        val nm = context.getSystemService(NotificationManager::class.java)
        val component = ComponentName(context, OcapsNotificationListenerService::class.java)
        if (nm?.isNotificationListenerAccessGranted(component) == true) {
            return true
        }
        return NotificationManagerCompat
            .getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    fun openAccessibilitySettings(context: Context): Boolean =
        launchFirstResolved(
            context = context,
            candidates = listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), appDetailsIntent(context)),
        )

    fun openOverlaySettings(context: Context): Boolean =
        launchFirstResolved(
            context = context,
            candidates =
                listOf(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()),
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
                    appDetailsIntent(context),
                ),
        )

    fun openNotificationListenerSettings(context: Context): Boolean {
        val component = ComponentName(context, OcapsNotificationListenerService::class.java)
        val detailIntent =
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
                putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
            }
        return launchFirstResolved(
            context = context,
            candidates =
                listOf(
                    detailIntent,
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                    appDetailsIntent(context),
                ),
        )
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean =
        launchFirstResolved(
            context = context,
            candidates =
                listOf(
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = "package:${context.packageName}".toUri()
                    },
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                    appDetailsIntent(context),
                ),
        )

    fun openColorOsBatterySettings(context: Context): Boolean =
        launchFirstResolved(
            context = context,
            candidates =
                colorOsBatteryIntents() +
                    listOf(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), appDetailsIntent(context)),
        )

    fun openColorOsAutoStartSettings(context: Context): Boolean =
        launchFirstResolved(
            context = context,
            candidates = colorOsAutoStartIntents() + listOf(appDetailsIntent(context)),
        )

    fun openAppDetailsSettings(context: Context): Boolean =
        launchFirstResolved(
            context = context,
            candidates = listOf(appDetailsIntent(context), Intent(Settings.ACTION_SETTINGS)),
        )

    fun openDndAccessSettings(context: Context): Boolean =
        launchFirstResolved(
            context = context,
            candidates =
                listOf(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS),
                ),
        )

    internal fun colorOsBatteryIntents(): List<Intent> =
        listOf(
            componentIntent("com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"),
            componentIntent("com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity"),
            componentIntent("com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerConsumptionActivity"),
        )

    internal fun colorOsAutoStartIntents(): List<Intent> =
        listOf(
            componentIntent("com.oplus.safecenter", "com.oplus.safecenter.startupapp.StartupAppListActivity"),
            componentIntent("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
            componentIntent(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            ),
            componentIntent("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
        )

    internal fun launchFirstResolved(
        context: Context,
        candidates: List<Intent>,
        launcher: (Intent) -> Unit = { intent ->
            if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        },
    ): Boolean = candidates.any { intent -> tryStartIntent(intent, launcher) }
}

private fun hasPostNotificationsPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

private fun hasBluetoothConnectPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

private fun appDetailsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())

private fun tryStartIntent(
    intent: Intent,
    launcher: (Intent) -> Unit,
): Boolean =
    try {
        launcher(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

private fun componentIntent(
    pkg: String,
    cls: String,
): Intent = Intent().setComponent(ComponentName(pkg, cls))
