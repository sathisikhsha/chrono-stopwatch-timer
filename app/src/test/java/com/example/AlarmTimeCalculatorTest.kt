package com.example

import com.example.alarm.AlarmEntity
import com.example.alarm.AlarmTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AlarmTimeCalculatorTest {

    @Test
    fun `day mask toggles and queries accurately`() {
        var mask = 0
        assertFalse(AlarmTimeCalculator.isDaySelected(mask, 1))
        mask = AlarmTimeCalculator.toggleDay(mask, 1) // Monday
        assertTrue(AlarmTimeCalculator.isDaySelected(mask, 1))
        assertEquals(AlarmTimeCalculator.MASK_MON, mask)
        mask = AlarmTimeCalculator.toggleDay(mask, 1)
        assertEquals(0, mask)
    }

    @Test
    fun `one-time alarm schedules today if later else tomorrow`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val laterToday = AlarmTimeCalculator.computeNextTriggerMillis(
            hour = 11,
            minute = 30,
            repeatDaysMask = 0,
            nowMillis = now,
        )
        val calLater = Calendar.getInstance().apply { timeInMillis = laterToday }
        assertEquals(19, calLater.get(Calendar.DAY_OF_MONTH))
        assertEquals(11, calLater.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, calLater.get(Calendar.MINUTE))

        val earlierTomorrow = AlarmTimeCalculator.computeNextTriggerMillis(
            hour = 8,
            minute = 15,
            repeatDaysMask = 0,
            nowMillis = now,
        )
        val calTomorrow = Calendar.getInstance().apply { timeInMillis = earlierTomorrow }
        assertEquals(20, calTomorrow.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, calTomorrow.get(Calendar.HOUR_OF_DAY))
        assertEquals(15, calTomorrow.get(Calendar.MINUTE))
    }

    @Test
    fun `repeating weekday alarm skips weekend`() {
        // Dec 19, 2026 is Saturday
        val saturdayMorning = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val next = AlarmTimeCalculator.computeNextTriggerMillis(
            hour = 7,
            minute = 0,
            repeatDaysMask = AlarmTimeCalculator.MASK_WEEKDAYS,
            nowMillis = saturdayMorning,
        )
        val cal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(Calendar.MONDAY, cal.get(Calendar.DAY_OF_WEEK))
        assertEquals(21, cal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `findNextAlarmTrigger ignores disabled alarms and picks earliest`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val alarms = listOf(
            AlarmEntity(id = 1, hour = 10, minute = 30, isEnabled = false),
            AlarmEntity(id = 2, hour = 14, minute = 0, isEnabled = true),
            AlarmEntity(id = 3, hour = 12, minute = 15, isEnabled = true),
        )
        val next = AlarmTimeCalculator.findNextAlarmTrigger(alarms, now)
        assertNotNull(next)
        assertEquals(3, next?.first?.id)
    }

    @Test
    fun `formatAlarmTime handles 12h and 24h cleanly`() {
        assertEquals("12:00" to "AM", AlarmTimeCalculator.formatAlarmTime(0, 0, is24Hour = false))
        assertEquals("12:30" to "PM", AlarmTimeCalculator.formatAlarmTime(12, 30, is24Hour = false))
        assertEquals("07:05" to "PM", AlarmTimeCalculator.formatAlarmTime(19, 5, is24Hour = false))
        assertEquals("19:05" to null, AlarmTimeCalculator.formatAlarmTime(19, 5, is24Hour = true))
    }
}
