package com.example.model

enum class ChronoTab {
    TIMER,
    ALARM,
    STOPWATCH,
}

enum class CountdownStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
}

data class CountdownState(
    val initialDurationMillis: Long = DEFAULT_COUNTDOWN_MILLIS,
    val remainingMillis: Long = DEFAULT_COUNTDOWN_MILLIS,
    val status: CountdownStatus = CountdownStatus.IDLE,
    val selectedPresetMinutes: Int? = 5,
) {
    val progress: Float
        get() = if (initialDurationMillis > 0L) {
            (remainingMillis.toFloat() / initialDurationMillis.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    companion object {
        const val DEFAULT_COUNTDOWN_MILLIS = 5 * 60_000L
    }
}

data class LapEntry(
    val lapNumber: Int,
    val splitMillis: Long,
    val totalMillis: Long,
)

data class StopwatchState(
    val elapsedMillis: Long = 0L,
    val isRunning: Boolean = false,
    val laps: List<LapEntry> = emptyList(),
    val fastestLapNumber: Int? = null,
    val slowestLapNumber: Int? = null,
)

data class ChronoUiState(
    val activeTab: ChronoTab = ChronoTab.TIMER,
    val isSoundEnabled: Boolean = true,
    val isDurationSheetOpen: Boolean = false,
    val keypadDigits: String = "",
    val countdown: CountdownState = CountdownState(),
    val stopwatch: StopwatchState = StopwatchState(),
)

sealed interface ChronoEvent {
    data object CountdownCompleted : ChronoEvent
    data object StopAlert : ChronoEvent
}
