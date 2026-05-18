package com.example.voiceenglish.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val Context.customVocabDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "voice_english_custom_vocab",
)

@Serializable
private data class CustomVocabPayload(val words: List<VocabWord> = emptyList())

@Serializable
private data class HiddenWordIdsPayload(val ids: Set<String> = emptySet())

/**
 * Persists user-created vocabulary and per-account hidden card ids.
 */
class CustomVocabStore(context: Context) {

    private val dataStore = context.customVocabDataStore
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun loadHiddenIds(progressKey: String): Set<String> {
        val raw = dataStore.data.map { prefs -> prefs[hiddenPrefKey(progressKey)] }.first()
        if (raw.isNullOrBlank()) return emptySet()
        return try {
            json.decodeFromString<HiddenWordIdsPayload>(raw).ids
        } catch (_: Exception) {
            emptySet()
        }
    }

    suspend fun hideWord(progressKey: String, wordId: String) {
        val merged = loadHiddenIds(progressKey) + wordId
        val payload = json.encodeToString(HiddenWordIdsPayload(merged))
        dataStore.edit { prefs -> prefs[hiddenPrefKey(progressKey)] = payload }
    }

    suspend fun load(progressKey: String): List<VocabWord> {
        val raw = dataStore.data.map { prefs -> prefs[prefKey(progressKey)] }.first()
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            json.decodeFromString<CustomVocabPayload>(raw).words.filter { it.id.startsWith(USER_WORD_ID_PREFIX) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun add(progressKey: String, word: VocabWord) {
        require(word.id.startsWith(USER_WORD_ID_PREFIX)) { "Not a user word id: ${word.id}" }
        val merged = load(progressKey).filter { it.id != word.id } + word
        persist(progressKey, merged)
    }

    suspend fun remove(progressKey: String, wordId: String) {
        if (!wordId.startsWith(USER_WORD_ID_PREFIX)) return
        persist(progressKey, load(progressKey).filter { it.id != wordId })
    }

    private suspend fun persist(progressKey: String, words: List<VocabWord>) {
        val payload = json.encodeToString(CustomVocabPayload(words))
        dataStore.edit { prefs -> prefs[prefKey(progressKey)] = payload }
    }

    private fun prefKey(progressKey: String) = stringPreferencesKey("custom_vocab_$progressKey")

    private fun hiddenPrefKey(progressKey: String) = stringPreferencesKey("hidden_vocab_$progressKey")

    companion object {
        const val USER_WORD_ID_PREFIX: String = "user_"
    }
}

fun String.isUserVocabWordId(): Boolean = startsWith(CustomVocabStore.USER_WORD_ID_PREFIX)
