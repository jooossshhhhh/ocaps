package io.github.owner.ocaps.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.setup.PermissionStatusSnapshot

/**
 * Step-by-step setup wizard guiding users through permissions, ColorOS background settings,
 * and cutout calibration with live permission state indicators.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    permissions: PermissionStatusSnapshot,
    callbacks: OnboardingCallbacks,
    canDismiss: Boolean,
    modifier: Modifier = Modifier,
) {
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val steps = OnboardingStep.entries
    val currentStep = steps[stepIndex]

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            OnboardingTopBar(
                stepIndex = stepIndex,
                totalSteps = steps.size,
                canDismiss = canDismiss,
                onBack = {
                    if (stepIndex > 0) {
                        stepIndex -= 1
                    } else if (canDismiss) {
                        callbacks.onClose()
                    }
                },
                onSkip = callbacks.onCompleteOnboarding,
            )
        },
        bottomBar = {
            OnboardingBottomBar(
                stepIndex = stepIndex,
                totalSteps = steps.size,
                onPrevious = { if (stepIndex > 0) stepIndex -= 1 },
                onNext = {
                    if (stepIndex < steps.lastIndex) {
                        stepIndex += 1
                    } else {
                        callbacks.onCompleteOnboarding()
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            LinearProgressIndicator(
                progress = { (stepIndex + 1).toFloat() / steps.size.toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = currentStep.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = currentStep.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OnboardingStepBody(
                step = currentStep,
                permissions = permissions,
                callbacks = callbacks,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnboardingTopBar(
    stepIndex: Int,
    totalSteps: Int,
    canDismiss: Boolean,
    onBack: () -> Unit,
    onSkip: () -> Unit,
) {
    TopAppBar(
        title = { Text("Ocaps Setup (${stepIndex + 1}/$totalSteps)") },
        navigationIcon = {
            if (stepIndex > 0 || canDismiss) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = {
            TextButton(onClick = onSkip) {
                Text("Skip")
            }
        },
    )
}

@Composable
private fun OnboardingBottomBar(
    stepIndex: Int,
    totalSteps: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (stepIndex > 0) {
            OutlinedButton(onClick = onPrevious, modifier = Modifier.weight(1f)) {
                Text("Back")
            }
        }
        Button(onClick = onNext, modifier = Modifier.weight(1f)) {
            Text(if (stepIndex == totalSteps - 1) "Finish & Start" else "Continue")
        }
    }
}

@Composable
private fun OnboardingStepBody(
    step: OnboardingStep,
    permissions: PermissionStatusSnapshot,
    callbacks: OnboardingCallbacks,
) {
    when (step) {
        OnboardingStep.PRIVACY -> PrivacyPromiseStep(permissions, callbacks.onRefreshStatus)
        OnboardingStep.OVERLAY -> OverlayHostStep(permissions, callbacks)
        OnboardingStep.NOTIFICATIONS -> NotificationStep(permissions, callbacks)
        OnboardingStep.COLOROS -> ColorOsStepSummary(permissions, callbacks)
        OnboardingStep.CALIBRATE -> CalibrationStep(callbacks)
    }
}

@Composable
private fun PrivacyPromiseStep(
    permissions: PermissionStatusSnapshot,
    onRefresh: () -> Unit,
) {
    InfoDetailCard(
        icon = Icons.Rounded.LockOpen,
        title = "What Ocaps reads — and what it NEVER collects",
        bullets =
            listOf(
                "No INTERNET permission is declared in the app manifest. Data can never leave your OPPO A76.",
                "No analytics, no telemetry, and no crash-reporting SDKs.",
                "Accessibility access renders the capsule over the status bar and detects fullscreen states.",
                "Notification access stays in memory only to populate your capsule and clears on dismiss.",
            ),
    )
    InfoDetailCard(
        icon = Icons.Rounded.CheckCircle,
        title = "Current Device Status",
        bullets =
            listOf(
                "Overlay host ready: ${yesNo(permissions.hasAnyOverlayHost)}",
                "Notification access: ${yesNo(permissions.notificationAccessEnabled)}",
                "Battery unrestricted: ${yesNo(permissions.ignoringBatteryOptimizations)}",
            ),
        actionLabel = "Refresh Status",
        onAction = onRefresh,
    )
}

@Composable
private fun OverlayHostStep(
    permissions: PermissionStatusSnapshot,
    callbacks: OnboardingCallbacks,
) {
    PermissionStepCard(
        icon = Icons.Rounded.AccessibilityNew,
        title = "1. Accessibility Overlay (Recommended)",
        granted = permissions.accessibilityEnabled,
        whyNeeded =
            "Required on ColorOS so the pill can sit above the status bar and wrap the punch-hole camera seamlessly.",
        notCollected =
            "Ocaps never reads passwords, screen text, keystrokes, or gestures outside the capsule itself.",
        buttonLabel = if (permissions.accessibilityEnabled) "Accessibility Enabled" else "Open Accessibility Settings",
        onClick = callbacks.onOpenAccessibilitySettings,
    )
    PermissionStepCard(
        icon = Icons.Rounded.Layers,
        title = "2. Display Over Other Apps (Fallback)",
        granted = permissions.overlayEnabled,
        whyNeeded =
            "Backup overlay window used automatically if Accessibility Service is temporarily unavailable.",
        notCollected = "Does not intercept taps outside the small capsule bounds.",
        buttonLabel = if (permissions.overlayEnabled) "Overlay Permission Granted" else "Allow Overlay Permission",
        onClick = callbacks.onOpenOverlaySettings,
    )
}

@Composable
private fun NotificationStep(
    permissions: PermissionStatusSnapshot,
    callbacks: OnboardingCallbacks,
) {
    PermissionStepCard(
        icon = Icons.Rounded.NotificationsActive,
        title = "1. Notification Listener Access",
        granted = permissions.notificationAccessEnabled,
        whyNeeded =
            "Lets Ocaps display incoming alerts, media session titles/album art, and honor your Do Not Disturb mode.",
        notCollected =
            "Notifications are never logged to disk or shared outside this device.",
        buttonLabel =
            if (permissions.notificationAccessEnabled) {
                "Notification Access Enabled"
            } else {
                "Enable Notification Access"
            },
        onClick = callbacks.onOpenNotificationAccess,
    )
    PermissionStepCard(
        icon = Icons.Rounded.NotificationsActive,
        title = "2. Service & Recovery Notification",
        granted = permissions.postNotificationsGranted,
        whyNeeded =
            "Shows the low-priority active service notification and warns you if ColorOS kills the background service.",
        notCollected = "No promotional notifications or external push messages.",
        buttonLabel =
            if (permissions.postNotificationsGranted) {
                "Notification Permission Granted"
            } else {
                "Allow App Notifications"
            },
        onClick = callbacks.onRequestPostNotifications,
    )
}

@Composable
private fun ColorOsStepSummary(
    permissions: PermissionStatusSnapshot,
    callbacks: OnboardingCallbacks,
) {
    PermissionStepCard(
        icon = Icons.Rounded.BatterySaver,
        title = "ColorOS 12+ Background Setup",
        granted = permissions.ignoringBatteryOptimizations,
        whyNeeded =
            "ColorOS aggressively freezes background services. Setting Battery to \"No restrictions\", " +
                "enabling Auto-start, and locking Ocaps in Recents keeps your capsule responsive.",
        notCollected = "Battery check uses standard local PowerManager status only.",
        buttonLabel = "Open Full ColorOS Setup Guide",
        onClick = callbacks.onOpenColorOsBatteryGuide,
    )
}

@Composable
private fun CalibrationStep(callbacks: OnboardingCallbacks) {
    InfoDetailCard(
        icon = Icons.Rounded.CenterFocusStrong,
        title = "Align With Your OPPO A76 Camera Hole",
        bullets =
            listOf(
                "Some ColorOS builds report DisplayCutout bounds slightly off-center.",
                "Use drag + 1px nudge arrows to wrap the top-left punch-hole cleanly.",
                "You can re-calibrate anytime from the Home tab or Settings.",
            ),
        actionLabel = "Open Cutout Calibration",
        onAction = callbacks.onOpenCalibration,
    )
}

@Composable
private fun PermissionStepCard(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    whyNeeded: String,
    notCollected: String,
    buttonLabel: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector =
                        if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (granted) "Granted" else "Needed",
                    tint =
                        if (granted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
            Text("Why: $whyNeeded", style = MaterialTheme.typography.bodySmall)
            Text(
                text = "Not collected: $notCollected",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.width(4.dp))
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun InfoDetailCard(
    icon: ImageVector,
    title: String,
    bullets: List<String>,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            bullets.forEach { bullet ->
                Text("• $bullet", style = MaterialTheme.typography.bodySmall)
            }
            if (actionLabel != null && onAction != null) {
                FilledTonalButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) {
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun yesNo(value: Boolean): String = if (value) "Ready" else "Action needed"

/**
 * Callback bundle for [OnboardingScreen].
 */
data class OnboardingCallbacks(
    val onOpenAccessibilitySettings: () -> Unit,
    val onOpenOverlaySettings: () -> Unit,
    val onOpenNotificationAccess: () -> Unit,
    val onRequestPostNotifications: () -> Unit,
    val onOpenColorOsBatteryGuide: () -> Unit,
    val onOpenCalibration: () -> Unit,
    val onRefreshStatus: () -> Unit,
    val onCompleteOnboarding: () -> Unit,
    val onClose: () -> Unit,
)

private enum class OnboardingStep(
    val title: String,
    val subtitle: String,
) {
    PRIVACY("Offline-First Capsule", "Private by design — zero internet permission"),
    OVERLAY("Overlay Host", "Draw the capsule cleanly over your top-left cutout"),
    NOTIFICATIONS("Notification Access", "Show incoming alerts & media in your capsule"),
    COLOROS("ColorOS Reliability", "Keep OPPO A76 from killing the capsule in background"),
    CALIBRATE("Camera Alignment", "Fine-tune the ring around your punch-hole camera"),
}
