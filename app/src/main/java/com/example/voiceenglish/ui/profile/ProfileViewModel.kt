package com.example.voiceenglish.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voiceenglish.data.AchievementUiItem
import com.example.voiceenglish.progress.LearningStats
import com.example.voiceenglish.progress.buildLearningStats
import com.example.voiceenglish.requireVoiceEnglishApp
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers

data class ProfileAchievementsState(
    val unlocked: List<AchievementUiItem> = emptyList(),
    val locked: List<AchievementUiItem> = emptyList(),
    val unlockedCount: Int = 0,
    val totalCount: Int = 0,
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.requireVoiceEnglishApp()
    private val gameProgress = app.gameProgressRepository
    private val voiceProgress = app.voiceExerciseProgressRepository
    private val vocabulary = app.vocabularyRemoteRepository
    private val achievements = app.achievementRepository

    val learningStats: StateFlow<LearningStats> = combine(
        gameProgress.progressSummary,
        voiceProgress.progressByExercise,
        vocabulary.mastery,
        vocabulary.words,
    ) { summary, voiceById, masteryRows, words ->
        buildLearningStats(
            summary = summary,
            dayStreak = gameProgress.getDayStreak(),
            pictureRoundsCompleted = gameProgress.getPictureRoundsCompleted(),
            voiceProgress = voiceById,
            masteryRows = masteryRows,
            vocabWordsTotal = words.size,
        )
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LearningStats(),
        )

    val achievementsState: StateFlow<ProfileAchievementsState> = achievements.unlockedIds
        .map {
            val items = achievements.buildUiItems()
            val unlocked = items.filter { item -> item.unlocked }
            val locked = items.filter { item -> !item.unlocked }
            ProfileAchievementsState(
                unlocked = unlocked,
                locked = locked,
                unlockedCount = unlocked.size,
                totalCount = items.size,
            )
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProfileAchievementsState(),
        )
}
