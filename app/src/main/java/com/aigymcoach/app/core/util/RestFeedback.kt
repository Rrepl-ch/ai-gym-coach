package com.aigymcoach.app.core.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator

class RestFeedback(private val context: Context) {

    fun feedback() {
        runCatching {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            vibrator?.vibrate(
                VibrationEffect.createOneShot(200L, VibrationEffect.DEFAULT_AMPLITUDE),
            )
        }
        runCatching {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80).startTone(
                ToneGenerator.TONE_PROP_ACK,
                150,
            )
        }
    }
}
