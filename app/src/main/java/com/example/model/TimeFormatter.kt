package com.example.model

import java.util.Locale

object TimeFormatter {

    fun formatCountdown(millis: Long): String {
        val clamped = millis.coerceAtLeast(0L)
        val totalSeconds = if (clamped == 0L) 0L else (clamped + 999L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatStopwatchMain(millis: Long): String {
        val clamped = millis.coerceAtLeast(0L)
        val totalSeconds = clamped / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatStopwatchCentiseconds(millis: Long): String {
        val clamped = millis.coerceAtLeast(0L)
        val centis = (clamped % 1000L) / 10L
        return String.format(Locale.US, ".%02d", centis)
    }

    fun formatStopwatchFull(millis: Long): String {
        return formatStopwatchMain(millis) + formatStopwatchCentiseconds(millis)
    }

    fun keypadDigitsToMillis(digits: String): Long {
        if (digits.isBlank()) return 0L
        val clean = digits.filter { it.isDigit() }.takeLast(6).padStart(6, '0')
        val hours = clean.substring(0, 2).toLongOrNull() ?: 0L
        val minutes = clean.substring(2, 4).toLongOrNull() ?: 0L
        val seconds = clean.substring(4, 6).toLongOrNull() ?: 0L
        return ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L
    }

    fun formatKeypadSlots(digits: String): Triple<String, String, String> {
        val clean = digits.filter { it.isDigit() }.takeLast(6).padStart(6, '0')
        return Triple(
            clean.substring(0, 2),
            clean.substring(2, 4),
            clean.substring(4, 6),
        )
    }
}
