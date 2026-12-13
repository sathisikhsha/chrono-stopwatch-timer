package com.example.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.model.ChronoEvent
import com.example.model.ChronoTab
import com.example.model.ChronoUiState
import com.example.model.CountdownState
import com.example.model.CountdownStatus
import com.example.model.LapEntry
import com.example.model.StopwatchState
import com.example.model.TimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerViewModel(
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChronoUiState())
    val uiState: StateFlow<ChronoUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ChronoEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<ChronoEvent> = _events.asSharedFlow()

    private var countdownEndTimeMillis: Long = 0L
    private var stopwatchStartTimeMillis: Long = 0L
    private var stopwatchAccumulatedMillis: Long = 0L
    private var lastLapTotalMillis: Long = 0L
    private var tickerJob: Job? = null

    fun selectTab(tab: ChronoTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleSound() {
        _uiState.update { state ->
            val next = !state.isSoundEnabled
            if (!next) {
                _events.tryEmit(ChronoEvent.StopAlert)
            }
            state.copy(isSoundEnabled = next)
        }
    }

    // --- Countdown actions ---

    fun selectPreset(minutes: Int) {
        val durationMillis = minutes * 60_000L
        _events.tryEmit(ChronoEvent.StopAlert)
        _uiState.update { state ->
            state.copy(
                countdown = CountdownState(
                    initialDurationMillis = durationMillis,
                    remainingMillis = durationMillis,
                    status = CountdownStatus.IDLE,
                    selectedPresetMinutes = minutes,
                )
            )
        }
        stopTickerIfIdle()
    }

    fun openDurationSheet() {
        val current = _uiState.value.countdown
        if (current.status == CountdownStatus.RUNNING) return
        _events.tryEmit(ChronoEvent.StopAlert)
        _uiState.update { it.copy(isDurationSheetOpen = true, keypadDigits = "") }
    }

    fun closeDurationSheet() {
        _uiState.update { it.copy(isDurationSheetOpen = false, keypadDigits = "") }
    }

    fun appendKeypadDigit(digit: Char) {
        if (!digit.isDigit()) return
        _uiState.update { state ->
            if (state.keypadDigits.length >= 6) return@update state
            if (state.keypadDigits.isEmpty() && digit == '0') return@update state
            state.copy(keypadDigits = state.keypadDigits + digit)
        }
    }

    fun appendDoubleZero() {
        _uiState.update { state ->
            if (state.keypadDigits.isEmpty() || state.keypadDigits.length >= 6) return@update state
            val toAppend = if (state.keypadDigits.length == 5) "0" else "00"
            state.copy(keypadDigits = state.keypadDigits + toAppend)
        }
    }

    fun backspaceKeypad() {
        _uiState.update { state ->
            if (state.keypadDigits.isEmpty()) state
            else state.copy(keypadDigits = state.keypadDigits.dropLast(1))
        }
    }

    fun clearKeypad() {
        _uiState.update { it.copy(keypadDigits = "") }
    }

    fun confirmKeypadDuration() {
        val millis = TimeFormatter.keypadDigitsToMillis(_uiState.value.keypadDigits)
        if (millis <= 0L) {
            closeDurationSheet()
            return
        }
        _uiState.update { state ->
            state.copy(
                isDurationSheetOpen = false,
                keypadDigits = "",
                countdown = CountdownState(
                    initialDurationMillis = millis,
                    remainingMillis = millis,
                    status = CountdownStatus.IDLE,
                    selectedPresetMinutes = null,
                ),
            )
        }
        stopTickerIfIdle()
    }

    fun startOrPauseCountdown() {
        val current = _uiState.value.countdown
        val now = elapsedRealtimeProvider()
        when (current.status) {
            CountdownStatus.IDLE, CountdownStatus.PAUSED -> {
                if (current.remainingMillis <= 0L) return
                countdownEndTimeMillis = now + current.remainingMillis
                _uiState.update { state ->
                    state.copy(
                        countdown = state.countdown.copy(status = CountdownStatus.RUNNING)
                    )
                }
                ensureTickerRunning()
            }
            CountdownStatus.RUNNING -> {
                val remaining = (countdownEndTimeMillis - now).coerceAtLeast(0L)
                _uiState.update { state ->
                    state.copy(
                        countdown = state.countdown.copy(
                            remainingMillis = remaining,
                            status = CountdownStatus.PAUSED,
                        )
                    )
                }
                stopTickerIfIdle()
            }
            CountdownStatus.COMPLETED -> {
                restartCountdown()
            }
        }
    }

    fun addOneMinute() {
        val now = elapsedRealtimeProvider()
        _events.tryEmit(ChronoEvent.StopAlert)
        _uiState.update { state ->
            val current = state.countdown
            val baseRemaining = when (current.status) {
                CountdownStatus.RUNNING -> (countdownEndTimeMillis - now).coerceAtLeast(0L)
                CountdownStatus.COMPLETED -> 0L
                else -> current.remainingMillis
            }
            val newRemaining = baseRemaining + 60_000L
            val newInitial = maxOf(current.initialDurationMillis, newRemaining)
            if (current.status == CountdownStatus.RUNNING) {
                countdownEndTimeMillis = now + newRemaining
            }
            val nextStatus = if (current.status == CountdownStatus.COMPLETED) {
                CountdownStatus.PAUSED
            } else {
                current.status
            }
            state.copy(
                countdown = current.copy(
                    initialDurationMillis = newInitial,
                    remainingMillis = newRemaining,
                    status = nextStatus,
                    selectedPresetMinutes = null,
                )
            )
        }
    }

    fun resetCountdown() {
        _events.tryEmit(ChronoEvent.StopAlert)
        _uiState.update { state ->
            val initial = state.countdown.initialDurationMillis
            state.copy(
                countdown = state.countdown.copy(
                    remainingMillis = initial,
                    status = CountdownStatus.IDLE,
                )
            )
        }
        stopTickerIfIdle()
    }

    fun dismissCompletion() {
        resetCountdown()
    }

    fun restartCountdown() {
        _events.tryEmit(ChronoEvent.StopAlert)
        val initial = _uiState.value.countdown.initialDurationMillis
        if (initial <= 0L) return
        val now = elapsedRealtimeProvider()
        countdownEndTimeMillis = now + initial
        _uiState.update { state ->
            state.copy(
                countdown = state.countdown.copy(
                    remainingMillis = initial,
                    status = CountdownStatus.RUNNING,
                )
            )
        }
        ensureTickerRunning()
    }

    // --- Stopwatch actions ---

    fun startOrPauseStopwatch() {
        val current = _uiState.value.stopwatch
        val now = elapsedRealtimeProvider()
        if (current.isRunning) {
            val total = stopwatchAccumulatedMillis + (now - stopwatchStartTimeMillis)
            stopwatchAccumulatedMillis = total
            _uiState.update { state ->
                state.copy(
                    stopwatch = state.stopwatch.copy(
                        elapsedMillis = total,
                        isRunning = false,
                    )
                )
            }
            stopTickerIfIdle()
        } else {
            stopwatchStartTimeMillis = now
            _uiState.update { state ->
                state.copy(
                    stopwatch = state.stopwatch.copy(isRunning = true)
                )
            }
            ensureTickerRunning()
        }
    }

    fun recordLap() {
        val current = _uiState.value.stopwatch
        if (!current.isRunning) return
        val now = elapsedRealtimeProvider()
        val total = stopwatchAccumulatedMillis + (now - stopwatchStartTimeMillis)
        val split = (total - lastLapTotalMillis).coerceAtLeast(0L)
        lastLapTotalMillis = total

        val nextNumber = current.laps.size + 1
        val newEntry = LapEntry(
            lapNumber = nextNumber,
            splitMillis = split,
            totalMillis = total,
        )
        val updatedLaps = listOf(newEntry) + current.laps
        val (fastest, slowest) = computeExtremes(updatedLaps)

        _uiState.update { state ->
            state.copy(
                stopwatch = state.stopwatch.copy(
                    elapsedMillis = total,
                    laps = updatedLaps,
                    fastestLapNumber = fastest,
                    slowestLapNumber = slowest,
                )
            )
        }
    }

    fun resetStopwatch() {
        stopwatchAccumulatedMillis = 0L
        stopwatchStartTimeMillis = 0L
        lastLapTotalMillis = 0L
        _uiState.update { state ->
            state.copy(stopwatch = StopwatchState())
        }
        stopTickerIfIdle()
    }

    // --- Ticker loop ---

    private fun ensureTickerRunning() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive) {
                tick()
                val state = _uiState.value
                if (state.countdown.status != CountdownStatus.RUNNING && !state.stopwatch.isRunning) {
                    break
                }
                delay(25L)
            }
        }
    }

    private fun stopTickerIfIdle() {
        val state = _uiState.value
        if (state.countdown.status != CountdownStatus.RUNNING && !state.stopwatch.isRunning) {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    internal fun tick() {
        val now = elapsedRealtimeProvider()
        var completedNow = false

        _uiState.update { state ->
            var nextCountdown = state.countdown
            if (nextCountdown.status == CountdownStatus.RUNNING) {
                val remaining = (countdownEndTimeMillis - now).coerceAtLeast(0L)
                if (remaining == 0L) {
                    completedNow = true
                    nextCountdown = nextCountdown.copy(
                        remainingMillis = 0L,
                        status = CountdownStatus.COMPLETED,
                    )
                } else {
                    nextCountdown = nextCountdown.copy(remainingMillis = remaining)
                }
            }

            var nextStopwatch = state.stopwatch
            if (nextStopwatch.isRunning) {
                val total = stopwatchAccumulatedMillis + (now - stopwatchStartTimeMillis)
                nextStopwatch = nextStopwatch.copy(elapsedMillis = total)
            }

            state.copy(
                countdown = nextCountdown,
                stopwatch = nextStopwatch,
            )
        }

        if (completedNow) {
            _events.tryEmit(ChronoEvent.CountdownCompleted)
            stopTickerIfIdle()
        }
    }

    private fun computeExtremes(laps: List<LapEntry>): Pair<Int?, Int?> {
        if (laps.size < 2) return null to null
        val fastest = laps.minByOrNull { it.splitMillis }?.lapNumber
        val slowest = laps.maxByOrNull { it.splitMillis }?.lapNumber
        return if (fastest == slowest) null to null else fastest to slowest
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
    }
}
