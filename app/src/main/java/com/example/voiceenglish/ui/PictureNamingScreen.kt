package com.example.voiceenglish.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.voiceenglish.ui.theme.BabbelCardShape
import com.example.voiceenglish.ui.theme.PlayfulSectionHeader
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.voiceenglish.VoiceLessonViewModel
import com.example.voiceenglish.data.picturegame.PictureItem
import com.example.voiceenglish.picturegame.PictureNamingViewModel

@Composable
fun PictureNamingScreen(
    pictureViewModel: PictureNamingViewModel,
    voiceLessonViewModel: VoiceLessonViewModel,
    modifier: Modifier = Modifier,
) {
    val state by pictureViewModel.uiState.collectAsStateWithLifecycle()
    val listening by pictureViewModel.listeningUi.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    DisposableEffect(Unit) {
        voiceLessonViewModel.detachSpeechRecognizer()
        pictureViewModel.attachSpeechRecognizer()
        onDispose {
            pictureViewModel.detachSpeechRecognizer()
            voiceLessonViewModel.attachSpeechRecognizer()
        }
    }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        pictureViewModel.clearError()
    }

    LaunchedEffect(state.lastXpGain) {
        val gain = state.lastXpGain ?: return@LaunchedEffect
        if (gain > 0) {
            snackbarHostState.showSnackbar("+$gain XP")
        }
        pictureViewModel.consumeXpGain()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PictureMiniGameProgressCard(progress = state.progress)

            PlayfulSectionHeader(
                emoji = "🖼️",
                title = "Суретті атау ойыны",
                subtitle = "Затты ағылшынша атаңыз. Микрофонды басып жауап беріңіз — дұрыс жауапқа XP!",
            )

            val round = state.currentRound
            var hintVisible by remember(state.roundIndex) { mutableStateOf(false) }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = BabbelCardShape,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Не көрініп тұр?",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    val visual = round.item.toIconOrNull()
                    if (visual != null) {
                        Icon(
                            imageVector = visual,
                            contentDescription = null,
                            modifier = Modifier.size(120.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    } else {
                        Text(
                            text = "🍎",
                            fontSize = 108.sp,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    IconButton(
                        onClick = { hintVisible = !hintVisible },
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = "Hint",
                            tint = if (hintVisible) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    if (hintVisible) {
                        Text(
                            text = round.kazakhClue,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            Text(
                text = "Сіздің жауабыңыз (ағылшынша)",
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = listening.transcript.ifBlank { "…" },
                style = MaterialTheme.typography.titleLarge,
            )

            state.feedbackKk?.let { fb ->
                Text(
                    text = fb,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (fb.startsWith("Дұрыс")) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledIconButton(
                    onClick = {
                        if (listening.isListening) pictureViewModel.stopListening()
                        else pictureViewModel.startListening()
                    },
                    enabled = true,
                    modifier = Modifier.size(72.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (listening.isListening) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    ),
                ) {
                    val icon = if (listening.isListening) Icons.Default.Stop else Icons.Default.Mic
                    Icon(imageVector = icon, contentDescription = "Микрофон", modifier = Modifier.size(36.dp))
                }
                Text(
                    text = if (listening.isListening) {
                        "Тыңдау… аяқтағанда тоқтату."
                    } else {
                        "Микрофонды басып, ағылшынша атаңыз."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PictureMiniGameProgressCard(
    progress: com.example.voiceenglish.progress.ProgressSummary,
) {
    val p = progress
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = BabbelCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "${p.level}-деңгей", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${p.totalXp} XP",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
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
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.25f),
            )
        }
    }
}

private fun PictureItem.toIconOrNull(): ImageVector? = when (this) {
    PictureItem.Apple -> null
    PictureItem.Home -> Icons.Outlined.Home
    PictureItem.Phone -> Icons.Outlined.Phone
    PictureItem.Coffee -> Icons.Outlined.LocalCafe
    PictureItem.Car -> Icons.Outlined.DirectionsCar
    PictureItem.Book -> Icons.AutoMirrored.Outlined.MenuBook
    PictureItem.Tree -> Icons.Outlined.Park
    PictureItem.Cat -> Icons.Outlined.Pets
    PictureItem.Sun -> Icons.Outlined.WbSunny
    PictureItem.Music -> Icons.Outlined.MusicNote
    PictureItem.Umbrella -> Icons.Outlined.Umbrella
    PictureItem.Clock -> Icons.Outlined.Schedule
    PictureItem.Bicycle -> Icons.AutoMirrored.Outlined.DirectionsBike
    PictureItem.Camera -> Icons.Outlined.PhotoCamera
}
