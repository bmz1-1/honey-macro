package com.example.engine

import android.media.AudioManager
import android.media.ToneGenerator

object AudioAlertHelper {

    fun playChime(enabled: Boolean, type: AlertToneType) {
        if (!enabled) return
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
            val tone = when (type) {
                AlertToneType.GOAL_REACHED -> ToneGenerator.TONE_PROP_ACK
                AlertToneType.RARE_SPAWN -> ToneGenerator.TONE_PROP_BEEP2
                AlertToneType.DISCONNECT -> ToneGenerator.TONE_PROP_NACK
                AlertToneType.FIELD_ROTATE -> ToneGenerator.TONE_PROP_BEEP
            }
            toneGen.startTone(tone, 220)
            toneGen.release()
        } catch (_: Exception) {
            // Safe no-op on audio-restricted or headless devices
        }
    }
}

enum class AlertToneType {
    GOAL_REACHED,
    RARE_SPAWN,
    DISCONNECT,
    FIELD_ROTATE
}
