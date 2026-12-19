package com.example.ui

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.alarm.AlarmTimeCalculator
import com.example.audio.AlertSoundPlayer
import com.example.model.ChronoEvent
import com.example.model.ChronoTab
import com.example.model.CountdownStatus
import com.example.ui.components.AlarmEditorSheet
import com.example.ui.components.AlarmRingingDialog
import com.example.ui.components.DurationKeypadSheet
import com.example.ui.screens.AlarmScreen
import com.example.ui.screens.StopwatchScreen
import com.example.ui.screens.TimerScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChronoApp(
    viewModel: TimerViewModel = viewModel(),
    alarmViewModel: AlarmViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val alarms by alarmViewModel.alarms.collectAsStateWithLifecycle()
    val alarmEditorState by alarmViewModel.editorState.collectAsStateWithLifecycle()
    val ringingAlarm by alarmViewModel.ringingAlarm.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val soundPlayer = remember(context) { AlertSoundPlayer(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(soundPlayer) {
        onDispose { soundPlayer.stop() }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ChronoEvent.CountdownCompleted -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (viewModel.uiState.value.isSoundEnabled) {
                        soundPlayer.playCompletionAlert()
                    }
                }
                ChronoEvent.StopAlert -> {
                    soundPlayer.stop()
                }
            }
        }
    }

    LaunchedEffect(alarmViewModel) {
        alarmViewModel.feedback.collect { feedback ->
            val msg = when (feedback) {
                is AlarmUiFeedback.AlarmSaved -> {
                    val formatted = AlarmTimeCalculator.formatAlarmTimeSingle(
                        feedback.hour,
                        feedback.minute,
                        DateFormat.is24HourFormat(context),
                    )
                    context.getString(R.string.alarm_saved_feedback, formatted)
                }
                is AlarmUiFeedback.AlarmSnoozed -> {
                    context.getString(R.string.alarm_snoozed_feedback, feedback.minutes)
                }
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back gesture closes sheets or returns from secondary tab
    BackHandler(enabled = uiState.isDurationSheetOpen) {
        viewModel.closeDurationSheet()
    }
    BackHandler(enabled = alarmEditorState != null) {
        alarmViewModel.closeEditor()
    }
    BackHandler(
        enabled = !uiState.isDurationSheetOpen &&
            alarmEditorState == null &&
            uiState.activeTab != ChronoTab.TIMER
    ) {
        viewModel.selectTab(ChronoTab.TIMER)
    }

    val isTimerRunningInBackground = uiState.countdown.status == CountdownStatus.RUNNING &&
        uiState.activeTab != ChronoTab.TIMER
    val isAlarmRingingInBackground = ringingAlarm != null &&
        uiState.activeTab != ChronoTab.ALARM
    val isStopwatchRunningInBackground = uiState.stopwatch.isRunning &&
        uiState.activeTab != ChronoTab.STOPWATCH

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                    },
                    actions = {
                        if (uiState.activeTab == ChronoTab.TIMER) {
                            IconButton(
                                onClick = { viewModel.toggleSound() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("sound_toggle_button"),
                            ) {
                                Icon(
                                    imageVector = if (uiState.isSoundEnabled) {
                                        Icons.Rounded.VolumeUp
                                    } else {
                                        Icons.Rounded.VolumeOff
                                    },
                                    contentDescription = stringResource(
                                        if (uiState.isSoundEnabled) R.string.cd_sound_on else R.string.cd_sound_off
                                    ),
                                    tint = if (uiState.isSoundEnabled) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = uiState.activeTab == ChronoTab.TIMER,
                            onClick = { viewModel.selectTab(ChronoTab.TIMER) },
                            icon = {
                                TabIcon(
                                    tab = ChronoTab.TIMER,
                                    selected = uiState.activeTab == ChronoTab.TIMER,
                                    showActiveDot = isTimerRunningInBackground,
                                )
                            },
                            label = { Text(stringResource(R.string.tab_timer)) },
                            modifier = Modifier.testTag("timer_tab"),
                        )
                        NavigationBarItem(
                            selected = uiState.activeTab == ChronoTab.ALARM,
                            onClick = { viewModel.selectTab(ChronoTab.ALARM) },
                            icon = {
                                TabIcon(
                                    tab = ChronoTab.ALARM,
                                    selected = uiState.activeTab == ChronoTab.ALARM,
                                    showActiveDot = isAlarmRingingInBackground,
                                )
                            },
                            label = { Text(stringResource(R.string.tab_alarm)) },
                            modifier = Modifier.testTag("alarm_tab"),
                        )
                        NavigationBarItem(
                            selected = uiState.activeTab == ChronoTab.STOPWATCH,
                            onClick = { viewModel.selectTab(ChronoTab.STOPWATCH) },
                            icon = {
                                TabIcon(
                                    tab = ChronoTab.STOPWATCH,
                                    selected = uiState.activeTab == ChronoTab.STOPWATCH,
                                    showActiveDot = isStopwatchRunningInBackground,
                                )
                            },
                            label = { Text(stringResource(R.string.tab_stopwatch)) },
                            modifier = Modifier.testTag("stopwatch_tab"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.background,
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = uiState.activeTab == ChronoTab.TIMER,
                            onClick = { viewModel.selectTab(ChronoTab.TIMER) },
                            icon = {
                                TabIcon(
                                    tab = ChronoTab.TIMER,
                                    selected = uiState.activeTab == ChronoTab.TIMER,
                                    showActiveDot = isTimerRunningInBackground,
                                )
                            },
                            label = { Text(stringResource(R.string.tab_timer)) },
                            modifier = Modifier.testTag("timer_tab"),
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        NavigationRailItem(
                            selected = uiState.activeTab == ChronoTab.ALARM,
                            onClick = { viewModel.selectTab(ChronoTab.ALARM) },
                            icon = {
                                TabIcon(
                                    tab = ChronoTab.ALARM,
                                    selected = uiState.activeTab == ChronoTab.ALARM,
                                    showActiveDot = isAlarmRingingInBackground,
                                )
                            },
                            label = { Text(stringResource(R.string.tab_alarm)) },
                            modifier = Modifier.testTag("alarm_tab"),
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        NavigationRailItem(
                            selected = uiState.activeTab == ChronoTab.STOPWATCH,
                            onClick = { viewModel.selectTab(ChronoTab.STOPWATCH) },
                            icon = {
                                TabIcon(
                                    tab = ChronoTab.STOPWATCH,
                                    selected = uiState.activeTab == ChronoTab.STOPWATCH,
                                    showActiveDot = isStopwatchRunningInBackground,
                                )
                            },
                            label = { Text(stringResource(R.string.tab_stopwatch)) },
                            modifier = Modifier.testTag("stopwatch_tab"),
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(
                        targetState = uiState.activeTab,
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            ChronoTab.TIMER -> TimerScreen(
                                state = uiState.countdown,
                                onStartPauseClick = viewModel::startOrPauseCountdown,
                                onResetClick = viewModel::resetCountdown,
                                onAddOneMinuteClick = viewModel::addOneMinute,
                                onPresetClick = viewModel::selectPreset,
                                onEditDurationClick = viewModel::openDurationSheet,
                                onDismissCompletionClick = viewModel::dismissCompletion,
                                onRestartCompletionClick = viewModel::restartCountdown,
                            )
                            ChronoTab.ALARM -> AlarmScreen(
                                alarms = alarms,
                                onAddAlarmClick = alarmViewModel::openNewAlarmEditor,
                                onEditAlarmClick = alarmViewModel::openEditAlarmEditor,
                                onToggleAlarm = alarmViewModel::toggleAlarm,
                                onDeleteAlarm = { alarm -> alarmViewModel.deleteAlarm(alarm.id) },
                            )
                            ChronoTab.STOPWATCH -> StopwatchScreen(
                                state = uiState.stopwatch,
                                onStartPauseClick = viewModel::startOrPauseStopwatch,
                                onLapClick = viewModel::recordLap,
                                onResetClick = viewModel::resetStopwatch,
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.isDurationSheetOpen) {
        DurationKeypadSheet(
            digits = uiState.keypadDigits,
            onDigitClick = viewModel::appendKeypadDigit,
            onDoubleZeroClick = viewModel::appendDoubleZero,
            onBackspaceClick = viewModel::backspaceKeypad,
            onClearClick = viewModel::clearKeypad,
            onConfirmClick = viewModel::confirmKeypadDuration,
            onDismiss = viewModel::closeDurationSheet,
        )
    }

    val editor = alarmEditorState
    if (editor != null) {
        AlarmEditorSheet(
            initialState = editor,
            onSave = alarmViewModel::saveAlarm,
            onDelete = editor.editingId?.let { id -> { alarmViewModel.deleteAlarm(id) } },
            onDismiss = alarmViewModel::closeEditor,
        )
    }

    val ringing = ringingAlarm
    if (ringing != null) {
        AlarmRingingDialog(
            alarm = ringing,
            onSnooze = { alarmViewModel.snoozeRingingAlarm(ringing) },
            onDismiss = { alarmViewModel.dismissRingingAlarm(ringing) },
        )
    }
}

@Composable
private fun TabIcon(
    tab: ChronoTab,
    selected: Boolean,
    showActiveDot: Boolean,
) {
    val icon = when (tab) {
        ChronoTab.TIMER -> if (selected) Icons.Rounded.HourglassTop else Icons.Outlined.HourglassEmpty
        ChronoTab.ALARM -> if (selected) Icons.Rounded.Alarm else Icons.Outlined.Alarm
        ChronoTab.STOPWATCH -> if (selected) Icons.Rounded.Timer else Icons.Outlined.Timer
    }

    BadgedBox(
        badge = {
            if (showActiveDot) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                )
            }
        },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
        )
    }
}
