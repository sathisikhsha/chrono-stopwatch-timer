package com.example

import com.example.model.CountdownStatus
import com.example.model.TimeFormatter
import com.example.ui.TimerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private var fakeNow = 10_000L

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeNow = 10_000L
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `formatCountdown displays mm ss and hh mm ss accurately`() {
        assertEquals("00:00", TimeFormatter.formatCountdown(0L))
        assertEquals("00:01", TimeFormatter.formatCountdown(1L))
        assertEquals("05:00", TimeFormatter.formatCountdown(5 * 60_000L))
        assertEquals("01:02:03", TimeFormatter.formatCountdown(3_723_000L))
    }

    @Test
    fun `keypadDigitsToMillis parses digits from right to left`() {
        assertEquals(0L, TimeFormatter.keypadDigitsToMillis(""))
        assertEquals(5_000L, TimeFormatter.keypadDigitsToMillis("5"))
        assertEquals(90_000L, TimeFormatter.keypadDigitsToMillis("130"))
        assertEquals(3_600_000L, TimeFormatter.keypadDigitsToMillis("10000"))
    }

    @Test
    fun `countdown runs down to completion and resets cleanly`() {
        val vm = TimerViewModel(elapsedRealtimeProvider = { fakeNow })
        vm.selectPreset(1)
        assertEquals(60_000L, vm.uiState.value.countdown.remainingMillis)

        vm.startOrPauseCountdown()
        assertEquals(CountdownStatus.RUNNING, vm.uiState.value.countdown.status)

        fakeNow += 25_000L
        vm.tick()
        assertEquals(35_000L, vm.uiState.value.countdown.remainingMillis)

        vm.addOneMinute()
        assertEquals(95_000L, vm.uiState.value.countdown.remainingMillis)

        fakeNow += 95_000L
        vm.tick()
        assertEquals(0L, vm.uiState.value.countdown.remainingMillis)
        assertEquals(CountdownStatus.COMPLETED, vm.uiState.value.countdown.status)

        vm.resetCountdown()
        assertEquals(CountdownStatus.IDLE, vm.uiState.value.countdown.status)
        assertEquals(95_000L, vm.uiState.value.countdown.remainingMillis)
    }

    @Test
    fun `stopwatch tracks elapsed time and identifies fastest and slowest laps`() {
        val vm = TimerViewModel(elapsedRealtimeProvider = { fakeNow })
        vm.startOrPauseStopwatch()
        assertTrue(vm.uiState.value.stopwatch.isRunning)

        fakeNow += 4_000L
        vm.recordLap()

        fakeNow += 2_000L
        vm.recordLap()

        fakeNow += 6_000L
        vm.recordLap()

        val stopwatch = vm.uiState.value.stopwatch
        assertEquals(3, stopwatch.laps.size)
        assertEquals(2, stopwatch.fastestLapNumber)
        assertEquals(3, stopwatch.slowestLapNumber)

        vm.startOrPauseStopwatch()
        assertFalse(vm.uiState.value.stopwatch.isRunning)

        vm.resetStopwatch()
        assertEquals(0L, vm.uiState.value.stopwatch.elapsedMillis)
        assertTrue(vm.uiState.value.stopwatch.laps.isEmpty())
        assertNull(vm.uiState.value.stopwatch.fastestLapNumber)
    }
}
