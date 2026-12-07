package com.example.battle

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

class BattleSoundManager {
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 40)
    } catch (e: Exception) {
        Log.w("BattleSound", "ToneGenerator unavailable", e)
        null
    }

    var enabled: Boolean = true

    fun playDeploy() {
        if (!enabled) return
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
        } catch (_: Exception) {}
    }

    fun playImpact(isHeavy: Boolean = false) {
        if (!enabled) return
        try {
            toneGenerator?.startTone(
                if (isHeavy) ToneGenerator.TONE_CDMA_ABBR_ALERT else ToneGenerator.TONE_PROP_ACK,
                if (isHeavy) 90 else 45
            )
        } catch (_: Exception) {}
    }

    fun playTowerDown() {
        if (!enabled) return
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 180)
        } catch (_: Exception) {}
    }

    fun playVictory(won: Boolean) {
        if (!enabled) return
        try {
            toneGenerator?.startTone(
                if (won) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_CDMA_SOFT_ERROR_LITE,
                260
            )
        } catch (_: Exception) {}
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {}
        toneGenerator = null
    }
}
