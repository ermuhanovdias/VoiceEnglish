package com.example.voiceenglish.admin

import android.util.Log
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.data.VocabularyDeck
import com.example.voiceenglish.supabase.PlayerProgressDto
import com.example.voiceenglish.supabase.ProfileDto
import com.example.voiceenglish.supabase.SupabaseGameSchema
import com.example.voiceenglish.supabase.SupabaseProvider
import com.example.voiceenglish.supabase.VocabMasteryDto
import com.example.voiceenglish.supabase.VocabWordDto
import com.example.voiceenglish.supabase.VoiceExerciseProgressDto
import com.example.voiceenglish.supabase.toDomain
import com.example.voiceenglish.supabase.toDto
import com.example.voiceenglish.supabase.toVocabWord
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

private const val TAG = "AdminRepository"

data class AdminDashboard(
    val wordCount: Int = 0,
    val playerCount: Int = 0,
    val masteryRowCount: Int = 0,
    val voiceProgressRowCount: Int = 0,
    val profileCount: Int = 0,
)

class AdminRepository {

    fun supabaseAvailable(): Boolean = SupabaseProvider.isConfigured()

    suspend fun fetchDashboard(client: SupabaseClient): AdminDashboard {
        val words = fetchAllWords(client)
        val players = fetchAllPlayerProgress(client)
        val mastery = fetchAllMastery(client)
        val voice = fetchAllVoiceProgress(client)
        val profiles = fetchAllProfiles(client)
        return AdminDashboard(
            wordCount = words.size,
            playerCount = players.size,
            masteryRowCount = mastery.size,
            voiceProgressRowCount = voice.size,
            profileCount = profiles.size,
        )
    }

    suspend fun seedVocabularyDeck(client: SupabaseClient): Int {
        val seed = VocabularyDeck.cards.map { it.toVocabWord().toDto() }
        client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).upsert(seed)
        return seed.size
    }

    suspend fun fetchAllWords(client: SupabaseClient): List<VocabWord> {
        return client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).select {
            order(column = "difficulty", order = Order.ASCENDING)
            order(column = "english", order = Order.ASCENDING)
        }.decodeList<VocabWordDto>().map { it.toDomain() }
    }

    suspend fun upsertWord(client: SupabaseClient, word: VocabWord) {
        client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).upsert(word.toDto())
    }

    suspend fun deleteWord(client: SupabaseClient, wordId: String) {
        client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).delete {
            filter { eq("word_id", wordId) }
        }
        client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).delete {
            filter { eq("id", wordId) }
        }
    }

    suspend fun fetchAllPlayerProgress(client: SupabaseClient): List<PlayerProgressDto> {
        return client.from(SupabaseGameSchema.TABLE_PLAYER_PROGRESS).select {
            order(column = "total_xp", order = Order.DESCENDING)
        }.decodeList<PlayerProgressDto>()
    }

    suspend fun upsertPlayerProgress(client: SupabaseClient, row: PlayerProgressDto) {
        client.from(SupabaseGameSchema.TABLE_PLAYER_PROGRESS).upsert(row)
    }

    suspend fun deletePlayerProgress(client: SupabaseClient, userId: String) {
        client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).delete {
            filter { eq("user_id", userId) }
        }
        client.from(SupabaseGameSchema.TABLE_VOICE_EXERCISE_PROGRESS).delete {
            filter { eq("user_id", userId) }
        }
        client.from(SupabaseGameSchema.TABLE_PLAYER_PROGRESS).delete {
            filter { eq("user_id", userId) }
        }
        deleteProfile(client, userId)
    }

    suspend fun fetchAllMastery(client: SupabaseClient): List<VocabMasteryDto> {
        return client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).select {
            order(column = "user_id", order = Order.ASCENDING)
            order(column = "word_id", order = Order.ASCENDING)
        }.decodeList<VocabMasteryDto>()
    }

    suspend fun upsertMastery(client: SupabaseClient, row: VocabMasteryDto) {
        client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).upsert(row)
    }

    suspend fun deleteMastery(client: SupabaseClient, userId: String, wordId: String) {
        client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).delete {
            filter {
                eq("user_id", userId)
                eq("word_id", wordId)
            }
        }
    }

    suspend fun fetchAllVoiceProgress(client: SupabaseClient): List<VoiceExerciseProgressDto> {
        return client.from(SupabaseGameSchema.TABLE_VOICE_EXERCISE_PROGRESS).select {
            order(column = "user_id", order = Order.ASCENDING)
            order(column = "exercise_id", order = Order.ASCENDING)
        }.decodeList<VoiceExerciseProgressDto>()
    }

    suspend fun upsertVoiceProgress(client: SupabaseClient, row: VoiceExerciseProgressDto) {
        client.from(SupabaseGameSchema.TABLE_VOICE_EXERCISE_PROGRESS).upsert(row)
    }

    suspend fun deleteVoiceProgress(client: SupabaseClient, userId: String, exerciseId: String) {
        client.from(SupabaseGameSchema.TABLE_VOICE_EXERCISE_PROGRESS).delete {
            filter {
                eq("user_id", userId)
                eq("exercise_id", exerciseId)
            }
        }
    }

    suspend fun fetchAllProfiles(client: SupabaseClient): List<ProfileDto> {
        return try {
            client.from("profiles").select {
                order(column = "display_name", order = Order.ASCENDING)
            }.decodeList<ProfileDto>()
        } catch (e: Exception) {
            Log.w(TAG, "profiles table not available", e)
            emptyList()
        }
    }

    suspend fun upsertProfile(client: SupabaseClient, profile: ProfileDto) {
        client.from("profiles").upsert(profile)
    }

    suspend fun deleteProfile(client: SupabaseClient, userId: String) {
        try {
            client.from("profiles").delete {
                filter { eq("id", userId) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "profiles delete skipped", e)
        }
    }

    suspend fun unlockAllWordsForUser(client: SupabaseClient, userId: String) {
        val words = fetchAllWords(client)
        val rows = words.map { word ->
            VocabMasteryDto(
                userId = userId,
                wordId = word.id,
                unlocked = true,
                correctCount = 0,
            )
        }
        if (rows.isNotEmpty()) {
            client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).upsert(rows)
        }
    }

    suspend fun resetPlayerProgress(client: SupabaseClient, userId: String) {
        upsertPlayerProgress(
            client,
            PlayerProgressDto(
                userId = userId,
                totalXp = 0,
                pictureRoundIndex = 0,
                dayStreak = 0,
                lastActiveDate = null,
            ),
        )
        client.from(SupabaseGameSchema.TABLE_VOICE_EXERCISE_PROGRESS).delete {
            filter { eq("user_id", userId) }
        }
    }
}
