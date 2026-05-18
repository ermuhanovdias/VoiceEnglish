package com.example.voiceenglish.supabase

import com.example.voiceenglish.data.VocabCard
import com.example.voiceenglish.data.VocabMastery
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.data.VoiceExerciseProgress
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VocabWordDto(
    val id: String,
    val english: String,
    val kazakh: String,
    @SerialName("example_en") val exampleEn: String,
    val difficulty: Int = 2,
)

fun VocabWordDto.toDomain() = VocabWord(
    id = id,
    english = english,
    kazakh = kazakh,
    exampleEn = exampleEn,
    difficulty = difficulty,
)

fun VocabWord.toDto() = VocabWordDto(
    id = id,
    english = english,
    kazakh = kazakh,
    exampleEn = exampleEn,
    difficulty = difficulty,
)

fun VocabCard.toVocabWord() = VocabWord(
    id = id,
    english = english,
    kazakh = kazakh,
    exampleEn = exampleEn,
    difficulty = difficulty,
)

@Serializable
data class VocabMasteryDto(
    @SerialName("user_id") val userId: String,
    @SerialName("word_id") val wordId: String,
    val unlocked: Boolean = false,
    @SerialName("correct_count") val correctCount: Int = 0,
)

fun VocabMasteryDto.toDomain() = VocabMastery(
    wordId = wordId,
    unlocked = unlocked,
    correctCount = correctCount,
)

@Serializable
data class PlayerProgressDto(
    @SerialName("user_id") val userId: String,
    @SerialName("total_xp") val totalXp: Int = 0,
    @SerialName("picture_round_index") val pictureRoundIndex: Int = 0,
    @SerialName("day_streak") val dayStreak: Int = 0,
    @SerialName("last_active_date") val lastActiveDate: String? = null,
)

@Serializable
data class VoiceExerciseProgressDto(
    @SerialName("user_id") val userId: String,
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("passed_phrase_mask") val passedPhraseMask: Int = 0,
    val completed: Boolean = false,
)

fun VoiceExerciseProgressDto.toDomain() = VoiceExerciseProgress(
    exerciseId = exerciseId,
    passedPhraseMask = passedPhraseMask,
    completed = completed,
)

@Serializable
data class UserAchievementDto(
    @SerialName("user_id") val userId: String,
    @SerialName("achievement_id") val achievementId: String,
    @SerialName("unlocked_at") val unlockedAt: String,
)

fun VoiceExerciseProgress.toDto(userId: String) = VoiceExerciseProgressDto(
    userId = userId,
    exerciseId = exerciseId,
    passedPhraseMask = passedPhraseMask,
    completed = completed,
)
