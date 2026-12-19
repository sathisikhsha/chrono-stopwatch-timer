package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class AlertSoundPlayer(context: Context) {

    private val appContext = context.applicationContext
    private var ringtone: Ringtone? = null
    private var toneGenerator: ToneGenerator? = null
    private var vibrator: Vibrator? = null

    fun playCompletionAlert() {
        playAlarm(soundEnabled = true, vibrateEnabled = false, loop = false)
    }

    fun playAlarm(
        soundEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        loop: Boolean = true,
    ) {
        stop()

        if (soundEnabled) {
            var startedRingtone = false
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

                if (uri != null) {
                    val rt = RingtoneManager.getRingtone(appContext, uri)
                    if (rt != null) {
                        rt.audioAttributes = AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            rt.isLooping = loop
                        }
                        rt.play()
                        ringtone = rt
                        startedRingtone = true
                    }
                }
            } catch (_: Exception) {
                // Fall through to ToneGenerator fallback
            }

            if (!startedRingtone) {
                try {
                    val tg = ToneGenerator(AudioManager.STREAM_ALARM, 90)
                    tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, if (loop) 15000 else 900)
                    toneGenerator = tg
                } catch (_: Exception) {
                    // Audio unavailable
                }
            }
        }

        if (vibrateEnabled) {
            startVibration(loop = loop)
        }
    }

    private fun startVibration(loop: Boolean) {
        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vib != null && vib.hasVibrator()) {
                val timings = longArrayOf(0L, 600L, 400L, 600L, 800L)
                val repeatIndex = if (loop) 0 else -1
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val amplitudes = intArrayOf(0, 255, 0, 255, 0)
                    vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, repeatIndex))
                } else {
                    @Suppress("DEPRECATION")
                    vib.vibrate(timings, repeatIndex)
                }
                vibrator = vib
            }
        } catch (_: Exception) {
            // Vibrator unavailable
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

        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        } catch (_: Exception) {
            // Ignore cleanup errors
        } finally {
            toneGenerator = null
        }

        try {
            vibrator?.cancel()
        } catch (_: Exception) {
            // Ignore cleanup errors
        } finally {
            vibrator = null
        }
    }
}
