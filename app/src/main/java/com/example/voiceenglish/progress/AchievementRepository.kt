package com.example.voiceenglish.progress

import android.util.Log
import com.example.voiceenglish.data.AchievementCatalog
import com.example.voiceenglish.data.AchievementDefinition
import com.example.voiceenglish.data.AchievementProgressSnapshot
import com.example.voiceenglish.data.AchievementUiItem
import com.example.voiceenglish.data.VocabMastery
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.data.VoiceExerciseProgress
import com.example.voiceenglish.data.buildAchievementProgressSnapshot
import com.example.voiceenglish.supabase.SupabaseGameSchema
import com.example.voiceenglish.supabase.SupabaseProvider
import com.example.voiceenglish.supabase.UserAchievementDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

private const val TAG = "AchievementRepository"

class AchievementRepository {

    private val _unlockedIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedIds: StateFlow<Set<String>> = _unlockedIds.asStateFlow()

    private val _newlyUnlocked = MutableStateFlow<List<AchievementDefinition>>(emptyList())
    val newlyUnlocked: StateFlow<List<AchievementDefinition>> = _newlyUnlocked.asStateFlow()

    private var loadedProgressKey: String? = null
    private val offlineUnlocked = mutableMapOf<String, Set<String>>()

    suspend fun resetForUser(progressKey: String) {
        loadedProgressKey = progressKey
        val client = SupabaseProvider.clientOrNull()
        _unlockedIds.value = if (client != null && !progressKey.startsWith("local_")) {
            try {
                client.from(SupabaseGameSchema.TABLE_USER_ACHIEVEMENTS).select {
                    filter { eq("user_id", progressKey) }
                }.decodeList<UserAchievementDto>().map { it.achievementId }.toSet()
            } catch (e: Exception) {
                Log.e(TAG, "load achievements remote failed", e)
                offlineUnlocked[progressKey].orEmpty()
            }
        } else {
            offlineUnlocked[progressKey].orEmpty()
        }
    }

    fun buildUiItems(): List<AchievementUiItem> {
        val unlocked = _unlockedIds.value
        return AchievementCatalog.all.map { def ->
            AchievementUiItem(definition = def, unlocked = def.id in unlocked)
        }
    }

    suspend fun evaluateAndUnlock(
        progressKey: String,
        totalXp: Int,
        voiceById: Map<String, VoiceExerciseProgress>,
        pictureRoundsCompleted: Int,
        masteryRows: List<VocabMastery>,
        words: List<VocabWord>,
    ): List<AchievementDefinition> {
        if (loadedProgressKey != progressKey) {
            resetForUser(progressKey)
        }
        val snap = buildAchievementProgressSnapshot(
            totalXp = totalXp,
            voiceExercisesCompleted = voiceById.values.count { it.completed },
            pictureRoundsCompleted = pictureRoundsCompleted,
            vocabCardsUnlocked = masteryRows.count { it.unlocked },
            vocabCardsTotal = words.size,
        )
        return evaluateAndUnlock(progressKey, snap)
    }

    suspend fun evaluateAndUnlock(
        progressKey: String,
        snapshot: AchievementProgressSnapshot,
    ): List<AchievementDefinition> {
        val current = _unlockedIds.value.toMutableSet()
        val fresh = mutableListOf<AchievementDefinition>()
        for (def in AchievementCatalog.all) {
            if (def.id in current) continue
            if (!AchievementCatalog.isConditionMet(def.condition, snapshot)) continue
            current.add(def.id)
            fresh.add(def)
        }
        if (fresh.isEmpty()) return emptyList()
        persistUnlocked(progressKey, fresh.map { it.id })
        _unlockedIds.value = current
        _newlyUnlocked.value = fresh
        return fresh
    }

    fun consumeNewlyUnlockedBanner() {
        _newlyUnlocked.value = emptyList()
    }

    private suspend fun persistUnlocked(progressKey: String, ids: List<String>) {
        if (ids.isEmpty()) return
        val now = Instant.now().toString()
        val rows = ids.map { id ->
            UserAchievementDto(userId = progressKey, achievementId = id, unlockedAt = now)
        }
        val client = SupabaseProvider.clientOrNull()
        if (client != null && !progressKey.startsWith("local_")) {
            try {
                client.from(SupabaseGameSchema.TABLE_USER_ACHIEVEMENTS).upsert(rows)
            } catch (e: Exception) {
                Log.e(TAG, "persist achievements remote failed", e)
            }
        }
        val merged = offlineUnlocked.getOrDefault(progressKey, emptySet()) + ids
        offlineUnlocked[progressKey] = merged
    }
}
