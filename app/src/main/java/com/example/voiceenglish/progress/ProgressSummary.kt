package com.example.voiceenglish.progress

/**
 * Gamified snapshot for UI (Duolingo-like level curve, voice-first).
 */
data class ProgressSummary(
    val totalXp: Int = 0,
    val level: Int = 1,
    val xpIntoLevel: Int = 0,
    val xpForNextLevel: Int = XP_PER_LEVEL,
) {
    companion object {
        const val XP_PER_LEVEL: Int = 100
    }
}

fun progressFromTotalXp(totalXp: Int): ProgressSummary {
    val per = ProgressSummary.XP_PER_LEVEL
    val level = 1 + totalXp / per
    val into = totalXp % per
    return ProgressSummary(
        totalXp = totalXp,
        level = level,
        xpIntoLevel = into,
        xpForNextLevel = per,
    )
}

fun xpForPhraseScore(score: Float, phraseDifficulty: Int, allWordsWrong: Boolean = false): Int {
    if (allWordsWrong) return 0
    val tier = phraseDifficulty.coerceIn(1, 3)
    val base = when {
        score >= 0.95f -> 18
        score >= 0.85f -> 14
        score >= 0.72f -> 10
        score >= 0.55f -> 6
        else -> 0
    }
    if (base == 0) return 0
    val mult = 0.75f + 0.12f * tier
    return (base * mult).toInt().coerceIn(1, 40)
}
