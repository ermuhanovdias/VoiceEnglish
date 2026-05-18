package com.example.voiceenglish

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voiceenglish.data.PhraseLine
import com.example.voiceenglish.data.VoiceExerciseCatalog
import com.example.voiceenglish.pronunciation.PronunciationCoach
import com.example.voiceenglish.pronunciation.PronunciationResult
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
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceLessonViewModel"

/** Live mic / TTS fields — updated often; kept separate from lesson content state. */
data class VoiceListeningUiState(
    val transcript: String = "",
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
)

data class VoiceLessonUiState(
    val currentExerciseId: String? = null,
    val exerciseTitle: String? = null,
    val phraseLines: List<PhraseLine> = emptyList(),
    val phraseIndex: Int = 0,
    val isTtsReady: Boolean = false,
    val lastResult: PronunciationResult? = null,
    val errorMessage: String? = null,
    val progress: ProgressSummary = ProgressSummary(),
    val lastXpGain: Int? = null,
    val passedPhraseMask: Int = 0,
    val passedPhraseCount: Int = 0,
    val exerciseJustCompleted: Boolean = false,
) {
    val expectedPhrase: String
        get() = phraseLines.getOrElse(phraseIndex) { PhraseLine("", 1) }.text

    val expectedPhraseKk: String
        get() = phraseLines.getOrElse(phraseIndex) { PhraseLine("", 1) }.kazakhTranslation

    val phraseDifficulty: Int
        get() = phraseLines.getOrElse(phraseIndex) { PhraseLine("", 1) }.difficulty.coerceIn(1, 3)
}

class VoiceLessonViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application.requireVoiceEnglishApp()
    private val progressRepo = app.gameProgressRepository
    private val voiceExerciseRepo = app.voiceExerciseProgressRepository

    private val _uiState = MutableStateFlow(VoiceLessonUiState())
    val uiState: StateFlow<VoiceLessonUiState> = _uiState.asStateFlow()

    private val _listeningUi = MutableStateFlow(VoiceListeningUiState())
    val listeningUi: StateFlow<VoiceListeningUiState> = _listeningUi.asStateFlow()

    val exerciseProgressById = voiceExerciseRepo.progressByExercise

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private val ttsUtteranceId = UUID.randomUUID().toString()
    private val partialThrottle = SpeechUiThrottle(minIntervalMs = 100L)

    init {
        initTts()
        viewModelScope.launch {
            progressRepo.progressSummary.collect { summary ->
                _uiState.update { it.copy(progress = summary) }
            }
        }
    }

    fun loadExercise(exerciseId: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val def = VoiceExerciseCatalog.find(exerciseId)
            if (def == null) {
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            errorMessage = "Бұл жаттығу қолжетімді емес.",
                            currentExerciseId = null,
                            exerciseTitle = null,
                            phraseLines = emptyList(),
                            phraseIndex = 0,
                            passedPhraseMask = 0,
                            passedPhraseCount = 0,
                            exerciseJustCompleted = false,
                        )
                    }
                }
                return@launch
            }
            val row = voiceExerciseRepo.peekProgress(exerciseId)
            val mask = row?.passedPhraseMask ?: 0
            val phraseCount = def.lines.size
            withContext(Dispatchers.Main) {
                partialThrottle.reset()
                _listeningUi.value = VoiceListeningUiState()
                _uiState.update {
                    it.copy(
                        currentExerciseId = exerciseId,
                        exerciseTitle = def.title,
                        phraseLines = def.lines,
                        phraseIndex = 0,
                        lastResult = null,
                        errorMessage = null,
                        lastXpGain = null,
                        passedPhraseMask = mask,
                        passedPhraseCount = countPassedPhrases(mask, phraseCount),
                        exerciseJustCompleted = false,
                    )
                }
            }
        }
    }

    private fun countPassedPhrases(mask: Int, phraseCount: Int): Int {
        if (phraseCount <= 0) return 0
        return (0 until phraseCount).count { idx -> (mask shr idx) and 1 == 1 }
    }

    fun consumeXpGain() {
        _uiState.update { it.copy(lastXpGain = null) }
    }

    fun consumeExerciseJustCompleted() {
        _uiState.update { it.copy(exerciseJustCompleted = false) }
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

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun reportMicPermissionDenied() {
        _uiState.update {
            it.copy(errorMessage = "Дыбыстық жаттығу үшін микрофон рұқсаты қажет.")
        }
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            getApplication(),
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun speakCurrentPhrase() {
        val phrase = _uiState.value.expectedPhrase
        if (phrase.isBlank()) return
        val tts = textToSpeech
        if (tts == null || !_uiState.value.isTtsReady) {
            _uiState.update { it.copy(errorMessage = "Мәтінді дауыска айналдыру жүктелуде. Біраздан кейін қайталаңыз.") }
            return
        }
        _listeningUi.update { it.copy(isSpeaking = true) }
        _uiState.update { it.copy(errorMessage = null) }
        tts.language = Locale.US
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, ttsUtteranceId)
        }
        tts.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, ttsUtteranceId)
    }

    fun startListening() {
        if (!hasMicPermission()) {
            _uiState.update {
                it.copy(errorMessage = "Дыбыстық жаттығу үшін микрофон рұқсаты қажет.")
            }
            return
        }
        if (speechRecognizer == null) {
            attachSpeechRecognizer()
        }
        val active = speechRecognizer ?: return

        partialThrottle.reset()
        _listeningUi.update {
            it.copy(isListening = true, transcript = "")
        }
        _uiState.update {
            it.copy(lastResult = null, errorMessage = null)
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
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

    fun nextPhrase() {
        _uiState.update { state ->
            val next = (state.phraseIndex + 1) % state.phraseLines.size.coerceAtLeast(1)
            state.copy(
                phraseIndex = next,
                lastResult = null,
                errorMessage = null,
                lastXpGain = null,
            )
        }
        _listeningUi.update { it.copy(transcript = "") }
    }

    fun previousPhrase() {
        _uiState.update { state ->
            val prev = if (state.phraseIndex == 0) {
                state.phraseLines.lastIndex.coerceAtLeast(0)
            } else {
                state.phraseIndex - 1
            }
            state.copy(
                phraseIndex = prev,
                lastResult = null,
                errorMessage = null,
                lastXpGain = null,
            )
        }
        _listeningUi.update { it.copy(transcript = "") }
    }

    override fun onCleared() {
        speechRecognizer?.destroy()
        speechRecognizer = null
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onCleared()
    }

    private fun initTts() {
        val context = getApplication<Application>()
        textToSpeech = TextToSpeech(context) { status ->
            val ready = status == TextToSpeech.SUCCESS
            _uiState.update { it.copy(isTtsReady = ready) }
            if (!ready) {
                Log.e(TAG, "Text-to-Speech init failed with status=$status")
                _uiState.update { it.copy(errorMessage = "Мәтінді дауыска айналдыру іске қосылмады.") }
            } else {
                textToSpeech?.language = Locale.US
                textToSpeech?.setOnUtteranceProgressListener(
                    object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit

                        override fun onDone(utteranceId: String?) {
                            _listeningUi.update { it.copy(isSpeaking = false) }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _listeningUi.update { it.copy(isSpeaking = false) }
                        }
                    },
                )
            }
        }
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
                SpeechRecognizer.ERROR_AUDIO -> "Дыбыс жазу қатесі."
                SpeechRecognizer.ERROR_CLIENT -> "Қолданба жағының қатесі."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Микрофон рұқсаты қажет."
                SpeechRecognizer.ERROR_NETWORK -> "Дауыс қызметіне желі қатесі."
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Дауыс қызметіне желі күту уақыты асып кетті."
                SpeechRecognizer.ERROR_NO_MATCH -> "Сөзді түсінбедік. Қайталаңыз."
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Тану жүйесі бос емес."
                SpeechRecognizer.ERROR_SERVER -> "Дауыс қызметінің сервер қатесі."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Дауыс анықталмады. Сәл ұзақрақ сөйлеп көріңіз."
                else -> "Дауыс тану қатесі."
            }
            Log.w(TAG, "Recognition error code=$error")
            _listeningUi.update { it.copy(isListening = false) }
            _uiState.update { it.copy(errorMessage = message) }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val spoken = matches.firstOrNull().orEmpty()
            handleFinalTranscript(spoken)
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

    private fun handleFinalTranscript(spoken: String) {
        val state = _uiState.value
        val expected = state.expectedPhrase
        val evaluation = PronunciationCoach.evaluate(expected, spoken)
        val phraseDifficulty = state.phraseDifficulty
        val exId = state.currentExerciseId
        val phraseIdx = state.phraseIndex
        val lines = state.phraseLines
        viewModelScope.launch {
            val recorded = withContext(Dispatchers.IO) {
                progressRepo.recordVoiceAttempt(
                    score = evaluation.score,
                    phraseDifficulty = phraseDifficulty,
                    allWordsWrong = evaluation.allWordsWrong,
                )
            }
            val passOutcome = if (exId != null && lines.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    voiceExerciseRepo.recordPhrasePassed(exId, phraseIdx, lines.size, evaluation.score)
                }
            } else {
                null
            }
            val newMask = passOutcome?.newMask ?: state.passedPhraseMask
            _listeningUi.update { it.copy(transcript = spoken, isListening = false) }
            _uiState.update {
                it.copy(
                    lastResult = evaluation,
                    progress = recorded.summary,
                    lastXpGain = recorded.gain,
                    passedPhraseMask = newMask,
                    passedPhraseCount = countPassedPhrases(newMask, lines.size),
                    exerciseJustCompleted = passOutcome?.becameCompletedThisAttempt == true,
                )
            }
            withContext(Dispatchers.IO) {
                app.userProgressCoordinator.checkAchievements()
            }
        }
    }
}
