package io.github.owner.ocaps.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.owner.ocaps.feature.timer.TimerMode
import io.github.owner.ocaps.feature.timer.TimerSnapshot
import io.github.owner.ocaps.feature.timer.TimerStatus
import kotlin.math.roundToInt

/**
 * In-app countdown timer and stopwatch control screen synchronized live with the capsule.
 */
@Composable
fun TimerScreen(
    snapshot: TimerSnapshot,
    onStartCountdown: (durationMs: Long, label: String) -> Unit,
    onStartStopwatch: (label: String) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedMode by remember { mutableStateOf(TimerMode.COUNTDOWN) }
    var minutesSlider by remember { mutableFloatStateOf(5f) }
    var labelInput by remember { mutableStateOf("Focus") }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TimerDisplayCard(snapshot, onPause, onResume, onStop, onRestart)

        TimerSetupCard(
            selectedMode = selectedMode,
            minutes = minutesSlider.roundToInt(),
            label = labelInput,
            onModeSelected = { selectedMode = it },
            onMinutesChange = { minutesSlider = it },
            onLabelChange = { labelInput = it },
            onStart = {
                if (selectedMode == TimerMode.COUNTDOWN) {
                    val millis = minutesSlider.roundToInt().coerceAtLeast(1) * 60_000L
                    onStartCountdown(millis, labelInput)
                } else {
                    onStartStopwatch(labelInput)
                }
            },
            onQuickPreset = { seconds, presetLabel ->
                selectedMode = TimerMode.COUNTDOWN
                onStartCountdown(seconds * 1_000L, presetLabel)
            },
        )
    }
}

@Composable
private fun TimerDisplayCard(
    snapshot: TimerSnapshot,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onRestart: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "${snapshot.label} • ${snapshot.status.name}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = snapshot.formattedTime,
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (snapshot.status == TimerStatus.RUNNING) {
                    FilledTonalButton(onClick = onPause, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Pause, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Pause")
                    }
                } else if (snapshot.status == TimerStatus.PAUSED) {
                    Button(onClick = onResume, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Resume")
                    }
                } else if (snapshot.status == TimerStatus.FINISHED) {
                    Button(onClick = onRestart, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Restart")
                    }
                }
                if (snapshot.status != TimerStatus.IDLE) {
                    OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerSetupCard(
    selectedMode: TimerMode,
    minutes: Int,
    label: String,
    onModeSelected: (TimerMode) -> Unit,
    onMinutesChange: (Float) -> Unit,
    onLabelChange: (String) -> Unit,
    onStart: () -> Unit,
    onQuickPreset: (seconds: Long, label: String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedMode == TimerMode.COUNTDOWN,
                    onClick = { onModeSelected(TimerMode.COUNTDOWN) },
                    label = { Text("Countdown") },
                )
                FilterChip(
                    selected = selectedMode == TimerMode.STOPWATCH,
                    onClick = { onModeSelected(TimerMode.STOPWATCH) },
                    label = { Text("Stopwatch") },
                )
            }

            OutlinedTextField(
                value = label,
                onValueChange = onLabelChange,
                label = { Text("Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            if (selectedMode == TimerMode.COUNTDOWN) {
                Text(
                    text = "Duration: $minutes min",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Slider(
                    value = minutes.toFloat(),
                    onValueChange = onMinutesChange,
                    valueRange = 1f..60f,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(10L to "10s", 60L to "1m", 180L to "3m", 300L to "5m", 900L to "15m", 1500L to "25m")
                        .forEach { (secs, tag) ->
                            FilledTonalButton(onClick = { onQuickPreset(secs, tag) }) {
                                Text(tag)
                            }
                        }
                }
            }

            Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (selectedMode == TimerMode.COUNTDOWN) "Start Timer" else "Start Stopwatch")
            }
        }
    }
}
