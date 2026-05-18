package com.example.voiceenglish

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voiceenglish.data.CustomVocabStore
import com.example.voiceenglish.data.VocabCard
import com.example.voiceenglish.data.VocabCardUi
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.supabase.SupabaseProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class VocabularyViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.requireVoiceEnglishApp()
    private val vocabRepo = app.vocabularyRemoteRepository
    private val coordinator = app.userProgressCoordinator

    val cardsUi: StateFlow<List<VocabCardUi>> = combine(
        vocabRepo.words,
        vocabRepo.mastery,
    ) { words, masteryRows ->
        val unlock = masteryRows.associate { it.wordId to it.unlocked }
        words.map { w ->
            VocabCardUi(
                card = w.toCard(),
                unlocked = unlock[w.id] == true,
                isUserCreated = w.id.startsWith(CustomVocabStore.USER_WORD_ID_PREFIX),
            )
        }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private fun VocabWord.toCard() = VocabCard(
        id = id,
        english = english,
        kazakh = kazakh,
        exampleEn = exampleEn,
        difficulty = difficulty,
    )

    fun addCustomWord(
        english: String,
        kazakh: String,
        exampleEn: String,
        difficulty: Int,
        onResult: (String?) -> Unit,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val en = english.trim()
            val kk = kazakh.trim()
            val ex = exampleEn.trim()
            if (en.isEmpty() || kk.isEmpty() || ex.isEmpty()) {
                withContext(Dispatchers.Main) {
                    onResult("Ағылшын, қазақша және мысалды толтырыңыз.")
                }
                return@launch
            }
            if (en.length > 80 || kk.length > 120 || ex.length > 220) {
                withContext(Dispatchers.Main) {
                    onResult("Мәтін тым ұзын. Қысқартыңыз.")
                }
                return@launch
            }
            try {
                ensureVocabularyLoaded()
                val word = VocabWord(
                    id = "${CustomVocabStore.USER_WORD_ID_PREFIX}${UUID.randomUUID()}",
                    english = en,
                    kazakh = kk,
                    exampleEn = ex,
                    difficulty = difficulty.coerceIn(1, 3),
                )
                vocabRepo.addUserWord(word, SupabaseProvider.clientOrNull())
                withContext(Dispatchers.Main) { onResult(null) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult("Сөзді сақтау сәтсіз аяқталды. Қайта көріңіз.")
                }
            }
        }
    }

    fun deleteWord(wordId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                ensureVocabularyLoaded()
                vocabRepo.deleteWord(wordId, SupabaseProvider.clientOrNull())
                withContext(Dispatchers.Main) { onResult(null) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult("Сөзді жою сәтсіз аяқталды. Қайта көріңіз.")
                }
            }
        }
    }

    private suspend fun ensureVocabularyLoaded() {
        if (coordinator.activeProgressKey.value.isNullOrBlank()) {
            coordinator.reloadAllProgress()
        }
    }
}
