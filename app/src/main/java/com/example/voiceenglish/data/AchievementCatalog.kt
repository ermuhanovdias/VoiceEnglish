package com.example.voiceenglish.data

import com.example.voiceenglish.data.picturegame.PictureNamingCatalog

enum class AchievementCategory {
    Starter,
    Voice,
    Picture,
    Vocabulary,
}

sealed class AchievementCondition {
    /** Granted when the learner is at the very beginning (no voice/picture progress yet). */
    data object NewPathBeginning : AchievementCondition()

    data class VoiceExercisesCompleted(val minimum: Int) : AchievementCondition()

    data class PictureRoundsCompleted(val minimum: Int) : AchievementCondition()

    data class VocabCardsUnlocked(val minimum: Int) : AchievementCondition()
}

data class AchievementDefinition(
    val id: String,
    val titleKk: String,
    val descriptionKk: String,
    val emoji: String,
    val category: AchievementCategory,
    val condition: AchievementCondition,
    val sortOrder: Int,
)

data class AchievementProgressSnapshot(
    val totalXp: Int = 0,
    val voiceExercisesCompleted: Int = 0,
    val pictureRoundsCompleted: Int = 0,
    val vocabCardsUnlocked: Int = 0,
    val vocabCardsTotal: Int = 0,
)

fun buildAchievementProgressSnapshot(
    totalXp: Int,
    voiceExercisesCompleted: Int,
    pictureRoundsCompleted: Int,
    vocabCardsUnlocked: Int,
    vocabCardsTotal: Int,
): AchievementProgressSnapshot = AchievementProgressSnapshot(
    totalXp = totalXp,
    voiceExercisesCompleted = voiceExercisesCompleted,
    pictureRoundsCompleted = pictureRoundsCompleted,
    vocabCardsUnlocked = vocabCardsUnlocked,
    vocabCardsTotal = vocabCardsTotal,
)

object AchievementCatalog {

    private val pictureRoundTotal = PictureNamingCatalog.rounds.size

    val all: List<AchievementDefinition> = buildList {
        add(
            AchievementDefinition(
                id = "starter_new_path",
                titleKk = "Жаңа жолдың басталуы",
                descriptionKk = "Оқу жолыңызды бастадыңыз — алға!",
                emoji = "🌱",
                category = AchievementCategory.Starter,
                condition = AchievementCondition.NewPathBeginning,
                sortOrder = 0,
            ),
        )
        for (count in 2..20 step 2) {
            add(
                AchievementDefinition(
                    id = "voice_completed_$count",
                    titleKk = "Дыбыс: $count жаттығу",
                    descriptionKk = "$count дыбыстық жаттығуды аяқтаңыз",
                    emoji = "🎤",
                    category = AchievementCategory.Voice,
                    condition = AchievementCondition.VoiceExercisesCompleted(count),
                    sortOrder = 100 + count,
                ),
            )
        }
        add(
            AchievementDefinition(
                id = "picture_first",
                titleKk = "Бірінші сурет",
                descriptionKk = "Суретті атау ойынында бір раунд өтіңіз",
                emoji = "🖼️",
                category = AchievementCategory.Picture,
                condition = AchievementCondition.PictureRoundsCompleted(1),
                sortOrder = 300,
            ),
        )
        add(
            AchievementDefinition(
                id = "picture_five",
                titleKk = "Сурет шебері",
                descriptionKk = "5 раунд аяқтаңыз",
                emoji = "🎨",
                category = AchievementCategory.Picture,
                condition = AchievementCondition.PictureRoundsCompleted(5),
                sortOrder = 301,
            ),
        )
        add(
            AchievementDefinition(
                id = "picture_all",
                titleKk = "Сурет чемпионы",
                descriptionKk = "Барлық $pictureRoundTotal раундты аяқтаңыз",
                emoji = "🏆",
                category = AchievementCategory.Picture,
                condition = AchievementCondition.PictureRoundsCompleted(pictureRoundTotal),
                sortOrder = 302,
            ),
        )
        add(
            AchievementDefinition(
                id = "vocab_first",
                titleKk = "Бірінші карточка",
                descriptionKk = "Бір сөздік карточкасын ашыңыз",
                emoji = "📇",
                category = AchievementCategory.Vocabulary,
                condition = AchievementCondition.VocabCardsUnlocked(1),
                sortOrder = 400,
            ),
        )
        add(
            AchievementDefinition(
                id = "vocab_six",
                titleKk = "Сөз қоры",
                descriptionKk = "6 карточканы ашыңыз",
                emoji = "📚",
                category = AchievementCategory.Vocabulary,
                condition = AchievementCondition.VocabCardsUnlocked(6),
                sortOrder = 401,
            ),
        )
        add(
            AchievementDefinition(
                id = "vocab_twelve",
                titleKk = "Көп сөз",
                descriptionKk = "12 карточканы ашыңыз",
                emoji = "📖",
                category = AchievementCategory.Vocabulary,
                condition = AchievementCondition.VocabCardsUnlocked(12),
                sortOrder = 402,
            ),
        )
        add(
            AchievementDefinition(
                id = "vocab_collector",
                titleKk = "Жинақтаушы",
                descriptionKk = "18 карточканы ашыңыз",
                emoji = "⭐",
                category = AchievementCategory.Vocabulary,
                condition = AchievementCondition.VocabCardsUnlocked(18),
                sortOrder = 403,
            ),
        )
    }.sortedBy { it.sortOrder }

    fun isConditionMet(condition: AchievementCondition, snap: AchievementProgressSnapshot): Boolean {
        return when (condition) {
            AchievementCondition.NewPathBeginning -> {
                snap.voiceExercisesCompleted == 0 && snap.pictureRoundsCompleted == 0
            }
            is AchievementCondition.VoiceExercisesCompleted ->
                snap.voiceExercisesCompleted >= condition.minimum
            is AchievementCondition.PictureRoundsCompleted ->
                snap.pictureRoundsCompleted >= condition.minimum
            is AchievementCondition.VocabCardsUnlocked ->
                snap.vocabCardsUnlocked >= condition.minimum
        }
    }
}

data class AchievementUiItem(
    val definition: AchievementDefinition,
    val unlocked: Boolean,
)
