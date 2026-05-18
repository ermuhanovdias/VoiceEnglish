package com.example.voiceenglish.picturegame

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voiceenglish.data.picturegame.PictureItem
import com.example.voiceenglish.data.picturegame.PictureNamingCatalog
import com.example.voiceenglish.data.picturegame.PictureRound
import com.example.voiceenglish.pronunciation.PronunciationCoach
import com.example.voiceenglish.progress.ProgressSummary
import com.example.voiceenglish.requireVoiceEnglishApp
import com.example.voiceenglish.util.SpeechUiThrottle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "PictureNamingViewModel"
private const val MATCH_THRESHOLD = 0.68f

data class PictureListeningUiState(
    val transcript: String = "",
    val isListening: Boolean = false,
)

data class PictureNamingUiState(
    val roundIndex: Int = 0,
    val feedbackKk: String? = null,
    val lastXpGain: Int? = null,
    val progress: ProgressSummary = ProgressSummary(),
    val errorMessage: String? = null,
) {
    val currentRound: PictureRound
        get() {
            val list = PictureNamingCatalog.rounds
            if (list.isEmpty()) {
                return PictureRound(
                    PictureItem.Home,
                    listOf("home"),
                    "",
                )
            }
            return list[roundIndex % list.size]
        }
}

class PictureNamingViewModel(application: Application) : AndroidViewModel(application) {

    private var speechRecognizer: SpeechRecognizer? = null

    private val app = application.requireVoiceEnglishApp()
    private val progressRepo = app.gameProgressRepository

    private val _uiState = MutableStateFlow(PictureNamingUiState())
    val uiState: StateFlow<PictureNamingUiState> = _uiState.asStateFlow()

    private val _listeningUi = MutableStateFlow(PictureListeningUiState())
    val listeningUi: StateFlow<PictureListeningUiState> = _listeningUi.asStateFlow()

    private val partialThrottle = SpeechUiThrottle(minIntervalMs = 100L)

    init {
        viewModelScope.launch {
            progressRepo.progressSummary.collect { summary ->
                _uiState.update { it.copy(progress = summary) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val savedRound = progressRepo.getPictureNamingRoundIndex()
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(roundIndex = savedRound) }
            }
        }
    }

    fun consumeXpGain() {
        _uiState.update { it.copy(lastXpGain = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackKk = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun reportMicPermissionDenied() {
        _uiState.update {
            it.copy(errorMessage = "Дыбыстық жаттығу үшін микрофон рұқсаты қажет.")
        }
    }

    fun attachSpeechRecognizer() {
        if (speechRecognizer != null) return
        val context = getApplication<Application>()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _uiState.update { it.copy(errorMessage = "Бұл құрылғыда дауыс тану қолжетімді емес.") }
            return
        }
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(recognitionListener)
        }
    }

    fun detachSpeechRecognizer() {
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun startListening() {
        if (!hasMicPermission()) {
            _uiState.update {
                it.copy(errorMessage = "Дыбыстық жаттығу үшін микрофон рұқсаты қажет.")
            }
            return
        }
        if (speechRecognizer == null) attachSpeechRecognizer()
        val active = speechRecognizer ?: return
        partialThrottle.reset()
        _listeningUi.update {
            it.copy(isListening = true, transcript = "")
        }
        _uiState.update {
            it.copy(feedbackKk = null, errorMessage = null)
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        try {
            active.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start listening", e)
            _listeningUi.update { it.copy(isListening = false) }
            _uiState.update {
                it.copy(errorMessage = "Микрофонды іске қосу мүмкін болмады. Қайталаңыз.")
            }
        }
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
        _listeningUi.update { it.copy(isListening = false) }
    }

    override fun onCleared() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        super.onCleared()
    }

    private val recognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) = Unit
        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _listeningUi.update { it.copy(isListening = false) }
        }

        override fun onError(error: Int) {
            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "Сөзді түсінбедік. Қайталаңыз."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Дауыс анықталмады. Сәл ұзақрақ сөйлеп көріңіз."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Микрофон рұқсаты қажет."
                else -> "Дауыс тану қатесі."
            }
            Log.w(TAG, "Recognition error code=$error")
            _listeningUi.update { it.copy(isListening = false) }
            _uiState.update { it.copy(errorMessage = message) }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val spoken = matches.firstOrNull().orEmpty()
            handleSpoken(spoken)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (partial.isNotBlank() && partialThrottle.shouldEmit()) {
                _listeningUi.update { it.copy(transcript = partial) }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun handleSpoken(spoken: String) {
        val round = _uiState.value.currentRound
        val best = round.acceptedEnglish.maxOfOrNull { ans ->
            PronunciationCoach.evaluate(ans, spoken).score
        } ?: 0f
        val ok = best >= MATCH_THRESHOLD
        viewModelScope.launch {
            if (ok) {
                val newRoundIndex = _uiState.value.roundIndex + 1
                val recorded = withContext(Dispatchers.IO) {
                    progressRepo.recordPictureQuizSuccessAndAdvanceRound(newRoundIndex)
                }
                _listeningUi.update { it.copy(transcript = spoken, isListening = false) }
                _uiState.update {
                    it.copy(
                        roundIndex = newRoundIndex,
                        feedbackKk = "Дұрыс! +${recorded.gain} XP",
                        lastXpGain = recorded.gain,
                        progress = recorded.summary,
                        errorMessage = null,
                    )
                }
                withContext(Dispatchers.IO) {
                    app.userProgressCoordinator.checkAchievements()
                }
            } else {
                _listeningUi.update { it.copy(transcript = spoken, isListening = false) }
                _uiState.update {
                    it.copy(
                        feedbackKk = "Дұрыс емес. Қайталаңыз немесе басқа сөзбен айтыңыз.",
                        errorMessage = null,
                    )
                }
            }
        }
    }
}
