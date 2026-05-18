package com.example.voiceenglish.progress

import android.app.Application
import android.util.Log
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.supabase.PlayerProgressDto
import com.example.voiceenglish.supabase.SupabaseGameSchema
import com.example.voiceenglish.supabase.SupabaseProvider
import com.example.voiceenglish.supabase.VocabMasteryDto
import com.example.voiceenglish.supabase.VocabWordDto
import com.example.voiceenglish.supabase.toDomain
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

private const val TAG = "GameProgressRepository"

data class RecordedXp(
    val gain: Int,
    val summary: ProgressSummary,
)

class GameProgressRepository(
    @Suppress("UNUSED_PARAMETER") app: Application,
) {

    private val _progressSummary = MutableStateFlow(progressFromTotalXp(0))
    val progressSummary: StateFlow<ProgressSummary> = _progressSummary.asStateFlow()

    private var loadedProgressKey: String? = null
    private var memTotalXp: Int = 0
    private var memPictureRound: Int = 0
    private var memDayStreak: Int = 0
    private var memLastActiveDate: String? = null
    private val offlineByUser = mutableMapOf<String, PlayerProgressDto>()

    /** Called after XP unlock count changes so vocabulary UI updates without full reload. */
    var onTotalXpChanged: ((Int) -> Unit)? = null

    private var lastRemoteUnlockCount: Int = -1
    private var cachedVocabOrdered: List<VocabWord>? = null

    private suspend fun clientOrNull(): SupabaseClient? = SupabaseProvider.clientOrNull()

    /** Switches in-memory state to [progressKey] and loads from Supabase or offline cache. */
    suspend fun resetForUser(progressKey: String) {
        persistOfflineSnapshot()
        loadedProgressKey = progressKey
        memTotalXp = 0
        memPictureRound = 0
        memDayStreak = 0
        memLastActiveDate = null
        lastRemoteUnlockCount = -1
        cachedVocabOrdered = null
        val client = clientOrNull()
        if (client != null && !progressKey.startsWith("local_")) {
            try {
                ensurePlayerRow(client, progressKey)
                val row = client.from(SupabaseGameSchema.TABLE_PLAYER_PROGRESS).select {
                    filter { eq("user_id", progressKey) }
                }.decodeSingle<PlayerProgressDto>()
                applyRow(row)
            } catch (e: Exception) {
                Log.e(TAG, "resetForUser remote load failed", e)
            }
        } else {
            val cached = offlineByUser[progressKey]
                ?: PlayerProgressDto(userId = progressKey)
            applyRow(cached)
        }
    }

    /** Updates consecutive-day streak when the user opens the app (once per calendar day). */
    suspend fun recordDailyVisit() {
        val key = loadedProgressKey ?: return
        val (newStreak, newDate) = DayStreakLogic.updateStreak(memDayStreak, memLastActiveDate)
        if (newStreak == memDayStreak && newDate == memLastActiveDate) return
        memDayStreak = newStreak
        memLastActiveDate = newDate
        persistCurrentPlayerRow(key)
    }

    fun getDayStreak(): Int = memDayStreak

    fun getPictureRoundsCompleted(): Int = memPictureRound

    suspend fun ensureDefaultProgressRow() {
        val key = loadedProgressKey ?: return
        val client = clientOrNull() ?: return
        if (key.startsWith("local_")) return
        ensurePlayerRow(client, key)
    }

    suspend fun refreshProgressFromRemote() {
        val key = loadedProgressKey
        if (key != null) {
            resetForUser(key)
        }
    }

    suspend fun getPictureNamingRoundIndex(): Int = memPictureRound

    suspend fun recordVoiceAttempt(
        score: Float,
        phraseDifficulty: Int,
        allWordsWrong: Boolean = false,
    ): RecordedXp = withContext(Dispatchers.IO) {
        val gain = xpForPhraseScore(score, phraseDifficulty, allWordsWrong)
        applyXpGain(gain, pictureRoundIndex = memPictureRound)
        RecordedXp(gain = gain, summary = _progressSummary.value)
    }

    suspend fun recordPictureQuizSuccessAndAdvanceRound(newRoundIndex: Int): RecordedXp =
        withContext(Dispatchers.IO) {
            val gain = PICTURE_QUIZ_XP_REWARD
            val safeRound = newRoundIndex.coerceAtLeast(0)
            applyXpGain(gain, pictureRoundIndex = safeRound)
            RecordedXp(gain = gain, summary = _progressSummary.value)
        }

    companion object {
        const val PICTURE_QUIZ_XP_REWARD: Int = 14
    }

    private suspend fun applyXpGain(gain: Int, pictureRoundIndex: Int) {
        if (gain <= 0 && pictureRoundIndex == memPictureRound) return
        val key = requireProgressKey()
        val newTotal = memTotalXp + gain
        val client = clientOrNull()
        if (client != null && !key.startsWith("local_")) {
            try {
                ensurePlayerRow(client, key)
                if (gain > 0) {
                    applyUnlocksForXp(client, key, newTotal)
                }
                memTotalXp = newTotal
                memPictureRound = pictureRoundIndex
                persistCurrentPlayerRow(key)
                if (gain > 0) {
                    onTotalXpChanged?.invoke(newTotal)
                }
            } catch (e: Exception) {
                Log.e(TAG, "applyXpGain remote failed", e)
            }
        } else {
            memTotalXp = newTotal
            memPictureRound = pictureRoundIndex
            offlineByUser[key] = currentRow(key)
            _progressSummary.value = progressFromTotalXp(newTotal)
            if (gain > 0) {
                onTotalXpChanged?.invoke(newTotal)
            }
        }
    }

    private fun requireProgressKey(): String {
        return loadedProgressKey
            ?: throw IllegalStateException("Progress not loaded; call resetForUser first")
    }

    private fun applyRow(row: PlayerProgressDto) {
        memTotalXp = row.totalXp
        memPictureRound = row.pictureRoundIndex
        memDayStreak = row.dayStreak
        memLastActiveDate = row.lastActiveDate
        _progressSummary.value = progressFromTotalXp(memTotalXp)
    }

    private fun currentRow(userId: String) = PlayerProgressDto(
        userId = userId,
        totalXp = memTotalXp,
        pictureRoundIndex = memPictureRound,
        dayStreak = memDayStreak,
        lastActiveDate = memLastActiveDate,
    )

    private suspend fun persistCurrentPlayerRow(key: String) {
        val row = currentRow(key)
        val client = clientOrNull()
        if (client != null && !key.startsWith("local_")) {
            try {
                client.from(SupabaseGameSchema.TABLE_PLAYER_PROGRESS).upsert(row)
            } catch (e: Exception) {
                Log.e(TAG, "persistCurrentPlayerRow failed", e)
            }
        } else {
            offlineByUser[key] = row
        }
        _progressSummary.value = progressFromTotalXp(memTotalXp)
    }

    private fun persistOfflineSnapshot() {
        val key = loadedProgressKey ?: return
        val client = SupabaseProvider.clientOrNull()
        if (client != null && !key.startsWith("local_")) return
        offlineByUser[key] = currentRow(key)
    }

    private suspend fun ensurePlayerRow(c: SupabaseClient, userId: String) {
        val rows = c.from(SupabaseGameSchema.TABLE_PLAYER_PROGRESS).select {
            filter { eq("user_id", userId) }
            limit(1)
        }.decodeList<PlayerProgressDto>()
        if (rows.isEmpty()) {
            c.from(SupabaseGameSchema.TABLE_PLAYER_PROGRESS).insert(
                PlayerProgressDto(userId = userId),
            )
        }
    }

    private suspend fun loadVocabWordsSorted(c: SupabaseClient): List<VocabWord> {
        return c.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).select {
            order(column = "difficulty", order = Order.ASCENDING)
            order(column = "english", order = Order.ASCENDING)
        }.decodeList<VocabWordDto>().map { it.toDomain() }
    }

    private suspend fun applyUnlocksForXp(c: SupabaseClient, userId: String, totalXp: Int) {
        val ordered = cachedVocabOrdered ?: loadVocabWordsSorted(c).sortedWith(
            compareBy<VocabWord>({ it.difficulty })
                .thenBy { it.english.lowercase() }
                .thenBy { it.id },
        ).also { cachedVocabOrdered = it }
        if (ordered.isEmpty()) return
        val unlockCount = (6 + totalXp / 45).coerceIn(1, ordered.size)
        if (unlockCount == lastRemoteUnlockCount) return
        lastRemoteUnlockCount = unlockCount
        val existing = c.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).select {
            filter { eq("user_id", userId) }
        }.decodeList<VocabMasteryDto>().associateBy { it.wordId }
        val upserts = mutableListOf<VocabMasteryDto>()
        for (i in 0 until unlockCount) {
            val w = ordered[i]
            val prev = existing[w.id]
            upserts.add(
                VocabMasteryDto(
                    userId = userId,
                    wordId = w.id,
                    unlocked = true,
                    correctCount = prev?.correctCount ?: 0,
                ),
            )
        }
        if (upserts.isNotEmpty()) {
            c.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).upsert(upserts)
        }
    }
}
