package com.example.engine

import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object AudioAlertHelper {
    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun playChime(enabled: Boolean, type: AlertToneType) {
        if (!enabled) return
        audioScope.launch {
            var toneGen: ToneGenerator? = null
            try {
                toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 55)
                val tone = when (type) {
                    AlertToneType.GOAL_REACHED -> ToneGenerator.TONE_PROP_ACK
                    AlertToneType.RARE_SPAWN -> ToneGenerator.TONE_PROP_BEEP2
                    AlertToneType.DISCONNECT -> ToneGenerator.TONE_PROP_NACK
                    AlertToneType.FIELD_ROTATE -> ToneGenerator.TONE_PROP_BEEP
                }
                toneGen.startTone(tone, 220)
                delay(260L)
            } catch (_: Exception) {
                // Safe no-op on audio-restricted or headless devices
            } finally {
                try {
                    toneGen?.release()
                } catch (_: Exception) {
                }
            }
        }
    }
}

enum class AlertToneType {
    GOAL_REACHED,
    RARE_SPAWN,
    DISCONNECT,
    FIELD_ROTATE
}
