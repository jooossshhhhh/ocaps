package io.github.owner.ocaps

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dagger.hilt.android.AndroidEntryPoint
import io.github.owner.ocaps.core.events.FeatureMonitor
import io.github.owner.ocaps.core.overlay.service.OverlayForegroundService
import io.github.owner.ocaps.ui.OcapsAppShell
import io.github.owner.ocaps.ui.OcapsViewModel
import io.github.owner.ocaps.ui.theme.OcapsTheme
import javax.inject.Inject

/**
 * Main launcher activity hosting the Ocaps companion UI, timer, app rules, settings, and calibration.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: OcapsViewModel by viewModels()

    @Inject
    lateinit var featureMonitors: Set<@JvmSuppressWildcards FeatureMonitor>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.attributes =
            window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }

        setContent {
            val settings by viewModel.settings.collectAsState()
            OcapsTheme(themeMode = settings.themeMode) {
                OcapsAppShell(
                    viewModel = viewModel,
                    onStartOverlayService = { OverlayForegroundService.start(this) },
                    onOpenSetupGuide = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshHostCapabilities()
        featureMonitors.forEach { it.refresh() }
    }
}
