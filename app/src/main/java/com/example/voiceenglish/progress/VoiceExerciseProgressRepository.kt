package com.example.voiceenglish.progress

import android.app.Application
import android.util.Log
import com.example.voiceenglish.data.VoiceExerciseProgress
import com.example.voiceenglish.supabase.SupabaseGameSchema
import com.example.voiceenglish.supabase.SupabaseProvider
import com.example.voiceenglish.supabase.VoiceExerciseProgressDto
import com.example.voiceenglish.supabase.toDomain
import com.example.voiceenglish.supabase.toDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

const val VOICE_EXERCISE_PASS_SCORE: Float = 0.72f

private const val TAG = "VoiceExerciseProgressRepository"

data class PhrasePassOutcome(
    val newMask: Int,
    val exerciseCompleted: Boolean,
    val becameCompletedThisAttempt: Boolean,
)

class VoiceExerciseProgressRepository(
    @Suppress("UNUSED_PARAMETER") app: Application,
) {

    private val _progressById = MutableStateFlow<Map<String, VoiceExerciseProgress>>(emptyMap())
    val progressByExercise: StateFlow<Map<String, VoiceExerciseProgress>> = _progressById.asStateFlow()

    private var loadedProgressKey: String? = null
    private val offlineByUser = mutableMapOf<String, Map<String, VoiceExerciseProgress>>()

    private suspend fun clientOrNull(): SupabaseClient? = SupabaseProvider.clientOrNull()

    suspend fun resetForUser(progressKey: String) {
        persistOfflineSnapshot()
        loadedProgressKey = progressKey
        val client = clientOrNull()
        if (client != null && !progressKey.startsWith("local_")) {
            try {
                val list = client.from(SupabaseGameSchema.TABLE_VOICE_EXERCISE_PROGRESS).select {
                    filter { eq("user_id", progressKey) }
                }.decodeList<VoiceExerciseProgressDto>().map { it.toDomain() }
                _progressById.value = list.associateBy { it.exerciseId }
            } catch (e: Exception) {
                Log.e(TAG, "resetForUser remote load failed", e)
                _progressById.value = emptyMap()
            }
        } else {
            _progressById.value = offlineByUser[progressKey].orEmpty()
        }
    }

    suspend fun refresh() {
        val key = loadedProgressKey ?: return
        resetForUser(key)
    }

    private fun peek(exerciseId: String): VoiceExerciseProgress? =
        _progressById.value[exerciseId]

    /** In-memory progress for [exerciseId] (no network refresh). */
    fun peekProgress(exerciseId: String): VoiceExerciseProgress? = peek(exerciseId)

    @Deprecated("Use peekProgress; full refresh is expensive on the UI thread path.")
    suspend fun getOnce(exerciseId: String): VoiceExerciseProgress? = peek(exerciseId)

    suspend fun recordPhrasePassed(
        exerciseId: String,
        phraseIndex: Int,
        phraseCount: Int,
        score: Float,
    ): PhrasePassOutcome = withContext(Dispatchers.IO) {
        recordPhrasePassedInternal(exerciseId, phraseIndex, phraseCount, score)
    }

    private suspend fun recordPhrasePassedInternal(
        exerciseId: String,
        phraseIndex: Int,
        phraseCount: Int,
        score: Float,
    ): PhrasePassOutcome {
        if (phraseCount <= 0 || phraseIndex !in 0 until phraseCount) {
            val row = peek(exerciseId)
            return PhrasePassOutcome(
                newMask = row?.passedPhraseMask ?: 0,
                exerciseCompleted = row?.completed ?: false,
                becameCompletedThisAttempt = false,
            )
        }
        if (score < VOICE_EXERCISE_PASS_SCORE) {
            val row = peek(exerciseId)
            return PhrasePassOutcome(
                newMask = row?.passedPhraseMask ?: 0,
                exerciseCompleted = row?.completed ?: false,
                becameCompletedThisAttempt = false,
            )
        }
        val fullMask = (1 shl phraseCount) - 1
        val bit = 1 shl phraseIndex
        val existing = peek(exerciseId)
        val wasComplete = existing?.completed == true
        val baseMask = existing?.passedPhraseMask ?: 0
        val newMask = baseMask or bit
        val completed = newMask == fullMask
        val next = VoiceExerciseProgress(
            exerciseId = exerciseId,
            passedPhraseMask = newMask,
            completed = completed,
        )
        val updated = _progressById.value.toMutableMap().apply { put(exerciseId, next) }
        if (updated != _progressById.value) {
            _progressById.value = updated
        }

        val key = loadedProgressKey
        val client = clientOrNull()
        if (client != null && key != null && !key.startsWith("local_")) {
            try {
                client.from(SupabaseGameSchema.TABLE_VOICE_EXERCISE_PROGRESS).upsert(next.toDto(key))
            } catch (e: Exception) {
                Log.e(TAG, "upsert voice exercise progress failed", e)
            }
        } else if (key != null) {
            offlineByUser[key] = updated
        }
        return PhrasePassOutcome(
            newMask = newMask,
            exerciseCompleted = completed,
            becameCompletedThisAttempt = completed && !wasComplete,
        )
    }

    private fun persistOfflineSnapshot() {
        val key = loadedProgressKey ?: return
        val client = SupabaseProvider.clientOrNull()
        if (client != null && !key.startsWith("local_")) return
        offlineByUser[key] = _progressById.value
    }
}
