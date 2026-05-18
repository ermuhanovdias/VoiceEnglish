package com.example.voiceenglish.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MicNone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.voiceenglish.VoiceLessonViewModel
import com.example.voiceenglish.data.VoiceExerciseCatalog
import com.example.voiceenglish.data.VoiceExerciseProgress
import com.example.voiceenglish.ui.theme.BabbelCardShape
import com.example.voiceenglish.ui.theme.GameMintTint
import com.example.voiceenglish.ui.theme.GamePeachTint
import com.example.voiceenglish.ui.theme.MiniGameProgressBar
import com.example.voiceenglish.ui.theme.PlayfulListEnter
import com.example.voiceenglish.ui.theme.PlayfulSectionHeader

@Composable
fun PracticeHubScreen(
    viewModel: VoiceLessonViewModel,
    onOpenExercise: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progressById by viewModel.exerciseProgressById.collectAsStateWithLifecycle()
    val exercises = remember { VoiceExerciseCatalog.exercises }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "header") {
            PlayfulSectionHeader(
                emoji = "🎤",
                title = "Дыбыстық жаттығулар",
                subtitle = "Сабақты ашып, үлгіні тыңдап, дауыспен қайталаңыз. 20 қадам — әр қадам алдыңғысынан қиынырақ. " +
                    "Келесін ашу үшін блокты ретімен аяқтаңыз.",
            )
        }
        itemsIndexed(
            items = exercises,
            key = { _, exercise -> exercise.id },
        ) { index, exercise ->
            val row = progressById[exercise.id]
            val unlocked = isExerciseUnlocked(index, progressById)
            val passed = row?.passedPhraseMask?.let { mask ->
                (0 until exercise.lines.size).count { i -> (mask shr i) and 1 == 1 }
            } ?: 0
            val total = exercise.lines.size
            val completed = row?.completed == true
            val tier = VoiceExerciseCatalog.tierForExerciseIndex(index)
            val stepLabel = "Қадам ${index + 1}/20 · Деңгей $tier/3"
            val progressFraction = if (total > 0) passed.toFloat() / total.toFloat() else 0f

            PlayfulListEnter(index = index) {
                ExerciseListCard(
                    stepNumber = index + 1,
                    title = exercise.title,
                    description = exercise.shortDescription,
                    progressLabel = when {
                        completed -> "$stepLabel · ✅ Аяқталды"
                        else -> "$stepLabel · $passed / $total сөз тіркесі"
                    },
                    progressFraction = if (completed) 1f else progressFraction,
                    unlocked = unlocked,
                    completed = completed,
                    onClick = { if (unlocked) onOpenExercise(exercise.id) },
                )
            }
        }
    }
}

private fun isExerciseUnlocked(
    index: Int,
    progressById: Map<String, VoiceExerciseProgress>,
): Boolean {
    if (index == 0) return true
    val prev = VoiceExerciseCatalog.exercises[index - 1]
    return progressById[prev.id]?.completed == true
}

@Composable
private fun ExerciseListCard(
    stepNumber: Int,
    title: String,
    description: String,
    progressLabel: String,
    progressFraction: Float,
    unlocked: Boolean,
    completed: Boolean,
    onClick: () -> Unit,
) {
    val alpha = if (unlocked) 1f else 0.65f
    val cardTint = when {
        completed -> GameMintTint
        unlocked -> GamePeachTint
        else -> MaterialTheme.colorScheme.surface
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alpha)
            .clickable(enabled = unlocked, onClick = onClick),
        shape = BabbelCardShape,
        colors = CardDefaults.cardColors(containerColor = cardTint),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (unlocked) 4.dp else 0.dp,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (unlocked) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(96.dp)
                        .background(
                            if (completed) Color(0xFF43A047) else MaterialTheme.colorScheme.primary,
                        ),
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (completed) {
                                Color(0xFFC8E6C9)
                            } else if (unlocked) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        completed -> Text("⭐", style = MaterialTheme.typography.titleLarge)
                        unlocked -> Text(
                            text = stepNumber.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        else -> Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (unlocked && !completed) {
                        MiniGameProgressBar(progress = progressFraction)
                    }
                    Text(
                        text = if (unlocked) progressLabel else "🔒 Алдыңғы жаттығуды аяқтаңыз",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = when {
                            completed -> Color(0xFF2E7D32)
                            unlocked -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (unlocked && !completed) {
                    Icon(
                        imageVector = Icons.Outlined.MicNone,
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
