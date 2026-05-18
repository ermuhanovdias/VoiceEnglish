package com.example.voiceenglish.progress

import android.app.Application
import android.util.Log
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.voiceenglish.data.authDataStore
import com.example.voiceenglish.data.AchievementDefinition
import com.example.voiceenglish.supabase.ProgressUserIdStore
import com.example.voiceenglish.supabase.SupabaseProvider
import com.example.voiceenglish.supabase.VocabularyRemoteRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

private const val TAG = "UserProgressCoordinator"

private val sessionEmailKey = stringPreferencesKey("session_email")

/**
 * Reloads all per-user progress when the active account changes (login, logout, app start).
 */
class UserProgressCoordinator(
    private val app: Application,
    private val userIdStore: ProgressUserIdStore,
    val gameProgress: GameProgressRepository,
    val voiceExerciseProgress: VoiceExerciseProgressRepository,
    private val vocabularyRemote: VocabularyRemoteRepository,
    val achievements: AchievementRepository,
) {

    private val _sessionRevision = MutableStateFlow(0)
    val sessionRevision: StateFlow<Int> = _sessionRevision.asStateFlow()

    private val _activeProgressKey = MutableStateFlow<String?>(null)
    val activeProgressKey: StateFlow<String?> = _activeProgressKey.asStateFlow()

    suspend fun reloadAllProgress() {
        val key = resolveProgressKey()
        Log.d(TAG, "Reloading progress for key=$key (was ${_activeProgressKey.value})")
        gameProgress.resetForUser(key)
        voiceExerciseProgress.resetForUser(key)
        reloadVocabulary(key)
        gameProgress.recordDailyVisit()
        achievements.resetForUser(key)
        evaluateAchievementsInternal(key)
        _activeProgressKey.value = key
        _sessionRevision.update { it + 1 }
    }

    /** Checks achievements; bumps [sessionRevision] only when something new unlocks. */
    suspend fun checkAchievements() {
        val key = _activeProgressKey.value ?: loadedProgressKeyOrNull() ?: return
        val fresh = evaluateAchievementsInternal(key)
        if (fresh.isNotEmpty()) {
            _sessionRevision.update { it + 1 }
        }
    }

    private suspend fun evaluateAchievementsInternal(progressKey: String): List<AchievementDefinition> {
        return achievements.evaluateAndUnlock(
            progressKey = progressKey,
            totalXp = gameProgress.progressSummary.value.totalXp,
            voiceById = voiceExerciseProgress.progressByExercise.value,
            pictureRoundsCompleted = gameProgress.getPictureRoundsCompleted(),
            masteryRows = vocabularyRemote.mastery.value,
            words = vocabularyRemote.words.value,
        )
    }

    private fun loadedProgressKeyOrNull(): String? = _activeProgressKey.value

    private suspend fun reloadVocabulary(progressKey: String) {
        vocabularyRemote.resetForUser(progressKey, SupabaseProvider.clientOrNull())
    }

    private suspend fun resolveProgressKey(): String {
        val client = SupabaseProvider.clientOrNull()
        if (client != null) {
            return userIdStore.resolveUserId(client)
        }
        val email = app.authDataStore.data
            .map { prefs -> prefs[sessionEmailKey]?.trim()?.lowercase() }
            .first()
        return if (email.isNullOrBlank()) {
            userIdStore.resolveGuestIdOnly()
        } else {
            "local_$email"
        }
    }
}
