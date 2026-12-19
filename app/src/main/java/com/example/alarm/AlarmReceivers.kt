package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmAlertManager.EXTRA_ALARM_ID, -1)
        if (alarmId == -1) return

        val label = intent.getStringExtra(AlarmAlertManager.EXTRA_ALARM_LABEL).orEmpty()
        val hour = intent.getIntExtra(AlarmAlertManager.EXTRA_ALARM_HOUR, 0)
        val minute = intent.getIntExtra(AlarmAlertManager.EXTRA_ALARM_MINUTE, 0)
        val snoozeMinutes = intent.getIntExtra(AlarmAlertManager.EXTRA_SNOOZE_MINUTES, 5)
        val soundEnabled = intent.getBooleanExtra(AlarmAlertManager.EXTRA_SOUND_ENABLED, true)
        val vibrateEnabled = intent.getBooleanExtra(AlarmAlertManager.EXTRA_VIBRATE_ENABLED, true)
        val isSnooze = intent.getBooleanExtra(AlarmAlertManager.EXTRA_IS_SNOOZE, false)

        val info = RingingAlarmInfo(
            alarmId = alarmId,
            label = label,
            hour = hour,
            minute = minute,
            snoozeMinutes = snoozeMinutes,
            isSnooze = isSnooze,
        )

        AlarmAlertManager.startRinging(
            context = context,
            info = info,
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled,
        )

        if (!isSnooze) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = ChronoDatabase.getInstance(appContext).alarmDao()
                    val alarm = dao.getById(alarmId)
                    if (alarm != null) {
                        if (alarm.repeatDaysMask == 0) {
                            dao.setEnabled(alarm.id, false)
                        } else if (alarm.isEnabled) {
                            AlarmScheduler.scheduleAlarm(appContext, alarm)
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class AlarmActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getIntExtra(AlarmAlertManager.EXTRA_ALARM_ID, -1)
        when (intent.action) {
            AlarmAlertManager.ACTION_DISMISS -> {
                AlarmAlertManager.stopRinging(context, if (alarmId >= 0) alarmId else null)
            }
            AlarmAlertManager.ACTION_SNOOZE -> {
                val info = RingingAlarmInfo(
                    alarmId = if (alarmId >= 0) alarmId else 0,
                    label = intent.getStringExtra(AlarmAlertManager.EXTRA_ALARM_LABEL).orEmpty(),
                    hour = intent.getIntExtra(AlarmAlertManager.EXTRA_ALARM_HOUR, 0),
                    minute = intent.getIntExtra(AlarmAlertManager.EXTRA_ALARM_MINUTE, 0),
                    snoozeMinutes = intent.getIntExtra(AlarmAlertManager.EXTRA_SNOOZE_MINUTES, 5),
                    isSnooze = true,
                )
                AlarmAlertManager.snoozeActive(context, info)
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
        if (intent.action !in validActions) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alarms = ChronoDatabase.getInstance(appContext).alarmDao().getEnabledAlarms()
                alarms.forEach { alarm ->
                    AlarmScheduler.scheduleAlarm(appContext, alarm)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
