package com.example.voiceenglish.supabase

import android.util.Log
import com.example.voiceenglish.data.CustomVocabStore
import com.example.voiceenglish.data.VocabMastery
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.data.VocabularyDeck
import com.example.voiceenglish.data.isUserVocabWordId
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "VocabularyRemoteRepository"

class VocabularyRemoteRepository(
    private val userIdStore: ProgressUserIdStore,
    private val customVocabStore: CustomVocabStore,
) {

    private val _words = MutableStateFlow<List<VocabWord>>(emptyList())
    private val _mastery = MutableStateFlow<List<VocabMastery>>(emptyList())

    val words: StateFlow<List<VocabWord>> = _words.asStateFlow()
    val mastery: StateFlow<List<VocabMastery>> = _mastery.asStateFlow()

    private var activeProgressKey: String? = null
    private var hiddenWordIds: Set<String> = emptySet()

    suspend fun resetForUser(progressKey: String, client: SupabaseClient?) {
        activeProgressKey = progressKey
        hiddenWordIds = customVocabStore.loadHiddenIds(progressKey)
        val custom = customVocabStore.load(progressKey)
        if (client == null || progressKey.startsWith("local_")) {
            applyBuiltInDeck(custom)
            return
        }
        try {
            refreshFromRemote(client, progressKey, custom)
        } catch (e: Exception) {
            Log.e(TAG, "Vocabulary refresh failed; using built-in deck + saved custom words", e)
            applyBuiltInDeck(custom)
        }
    }

    suspend fun addUserWord(word: VocabWord, client: SupabaseClient?) {
        val progressKey = requireProgressKey()
        require(word.id.isUserVocabWordId()) { "Invalid user word id" }
        customVocabStore.add(progressKey, word)
        applyWordList(mergeWords(_words.value, listOf(word)), _mastery.value, hiddenWordIds)
        if (client == null || progressKey.startsWith("local_")) return
        try {
            client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).insert(word.toDto())
            client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).insert(
                VocabMasteryDto(
                    userId = progressKey,
                    wordId = word.id,
                    unlocked = true,
                    correctCount = 0,
                ),
            )
        } catch (e: Exception) {
            Log.e(TAG, "Remote save for custom word failed; kept on device", e)
        }
    }

    suspend fun deleteWord(wordId: String, client: SupabaseClient?) {
        val progressKey = requireProgressKey()
        if (wordId.isUserVocabWordId()) {
            customVocabStore.remove(progressKey, wordId)
        } else {
            customVocabStore.hideWord(progressKey, wordId)
            hiddenWordIds = hiddenWordIds + wordId
        }
        val remainingWords = _words.value.filter { it.id != wordId }
        val remainingMastery = _mastery.value.filter { it.wordId != wordId }
        applyWordList(remainingWords, remainingMastery, hiddenWordIds)
        if (client == null || progressKey.startsWith("local_")) return
        try {
            val remoteUserId = userIdStore.resolveUserId(client)
            deleteMasteryRow(client, remoteUserId, wordId)
            if (wordId.isUserVocabWordId()) {
                client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).delete {
                    filter { eq("id", wordId) }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Remote delete for word failed", e)
        }
    }

    private suspend fun deleteMasteryRow(client: SupabaseClient, userId: String, wordId: String) {
        client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).delete {
            filter {
                eq("user_id", userId)
                eq("word_id", wordId)
            }
        }
    }

    private suspend fun refreshFromRemote(
        client: SupabaseClient,
        progressKey: String,
        custom: List<VocabWord>,
    ) {
        val userId = userIdStore.resolveUserId(client)
        ensureVocabSeedIfEmpty(client)
        val wordsRemote = client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).select {
            order(column = "difficulty", order = Order.ASCENDING)
            order(column = "english", order = Order.ASCENDING)
        }.decodeList<VocabWordDto>().map { it.toDomain() }
        val merged = mergeWords(wordsRemote, custom).filter { it.id !in hiddenWordIds }
        ensureMasteryRows(client, userId, merged)
        val masteryRemote = client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).select {
            filter { eq("user_id", userId) }
        }.decodeList<VocabMasteryDto>().map { it.toDomain() }
        applyWordList(merged, masteryRemote, hiddenWordIds)
    }

    private fun applyBuiltInDeck(custom: List<VocabWord>) {
        val builtIn = VocabularyDeck.cards.map { it.toVocabWord() }
        applyWordList(mergeWords(builtIn, custom), emptyList(), hiddenWordIds)
    }

    private fun applyWordList(
        words: List<VocabWord>,
        masteryFromRemote: List<VocabMastery>,
        hiddenIds: Set<String>,
    ) {
        val visibleWords = words.filter { it.id !in hiddenIds }
        val visibleMastery = masteryFromRemote.filter { it.wordId !in hiddenIds }
        val nextMastery = buildMastery(visibleWords, visibleMastery)
        if (visibleWords == _words.value && nextMastery == _mastery.value) return
        _words.value = visibleWords
        _mastery.value = nextMastery
    }

    /** Updates in-memory unlock state after XP gain without a full remote vocabulary reload. */
    fun syncUnlocksForTotalXp(totalXp: Int) {
        val words = _words.value
        if (words.isEmpty()) return
        val unlockCount = (6 + totalXp / 45).coerceIn(1, words.size)
        val byId = _mastery.value.associateBy { it.wordId }.toMutableMap()
        var changed = false
        for (i in 0 until unlockCount) {
            val word = words[i]
            val prev = byId[word.id]
            if (prev?.unlocked != true) {
                byId[word.id] = VocabMastery(
                    wordId = word.id,
                    unlocked = true,
                    correctCount = prev?.correctCount ?: 0,
                )
                changed = true
            }
        }
        if (!changed) return
        val next = words.map { word ->
            byId[word.id] ?: VocabMastery(wordId = word.id, unlocked = false, correctCount = 0)
        }
        if (next != _mastery.value) {
            _mastery.value = next
        }
    }

    private fun buildMastery(words: List<VocabWord>, masteryFromRemote: List<VocabMastery>): List<VocabMastery> {
        val remoteById = masteryFromRemote.associateBy { it.wordId }
        return words.mapIndexed { index, word ->
            when {
                word.id.isUserVocabWordId() -> VocabMastery(
                    wordId = word.id,
                    unlocked = true,
                    correctCount = remoteById[word.id]?.correctCount ?: 0,
                )
                remoteById[word.id] != null -> remoteById.getValue(word.id)
                else -> VocabMastery(
                    wordId = word.id,
                    unlocked = index < 6,
                    correctCount = 0,
                )
            }
        }
    }

    private fun mergeWords(base: List<VocabWord>, custom: List<VocabWord>): List<VocabWord> {
        val byId = base.associateBy { it.id }.toMutableMap()
        custom.forEach { byId[it.id] = it }
        return byId.values.sortedWith(
            compareBy<VocabWord>({ it.difficulty })
                .thenBy { it.english.lowercase() }
                .thenBy { it.id },
        )
    }

    private fun requireProgressKey(): String {
        return activeProgressKey
            ?: error("Vocabulary not loaded; call resetForUser first")
    }

    private suspend fun ensureVocabSeedIfEmpty(client: SupabaseClient) {
        val existing = client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).select {
            limit(1)
        }.decodeList<VocabWordDto>()
        if (existing.isNotEmpty()) return
        val seed = VocabularyDeck.cards.map { it.toVocabWord().toDto() }
        client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).insert(seed)
    }

    private suspend fun ensureMasteryRows(
        client: SupabaseClient,
        userId: String,
        words: List<VocabWord>,
    ) {
        if (words.isEmpty()) return
        val ordered = words.sortedWith(
            compareBy<VocabWord>({ it.difficulty })
                .thenBy { it.english.lowercase() }
                .thenBy { it.id },
        )
        val remote = client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).select {
            filter { eq("user_id", userId) }
        }.decodeList<VocabMasteryDto>().associateBy { it.wordId }
        val toInsert = mutableListOf<VocabMasteryDto>()
        ordered.forEachIndexed { index, w ->
            if (remote[w.id] == null) {
                toInsert.add(
                    VocabMasteryDto(
                        userId = userId,
                        wordId = w.id,
                        unlocked = w.id.isUserVocabWordId() || index < 6,
                        correctCount = 0,
                    ),
                )
            }
        }
        if (toInsert.isNotEmpty()) {
            client.from(SupabaseGameSchema.TABLE_VOCAB_MASTERY).insert(toInsert)
        }
    }
}
