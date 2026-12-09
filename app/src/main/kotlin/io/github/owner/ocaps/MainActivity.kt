package io.github.owner.ocaps

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dagger.hilt.android.AndroidEntryPoint
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.core.overlay.recovery.RecoveryNotificationHelper
import io.github.owner.ocaps.core.overlay.service.OverlayForegroundService
import io.github.owner.ocaps.ui.OcapsAppShell
import io.github.owner.ocaps.ui.OcapsViewModel
import io.github.owner.ocaps.ui.theme.OcapsTheme
import javax.inject.Inject

/**
 * Main launcher activity hosting the Ocaps companion UI, onboarding, timer, app rules, settings,
 * and cutout calibration.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: OcapsViewModel by viewModels()

    @Inject
    lateinit var featureMonitors: Set<@JvmSuppressWildcards FeatureMonitor>

    private var openBatteryGuideRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.attributes =
            window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        openBatteryGuideRequested =
            intent?.getBooleanExtra(RecoveryNotificationHelper.EXTRA_OPEN_BATTERY_GUIDE, false) == true

        setContent {
            val settings by viewModel.settings.collectAsState()
            OcapsTheme(themeMode = settings.themeMode) {
                OcapsAppShell(
                    viewModel = viewModel,
                    openBatteryGuideOnLaunch = openBatteryGuideRequested,
                    onConsumeBatteryGuideLaunch = { openBatteryGuideRequested = false },
                    onStartOverlayService = { OverlayForegroundService.start(this) },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(RecoveryNotificationHelper.EXTRA_OPEN_BATTERY_GUIDE, false)) {
            openBatteryGuideRequested = true
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshHostCapabilities()
        featureMonitors.forEach { it.refresh() }
    }
}
