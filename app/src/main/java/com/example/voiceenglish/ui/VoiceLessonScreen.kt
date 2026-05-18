package com.example.voiceenglish.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.voiceenglish.VoiceLessonUiState
import com.example.voiceenglish.VoiceLessonViewModel
import com.example.voiceenglish.VoiceListeningUiState
import com.example.voiceenglish.data.VoiceExerciseCatalog
import com.example.voiceenglish.pronunciation.PronunciationResult
import com.example.voiceenglish.pronunciation.WordFeedback
import com.example.voiceenglish.pronunciation.WordMatchStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceLessonScreen(
    viewModel: VoiceLessonViewModel,
    modifier: Modifier = Modifier,
    showTopAppBar: Boolean = false,
    onNavigateToNextExercise: ((nextExerciseId: String) -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listening by viewModel.listeningUi.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage ?: return@LaunchedEffect
        if (state.phraseLines.isNotEmpty()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    LaunchedEffect(state.lastXpGain, state.lastResult?.allWordsWrong) {
        val gain = state.lastXpGain ?: return@LaunchedEffect
        when {
            gain > 0 -> snackbarHostState.showSnackbar("+$gain XP — тамаша дабыстық жұмыс!")
            state.lastResult?.allWordsWrong == true ->
                snackbarHostState.showSnackbar("Барлық сөздер қате — XP берілмеді.")
        }
        viewModel.consumeXpGain()
    }

    LaunchedEffect(state.exerciseJustCompleted) {
        if (!state.exerciseJustCompleted) return@LaunchedEffect
        val id = state.currentExerciseId ?: return@LaunchedEffect
        val nextId = VoiceExerciseCatalog.nextExerciseId(id)
        viewModel.consumeExerciseJustCompleted()
        if (nextId != null && onNavigateToNextExercise != null) {
            onNavigateToNextExercise(nextId)
            return@LaunchedEffect
        }
        val msg = if (nextId == null) {
            "Жаттығу аяқталды — барлық дыбыстық қадамдарды өттіңіз."
        } else {
            "Жаттығу аяқталды — келесі сабақ ашылды."
        }
        snackbarHostState.showSnackbar(msg)
    }

    val loadingExercise = state.phraseLines.isEmpty() && state.errorMessage == null

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            if (showTopAppBar) {
                TopAppBar(
                    title = { Text(text = "Дыбыстық жаттықтыру") },
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        val inner = Modifier
            .padding(padding)
            .padding(horizontal = 20.dp, vertical = 12.dp)
        when {
            loadingExercise -> {
                Box(modifier = inner.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.phraseLines.isEmpty() && state.errorMessage != null -> {
                Box(modifier = inner.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = state.errorMessage ?: "Бұл жаттығуды жүктеу мүмкін болмады.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            else -> {
                VoiceLessonContent(
                    state = state,
                    listening = listening,
                    modifier = inner,
                    onSpeakModel = { viewModel.speakCurrentPhrase() },
                    onStartListen = { viewModel.startListening() },
                    onStopListen = { viewModel.stopListening() },
                    onNext = { viewModel.nextPhrase() },
                    onPrevious = { viewModel.previousPhrase() },
                    onNavigateToNextExercise = onNavigateToNextExercise,
                )
            }
        }
    }
}

@Composable
private fun VoiceProgressSection(state: VoiceLessonUiState) {
    val p = state.progress
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${p.level}-деңгей",
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Барлығы ${p.totalXp} XP",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            val frac = if (p.xpForNextLevel > 0) {
                p.xpIntoLevel.toFloat() / p.xpForNextLevel.toFloat()
            } else {
                0f
            }
            LinearProgressIndicator(
                progress = { frac.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
            )
            Text(
                text = "Келесі деңгейге ${p.xpIntoLevel} / ${p.xpForNextLevel} XP",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Дыбыстық жаттығу — XP жинаудың және жаңа сөздерді ашудың негізгі жолы.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val maxDot = (p.level + 3).coerceAtMost(12)
                (1..maxDot).forEach { step ->
                    val reached = step <= p.level
                    Spacer(
                        modifier = Modifier
                            .size(if (step == p.level) 14.dp else 10.dp)
                            .background(
                                color = if (reached) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PronunciationFeedbackCard(result: PronunciationResult) {
    val cardColor = if (result.allWordsWrong) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(text = "Бағалау", style = MaterialTheme.typography.labelLarge)
            Text(
                text = result.summary,
                style = MaterialTheme.typography.titleMedium,
                color = if (result.allWordsWrong) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
            )
            LinearProgressIndicator(
                progress = { result.score.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = if (result.allWordsWrong) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
            if (result.wordFeedbacks.isNotEmpty()) {
                Text(
                    text = "Сөздер бойынша:",
                    style = MaterialTheme.typography.labelLarge,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    result.wordFeedbacks.forEach { fb ->
                        WordFeedbackChip(feedback = fb)
                    }
                }
            }
            Text(
                text = result.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WordFeedbackChip(feedback: WordFeedback) {
    val scheme = MaterialTheme.colorScheme
    val chipStyle = when (feedback.status) {
        WordMatchStatus.CORRECT -> ChipStyle(
            label = feedback.expected.orEmpty(),
            container = scheme.tertiaryContainer,
            content = scheme.onTertiaryContainer,
            decoration = TextDecoration.None,
        )
        WordMatchStatus.WRONG -> ChipStyle(
            label = "${feedback.expected.orEmpty()} → ${feedback.spoken.orEmpty()}",
            container = scheme.errorContainer,
            content = scheme.onErrorContainer,
            decoration = TextDecoration.None,
        )
        WordMatchStatus.MISSING -> ChipStyle(
            label = feedback.expected.orEmpty(),
            container = scheme.errorContainer.copy(alpha = 0.5f),
            content = scheme.error,
            decoration = TextDecoration.LineThrough,
        )
        WordMatchStatus.EXTRA -> ChipStyle(
            label = "+ ${feedback.spoken.orEmpty()}",
            container = scheme.secondaryContainer,
            content = scheme.onSecondaryContainer,
            decoration = TextDecoration.None,
        )
    }
    AssistChip(
        onClick = {},
        enabled = false,
        label = {
            Text(text = chipStyle.label, textDecoration = chipStyle.decoration)
        },
        colors = AssistChipDefaults.assistChipColors(
            disabledContainerColor = chipStyle.container,
            disabledLabelColor = chipStyle.content,
        ),
    )
}

private data class ChipStyle(
    val label: String,
    val container: Color,
    val content: Color,
    val decoration: TextDecoration,
)

private fun difficultyLabel(d: Int): String = when (d.coerceIn(1, 3)) {
    1 -> "Жеңіл сөз тіркесі"
    2 -> "Орташа сөз тіркесі"
    else -> "Қиын сөз тіркесі"
}

@Composable
private fun ListeningTranscriptSection(listening: VoiceListeningUiState) {
    Text(
        text = "Сіздің жауабыңыз",
        style = MaterialTheme.typography.labelLarge,
    )
    Text(
        text = listening.transcript.ifBlank { "…" },
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun VoiceLessonContent(
    state: VoiceLessonUiState,
    listening: VoiceListeningUiState,
    modifier: Modifier = Modifier,
    onSpeakModel: () -> Unit,
    onStartListen: () -> Unit,
    onStopListen: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onNavigateToNextExercise: ((String) -> Unit)?,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        VoiceProgressSection(state)

        Text(
            text = "72% және одан жоғары бағаланған сөз тіркестері: ${state.passedPhraseCount} / ${state.phraseLines.size}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )

        Text(
            text = "Үлгіні тыңдаңыз, дауыспен әр сөйлемді қайталаңыз. Төменде қазақша аударма көрсетіледі.",
            style = MaterialTheme.typography.bodyLarge,
        )

        AssistChip(
            onClick = {},
            enabled = false,
            label = { Text(difficultyLabel(state.phraseDifficulty)) },
            colors = AssistChipDefaults.assistChipColors(
                disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                disabledLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Мақсат сөйлем (ағылшынша)", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = state.expectedPhrase,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Start,
                )
                if (state.expectedPhraseKk.isNotBlank()) {
                    Text(
                        text = "Қазақша аударма",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = state.expectedPhraseKk,
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Start,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(onClick = onSpeakModel, enabled = !listening.isSpeaking && state.isTtsReady) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Үлгіні тыңдау")
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = "Үлгіні тыңдау")
                    }
                    if (listening.isSpeaking) {
                        LinearProgressIndicator(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledIconButton(onClick = onPrevious) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Алдыңғы сөз тіркесі")
            }
            Text(
                text = "Сөз тіркесі ${state.phraseIndex + 1} / ${state.phraseLines.size}",
                style = MaterialTheme.typography.titleMedium,
            )
            FilledIconButton(onClick = onNext) {
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Келесі сөз тіркесі")
            }
        }

        ListeningTranscriptSection(listening = listening)

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledIconButton(
                onClick = if (listening.isListening) onStopListen else onStartListen,
                enabled = !listening.isSpeaking,
                modifier = Modifier.size(72.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (listening.isListening) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                ),
            ) {
                val icon = if (listening.isListening) Icons.Default.Stop else Icons.Default.Mic
                Icon(imageVector = icon, contentDescription = "Микрофон", modifier = Modifier.size(36.dp))
            }
            Column {
                Text(
                    text = if (listening.isListening) {
                        "Тыңдау… аяқтағанда тоқтату түймесін басыңыз."
                    } else {
                        "Сөйлеу үшін микрофон түймесін басыңыз."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        AnimatedVisibility(
            visible = state.lastResult != null,
            enter = fadeIn(animationSpec = tween(220)),
        ) {
            val result = state.lastResult
            if (result != null) {
                PronunciationFeedbackCard(result = result)
            }
        }

        val nextExerciseId = state.currentExerciseId?.let { VoiceExerciseCatalog.nextExerciseId(it) }
        val exerciseFullyPassed = state.phraseLines.isNotEmpty() &&
            state.passedPhraseMask == ((1 shl state.phraseLines.size) - 1)

        val nextIdForButton = nextExerciseId
        AnimatedVisibility(
            visible = exerciseFullyPassed &&
                nextIdForButton != null &&
                onNavigateToNextExercise != null,
        ) {
            val nid = nextIdForButton!!
            val nextTitle = VoiceExerciseCatalog.find(nid)?.title.orEmpty()
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Келесі қадам",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = nextTitle,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    FilledTonalButton(
                        onClick = { onNavigateToNextExercise!!(nid) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Келесі жаттығуға өту")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
