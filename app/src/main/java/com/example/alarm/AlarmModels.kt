package com.example.alarm

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar
import java.util.Locale

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val isEnabled: Boolean = true,
    val repeatDaysMask: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val snoozeMinutes: Int = 5,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class RingingAlarmInfo(
    val alarmId: Int,
    val label: String,
    val hour: Int,
    val minute: Int,
    val snoozeMinutes: Int,
    val isSnooze: Boolean = false,
)

object AlarmTimeCalculator {

    const val MASK_SUN = 1 shl 0
    const val MASK_MON = 1 shl 1
    const val MASK_TUE = 1 shl 2
    const val MASK_WED = 1 shl 3
    const val MASK_THU = 1 shl 4
    const val MASK_FRI = 1 shl 5
    const val MASK_SAT = 1 shl 6

    const val MASK_EVERY_DAY = 0b1111111
    const val MASK_WEEKDAYS = MASK_MON or MASK_TUE or MASK_WED or MASK_THU or MASK_FRI
    const val MASK_WEEKENDS = MASK_SUN or MASK_SAT

    fun isDaySelected(mask: Int, dayIndex: Int): Boolean {
        if (dayIndex !in 0..6) return false
        return (mask and (1 shl dayIndex)) != 0
    }

    fun toggleDay(mask: Int, dayIndex: Int): Int {
        if (dayIndex !in 0..6) return mask
        return mask xor (1 shl dayIndex)
    }

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        repeatDaysMask: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long {
        val base = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (repeatDaysMask == 0) {
            if (base.timeInMillis <= nowMillis) {
                base.add(Calendar.DAY_OF_YEAR, 1)
            }
            return base.timeInMillis
        }

        for (offset in 0..7) {
            val candidate = (base.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val dayIndex = candidate.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
            if (isDaySelected(repeatDaysMask, dayIndex) && candidate.timeInMillis > nowMillis) {
                return candidate.timeInMillis
            }
        }

        // Fallback (should never happen with non-zero 7-bit mask)
        return base.apply { add(Calendar.DAY_OF_YEAR, 1) }.timeInMillis
    }

    fun findNextAlarmTrigger(
        alarms: List<AlarmEntity>,
        nowMillis: Long = System.currentTimeMillis(),
    ): Pair<AlarmEntity, Long>? {
        return alarms
            .filter { it.isEnabled }
            .map { alarm ->
                alarm to computeNextTriggerMillis(
                    hour = alarm.hour,
                    minute = alarm.minute,
                    repeatDaysMask = alarm.repeatDaysMask,
                    nowMillis = nowMillis,
                )
            }
            .minByOrNull { it.second }
    }

    fun formatAlarmTime(hour: Int, minute: Int, is24Hour: Boolean): Pair<String, String?> {
        return if (is24Hour) {
            String.format(Locale.US, "%02d:%02d", hour, minute) to null
        } else {
            val displayHour = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val period = if (hour < 12) "AM" else "PM"
            String.format(Locale.US, "%02d:%02d", displayHour, minute) to period
        }
    }

    fun formatAlarmTimeSingle(hour: Int, minute: Int, is24Hour: Boolean): String {
        val (time, period) = formatAlarmTime(hour, minute, is24Hour)
        return if (period != null) "$time $period" else time
    }

    fun computeDurationParts(deltaMillis: Long): Triple<Int, Int, Int> {
        val totalMinutes = ((deltaMillis.coerceAtLeast(0L) + 59_999L) / 60_000L).toInt()
        val days = totalMinutes / (24 * 60)
        val hours = (totalMinutes % (24 * 60)) / 60
        val minutes = totalMinutes % 60
        return Triple(days, hours, minutes)
    }
}
