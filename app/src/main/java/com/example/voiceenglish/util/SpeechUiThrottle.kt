package com.example.voiceenglish.util

import android.os.SystemClock

/**
 * Limits partial speech recognition UI updates to reduce Compose recomposition churn.
 */
class SpeechUiThrottle(private val minIntervalMs: Long = 100L) {

    private var lastEmitMs: Long = 0L

    fun shouldEmit(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastEmitMs < minIntervalMs) return false
        lastEmitMs = now
        return true
    }

    fun reset() {
        lastEmitMs = 0L
    }
}
