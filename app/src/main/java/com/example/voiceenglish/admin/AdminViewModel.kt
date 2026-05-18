package com.example.voiceenglish.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.data.adminSessionDataStore
import com.example.voiceenglish.requireVoiceEnglishApp
import com.example.voiceenglish.supabase.PlayerProgressDto
import com.example.voiceenglish.supabase.ProfileDto
import com.example.voiceenglish.supabase.SupabaseProvider
import com.example.voiceenglish.supabase.VocabMasteryDto
import com.example.voiceenglish.supabase.VoiceExerciseProgressDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AdminUiState(
    val credentialsConfigured: Boolean = AdminCredentialVerifier.isConfigured(),
    val supabaseConfigured: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val selectedTab: AdminTab = AdminTab.Overview,
    val dashboard: AdminDashboard = AdminDashboard(),
    val words: List<VocabWord> = emptyList(),
    val players: List<PlayerProgressDto> = emptyList(),
    val mastery: List<VocabMasteryDto> = emptyList(),
    val voiceProgress: List<VoiceExerciseProgressDto> = emptyList(),
    val profiles: List<ProfileDto> = emptyList(),
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.requireVoiceEnglishApp()
    private val repository = app.adminRepository
    private val sessionStore = AdminSessionStore(application.adminSessionDataStore)

    private val _uiState = MutableStateFlow(
        AdminUiState(supabaseConfigured = repository.supabaseAvailable()),
    )
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    val isAdminLoggedIn = sessionStore.isLoggedIn.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    init {
        viewModelScope.launch {
            sessionStore.isLoggedIn.collect { loggedIn ->
                if (loggedIn) refreshAll()
            }
        }
    }

    fun login(email: String, password: String, onResult: (String?) -> Unit) {
        if (!AdminCredentialVerifier.isConfigured()) {
            onResult("admin.email және admin.password local.properties ішінде орнатыңыз.")
            return
        }
        if (!AdminCredentialVerifier.verify(email, password)) {
            onResult("Қате email немесе құпия сөз.")
            return
        }
        viewModelScope.launch {
            sessionStore.setLoggedIn(true)
            onResult(null)
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionStore.setLoggedIn(false)
            _uiState.value = AdminUiState(
                credentialsConfigured = AdminCredentialVerifier.isConfigured(),
                supabaseConfigured = repository.supabaseAvailable(),
            )
        }
    }

    fun selectTab(tab: AdminTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(message = null, error = null) }
    }

    private fun clientOrError(onResult: ((String?) -> Unit)? = null): io.github.jan.supabase.SupabaseClient? {
        val client = SupabaseProvider.clientOrNull()
        if (client == null) {
            val msg = "Supabase қосылмаған. local.properties тексеріңіз."
            _uiState.update { it.copy(error = msg) }
            onResult?.invoke(msg)
        }
        return client
    }

    private fun afterMutation(successMessage: String) {
        viewModelScope.launch {
            app.userProgressCoordinator.reloadAllProgress()
            refreshAll()
            _uiState.update { it.copy(message = successMessage) }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            val client = clientOrError() ?: return@launch
            _uiState.update { it.copy(busy = true, error = null) }
            try {
                _uiState.update {
                    it.copy(
                        busy = false,
                        dashboard = repository.fetchDashboard(client),
                        words = repository.fetchAllWords(client),
                        players = repository.fetchAllPlayerProgress(client),
                        mastery = repository.fetchAllMastery(client),
                        voiceProgress = repository.fetchAllVoiceProgress(client),
                        profiles = repository.fetchAllProfiles(client),
                        message = "Деректер жаңартылды",
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(busy = false, error = "Жүктеу сәтсіз: ${e.message ?: "unknown"}")
                }
            }
        }
    }

    fun seedVocabulary(onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            try {
                val count = repository.seedVocabularyDeck(client)
                afterMutation("Сөздік жүктелді: $count сөз")
                onResult(null)
            } catch (e: Exception) {
                onResult("Сәтсіз: ${e.message}")
            }
        }
    }

    fun saveWord(
        id: String?,
        english: String,
        kazakh: String,
        exampleEn: String,
        difficulty: Int,
        onResult: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            val en = english.trim()
            val kk = kazakh.trim()
            val ex = exampleEn.trim()
            if (en.isEmpty() || kk.isEmpty() || ex.isEmpty()) {
                onResult("Барлық өрістерді толтырыңыз.")
                return@launch
            }
            try {
                repository.upsertWord(
                    client,
                    VocabWord(
                        id = id?.trim()?.takeIf { it.isNotEmpty() } ?: "user_${UUID.randomUUID()}",
                        english = en,
                        kazakh = kk,
                        exampleEn = ex,
                        difficulty = difficulty.coerceIn(1, 3),
                    ),
                )
                afterMutation("Сөз сақталды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Сақтау сәтсіз: ${e.message}")
            }
        }
    }

    fun deleteWord(wordId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            try {
                repository.deleteWord(client, wordId)
                afterMutation("Сөз жойылды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Жою сәтсіз: ${e.message}")
            }
        }
    }

    fun savePlayer(row: PlayerProgressDto, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            if (row.userId.isBlank()) {
                onResult("user_id міндетті")
                return@launch
            }
            try {
                repository.upsertPlayerProgress(client, row)
                afterMutation("Ойыншы сақталды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Сақтау сәтсіз: ${e.message}")
            }
        }
    }

    fun deletePlayer(userId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            try {
                repository.deletePlayerProgress(client, userId)
                afterMutation("Ойыншы жойылды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Жою сәтсіз: ${e.message}")
            }
        }
    }

    fun resetPlayer(userId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            try {
                repository.resetPlayerProgress(client, userId)
                afterMutation("Прогресс нөлденді")
                onResult(null)
            } catch (e: Exception) {
                onResult("Сәтсіз: ${e.message}")
            }
        }
    }

    fun unlockAllWordsForUser(userId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            if (userId.isBlank()) {
                onResult("user_id енгізіңіз")
                return@launch
            }
            try {
                repository.unlockAllWordsForUser(client, userId)
                afterMutation("Барлық сөздер ашылды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Сәтсіз: ${e.message}")
            }
        }
    }

    fun saveMastery(row: VocabMasteryDto, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            if (row.userId.isBlank() || row.wordId.isBlank()) {
                onResult("user_id және word_id міндетті")
                return@launch
            }
            try {
                repository.upsertMastery(client, row)
                afterMutation("Мастерство сақталды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Сақтау сәтсіз: ${e.message}")
            }
        }
    }

    fun deleteMastery(userId: String, wordId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            try {
                repository.deleteMastery(client, userId, wordId)
                afterMutation("Жазба жойылды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Жою сәтсіз: ${e.message}")
            }
        }
    }

    fun saveVoiceProgress(row: VoiceExerciseProgressDto, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            if (row.userId.isBlank() || row.exerciseId.isBlank()) {
                onResult("user_id және exercise_id міндетті")
                return@launch
            }
            try {
                repository.upsertVoiceProgress(client, row)
                afterMutation("Дыбыс прогрессі сақталды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Сақтау сәтсіз: ${e.message}")
            }
        }
    }

    fun deleteVoiceProgress(userId: String, exerciseId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            try {
                repository.deleteVoiceProgress(client, userId, exerciseId)
                afterMutation("Жазба жойылды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Жою сәтсіз: ${e.message}")
            }
        }
    }

    fun saveProfile(profile: ProfileDto, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            if (profile.id.isBlank() || profile.displayName.isBlank()) {
                onResult("id және display_name міндетті")
                return@launch
            }
            try {
                repository.upsertProfile(client, profile)
                afterMutation("Профиль сақталды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Сақтау сәтсіз: ${e.message}")
            }
        }
    }

    fun deleteProfile(userId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val client = clientOrError(onResult) ?: return@launch
            try {
                repository.deleteProfile(client, userId)
                afterMutation("Профиль жойылды")
                onResult(null)
            } catch (e: Exception) {
                onResult("Жою сәтсіз: ${e.message}")
            }
        }
    }
}
