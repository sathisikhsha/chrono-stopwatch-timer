package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import java.util.Calendar

object AlarmScheduler {

    private const val SNOOZE_REQUEST_OFFSET = 50_000

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarmManager.canScheduleExactAlarms()
    }

    fun scheduleAlarm(context: Context, alarm: AlarmEntity): Long? {
        if (!alarm.isEnabled) {
            cancelAlarm(context, alarm.id)
            return null
        }

        val triggerAtMillis = AlarmTimeCalculator.computeNextTriggerMillis(
            hour = alarm.hour,
            minute = alarm.minute,
            repeatDaysMask = alarm.repeatDaysMask,
        )

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmAlertManager.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmAlertManager.EXTRA_ALARM_LABEL, alarm.label)
            putExtra(AlarmAlertManager.EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(AlarmAlertManager.EXTRA_ALARM_MINUTE, alarm.minute)
            putExtra(AlarmAlertManager.EXTRA_SNOOZE_MINUTES, alarm.snoozeMinutes)
            putExtra(AlarmAlertManager.EXTRA_SOUND_ENABLED, alarm.soundEnabled)
            putExtra(AlarmAlertManager.EXTRA_VIBRATE_ENABLED, alarm.vibrateEnabled)
            putExtra(AlarmAlertManager.EXTRA_IS_SNOOZE, false)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        setSystemAlarm(context, alarm.id, triggerAtMillis, pendingIntent)
        return triggerAtMillis
    }

    fun scheduleSnooze(context: Context, info: RingingAlarmInfo): Long {
        val triggerAtMillis = System.currentTimeMillis() + info.snoozeMinutes * 60_000L
        val cal = Calendar.getInstance().apply { timeInMillis = triggerAtMillis }
        val snoozeHour = cal.get(Calendar.HOUR_OF_DAY)
        val snoozeMinute = cal.get(Calendar.MINUTE)

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmAlertManager.EXTRA_ALARM_ID, info.alarmId)
            putExtra(AlarmAlertManager.EXTRA_ALARM_LABEL, info.label)
            putExtra(AlarmAlertManager.EXTRA_ALARM_HOUR, snoozeHour)
            putExtra(AlarmAlertManager.EXTRA_ALARM_MINUTE, snoozeMinute)
            putExtra(AlarmAlertManager.EXTRA_SNOOZE_MINUTES, info.snoozeMinutes)
            putExtra(AlarmAlertManager.EXTRA_SOUND_ENABLED, true)
            putExtra(AlarmAlertManager.EXTRA_VIBRATE_ENABLED, true)
            putExtra(AlarmAlertManager.EXTRA_IS_SNOOZE, true)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            SNOOZE_REQUEST_OFFSET + info.alarmId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        setSystemAlarm(context, SNOOZE_REQUEST_OFFSET + info.alarmId, triggerAtMillis, pendingIntent)
        return triggerAtMillis
    }

    fun cancelAlarm(context: Context, alarmId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val regularIntent = Intent(context, AlarmReceiver::class.java)
        val regularPi = PendingIntent.getBroadcast(
            context,
            alarmId,
            regularIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        regularPi?.let {
            alarmManager.cancel(it)
            it.cancel()
        }

        val snoozePi = PendingIntent.getBroadcast(
            context,
            SNOOZE_REQUEST_OFFSET + alarmId,
            regularIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        snoozePi?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun setSystemAlarm(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        operation: PendingIntent,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = canScheduleExactAlarms(context)

        try {
            if (canExact) {
                val showIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val showPi = PendingIntent.getActivity(
                    context,
                    requestCode,
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPi)
                alarmManager.setAlarmClock(info, operation)
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    operation,
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                operation,
            )
        }
    }
}
