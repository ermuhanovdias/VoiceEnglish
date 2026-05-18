package com.example.voiceenglish.progress

import com.example.voiceenglish.data.VocabMastery
import com.example.voiceenglish.data.VoiceExerciseProgress
import com.example.voiceenglish.data.VoiceExerciseCatalog
import java.time.LocalDate
import java.time.format.DateTimeParseException

data class LearningStats(
    val totalXp: Int = 0,
    val level: Int = 1,
    val xpIntoLevel: Int = 0,
    val xpForNextLevel: Int = ProgressSummary.XP_PER_LEVEL,
    val dayStreak: Int = 0,
    val pictureRoundsCompleted: Int = 0,
    val voiceExercisesCompleted: Int = 0,
    val voiceExercisesTotal: Int = VoiceExerciseCatalog.exercises.size,
    val vocabWordsUnlocked: Int = 0,
    val vocabWordsTotal: Int = 0,
)

object DayStreakLogic {

    fun updateStreak(currentStreak: Int, lastActiveDate: String?, today: LocalDate = LocalDate.now()): Pair<Int, String> {
        val todayStr = today.toString()
        if (lastActiveDate.isNullOrBlank()) {
            return 1 to todayStr
        }
        val last = parseDate(lastActiveDate) ?: return 1 to todayStr
        return when {
            last == today -> currentStreak.coerceAtLeast(1) to todayStr
            last == today.minusDays(1) -> (currentStreak.coerceAtLeast(1) + 1) to todayStr
            else -> 1 to todayStr
        }
    }

    private fun parseDate(raw: String): LocalDate? {
        return try {
            LocalDate.parse(raw.trim())
        } catch (_: DateTimeParseException) {
            null
        }
    }
}

fun buildLearningStats(
    summary: ProgressSummary,
    dayStreak: Int,
    pictureRoundsCompleted: Int,
    voiceProgress: Map<String, VoiceExerciseProgress>,
    masteryRows: List<VocabMastery>,
    vocabWordsTotal: Int,
): LearningStats {
    val voiceTotal = VoiceExerciseCatalog.exercises.size
    val voiceDone = voiceProgress.values.count { it.completed }
    val vocabUnlocked = masteryRows.count { it.unlocked }
    return LearningStats(
        totalXp = summary.totalXp,
        level = summary.level,
        xpIntoLevel = summary.xpIntoLevel,
        xpForNextLevel = summary.xpForNextLevel,
        dayStreak = dayStreak,
        pictureRoundsCompleted = pictureRoundsCompleted,
        voiceExercisesCompleted = voiceDone,
        voiceExercisesTotal = voiceTotal,
        vocabWordsUnlocked = vocabUnlocked,
        vocabWordsTotal = vocabWordsTotal,
    )
}
