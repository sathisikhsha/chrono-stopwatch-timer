package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.media.AudioManager

class AlertSoundPlayer(context: Context) {

    private val appContext = context.applicationContext
    private var ringtone: Ringtone? = null

    fun playCompletionAlert() {
        stop()
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            if (uri != null) {
                val rt = RingtoneManager.getRingtone(appContext, uri)
                if (rt != null) {
                    rt.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    rt.play()
                    ringtone = rt
                    return
                }
            }
        } catch (_: Exception) {
            // Fall through to ToneGenerator fallback
        }

        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 85)
            toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 900)
        } catch (_: Exception) {
            // Audio unavailable in headless/restricted environment
        }
    }

    fun stop() {
        try {
            ringtone?.let {
                if (it.isPlaying) {
                    it.stop()
                }
            }
        } catch (_: Exception) {
            // Ignore cleanup errors
        } finally {
            ringtone = null
        }
    }
}
