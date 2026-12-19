package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.AlertSoundPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AlarmAlertManager {

    const val CHANNEL_ID = "chrono_alarms_channel"
    const val NOTIFICATION_ID_BASE = 4100

    const val ACTION_DISMISS = "com.example.alarm.ACTION_DISMISS"
    const val ACTION_SNOOZE = "com.example.alarm.ACTION_SNOOZE"

    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
    const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_SOUND_ENABLED = "extra_sound_enabled"
    const val EXTRA_VIBRATE_ENABLED = "extra_vibrate_enabled"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"

    private val _ringingAlarm = MutableStateFlow<RingingAlarmInfo?>(null)
    val ringingAlarm: StateFlow<RingingAlarmInfo?> = _ringingAlarm.asStateFlow()

    @Volatile
    private var activeSoundPlayer: AlertSoundPlayer? = null

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.alarm_notification_channel_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = context.getString(R.string.alarm_notification_channel_desc)
                    // Sound and vibration are handled directly by AlertSoundPlayer so stop/dismiss is instant
                    setSound(null, null)
                    enableVibration(false)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun startRinging(
        context: Context,
        info: RingingAlarmInfo,
        soundEnabled: Boolean,
        vibrateEnabled: Boolean,
    ) {
        val appContext = context.applicationContext
        ensureNotificationChannel(appContext)
        _ringingAlarm.value = info

        if (activeSoundPlayer == null) {
            activeSoundPlayer = AlertSoundPlayer(appContext)
        }
        activeSoundPlayer?.playAlarm(
            soundEnabled = soundEnabled,
            vibrateEnabled = vibrateEnabled,
            loop = true,
        )

        postRingingNotification(appContext, info)
    }

    fun stopRinging(context: Context, alarmId: Int? = null) {
        val appContext = context.applicationContext
        activeSoundPlayer?.stop()

        val idToCancel = alarmId ?: _ringingAlarm.value?.alarmId
        _ringingAlarm.value = null

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (idToCancel != null) {
            manager.cancel(NOTIFICATION_ID_BASE + idToCancel)
        } else {
            manager.cancelAll()
        }
    }

    fun snoozeActive(context: Context, info: RingingAlarmInfo) {
        val appContext = context.applicationContext
        stopRinging(appContext, info.alarmId)
        AlarmScheduler.scheduleSnooze(appContext, info)
    }

    private fun postRingingNotification(context: Context, info: RingingAlarmInfo) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_ALARM_ID, info.alarmId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            info.alarmId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = ACTION_DISMISS
            putExtra(EXTRA_ALARM_ID, info.alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            10_000 + info.alarmId,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val snoozeIntent = Intent(context, AlarmActionReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_ALARM_ID, info.alarmId)
            putExtra(EXTRA_ALARM_LABEL, info.label)
            putExtra(EXTRA_ALARM_HOUR, info.hour)
            putExtra(EXTRA_ALARM_MINUTE, info.minute)
            putExtra(EXTRA_SNOOZE_MINUTES, info.snoozeMinutes)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            20_000 + info.alarmId,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val is24Hour = DateFormat.is24HourFormat(context)
        val timeText = AlarmTimeCalculator.formatAlarmTimeSingle(info.hour, info.minute, is24Hour)
        val displayLabel = info.label.ifBlank { context.getString(R.string.alarm_default_label) }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(displayLabel)
            .setContentText(timeText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openPendingIntent)
            .addAction(
                0,
                context.getString(R.string.action_snooze_minutes, info.snoozeMinutes),
                snoozePendingIntent,
            )
            .addAction(
                0,
                context.getString(R.string.action_dismiss),
                dismissPendingIntent,
            )
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID_BASE + info.alarmId, notification)
    }
}
