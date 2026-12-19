package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CountdownState
import com.example.model.CountdownStatus
import com.example.ui.components.CountdownDial

private data class TimerPreset(val minutes: Int, val labelRes: Int)

private val TIMER_PRESETS = listOf(
    TimerPreset(1, R.string.preset_1m),
    TimerPreset(3, R.string.preset_3m),
    TimerPreset(5, R.string.preset_5m),
    TimerPreset(10, R.string.preset_10m),
    TimerPreset(15, R.string.preset_15m),
    TimerPreset(30, R.string.preset_30m),
)

@Composable
fun TimerScreen(
    state: CountdownState,
    onStartPauseClick: () -> Unit,
    onResetClick: () -> Unit,
    onAddOneMinuteClick: () -> Unit,
    onPresetClick: (Int) -> Unit,
    onEditDurationClick: () -> Unit,
    onDismissCompletionClick: () -> Unit,
    onRestartCompletionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val isWide = maxWidth >= 640.dp && maxHeight < 560.dp || maxWidth >= 760.dp

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CountdownDial(
                        state = state,
                        onEditClick = onEditDurationClick,
                        modifier = Modifier.widthIn(max = 280.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    CompletionBanner(
                        visible = state.status == CountdownStatus.COMPLETED,
                        onDismissClick = onDismissCompletionClick,
                        onRestartClick = onRestartCompletionClick,
                    )

                    PresetsSection(
                        selectedMinutes = state.selectedPresetMinutes,
                        enabled = state.status != CountdownStatus.RUNNING,
                        onPresetClick = onPresetClick,
                    )

                    CountdownControlsRow(
                        state = state,
                        onStartPauseClick = onStartPauseClick,
                        onResetClick = onResetClick,
                        onAddOneMinuteClick = onAddOneMinuteClick,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                CompletionBanner(
                    visible = state.status == CountdownStatus.COMPLETED,
                    onDismissClick = onDismissCompletionClick,
                    onRestartClick = onRestartCompletionClick,
                )

                Spacer(modifier = Modifier.height(8.dp))

                CountdownDial(
                    state = state,
                    onEditClick = onEditDurationClick,
                    modifier = Modifier.padding(vertical = 8.dp),
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    PresetsSection(
                        selectedMinutes = state.selectedPresetMinutes,
                        enabled = state.status != CountdownStatus.RUNNING,
                        onPresetClick = onPresetClick,
                    )

                    CountdownControlsRow(
                        state = state,
                        onStartPauseClick = onStartPauseClick,
                        onResetClick = onResetClick,
                        onAddOneMinuteClick = onAddOneMinuteClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletionBanner(
    visible: Boolean,
    onDismissClick: () -> Unit,
    onRestartClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .testTag("completion_banner"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.label_times_up),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(R.string.label_times_up_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismissClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dismiss_completion_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_dismiss),
                            maxLines = 1,
                        )
                    }
                    Button(
                        onClick = onRestartClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restart_completion_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_restart),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetsSection(
    selectedMinutes: Int?,
    enabled: Boolean,
    onPresetClick: (Int) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        Text(
            text = stringResource(R.string.label_quick_presets),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TIMER_PRESETS.forEach { preset ->
                val isSelected = selectedMinutes == preset.minutes
                FilterChip(
                    selected = isSelected,
                    enabled = enabled,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPresetClick(preset.minutes)
                    },
                    label = {
                        Text(
                            text = stringResource(preset.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("preset_chip_${preset.minutes}"),
                )
            }
        }
    }
}

@Composable
private fun CountdownControlsRow(
    state: CountdownState,
    onStartPauseClick: () -> Unit,
    onResetClick: () -> Unit,
    onAddOneMinuteClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val isRunning = state.status == CountdownStatus.RUNNING
    val isPaused = state.status == CountdownStatus.PAUSED
    val isCompleted = state.status == CountdownStatus.COMPLETED
    val canReset = isPaused || isCompleted || state.remainingMillis != state.initialDurationMillis

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onResetClick()
            },
            enabled = canReset,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .testTag("reset_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.action_reset),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(text = stringResource(R.string.action_reset))
        }

        Button(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onStartPauseClick()
            },
            shape = RoundedCornerShape(if (isRunning) 18.dp else 28.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isRunning) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                contentColor = if (isRunning) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    MaterialTheme.colorScheme.onPrimary
                },
            ),
            modifier = Modifier
                .weight(1.45f)
                .height(60.dp)
                .testTag("start_pause_button"),
        ) {
            Icon(
                imageVector = when {
                    isRunning -> Icons.Rounded.Pause
                    isCompleted -> Icons.Rounded.Refresh
                    else -> Icons.Rounded.PlayArrow
                },
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = when {
                    isRunning -> stringResource(R.string.action_pause)
                    isPaused -> stringResource(R.string.action_resume)
                    isCompleted -> stringResource(R.string.action_restart)
                    else -> stringResource(R.string.action_start)
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }

        FilledTonalButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onAddOneMinuteClick()
            },
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .testTag("add_minute_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(text = stringResource(R.string.action_add_one_minute).removePrefix("+"))
        }
    }
}
