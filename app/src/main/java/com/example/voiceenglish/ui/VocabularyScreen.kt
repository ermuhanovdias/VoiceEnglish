package com.example.voiceenglish.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.voiceenglish.ui.theme.BabbelCardShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.voiceenglish.VocabularyViewModel
import com.example.voiceenglish.data.VocabCardUi
@Composable
fun VocabularyScreen(
    viewModel: VocabularyViewModel,
    modifier: Modifier = Modifier,
) {
    val cardsUi by viewModel.cardsUi.collectAsStateWithLifecycle()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var wordIdPendingDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            com.example.voiceenglish.ui.theme.PlayfulSectionHeader(
                emoji = "📚",
                title = "Сөздік карточкалары",
                subtitle = "Дыбыстық жаттығудан XP жинаңыз — жаңа карточкалар ашылады. Ашылған карточканы EN/ҚЗ басып аударыңыз.",
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
            if (cardsUi.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 88.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(cardsUi, key = { it.card.id }) { item ->
                        VocabFlipCard(
                            item = item,
                            onRequestDelete = { wordIdPendingDelete = item.card.id },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add your word")
        }
    }

    if (showAddDialog) {
        AddCustomWordDialog(
            onDismiss = { showAddDialog = false },
            onSubmit = { en, kk, ex, diff, onResult ->
                viewModel.addCustomWord(en, kk, ex, diff, onResult)
            },
        )
    }

    wordIdPendingDelete?.let { wordId ->
        val label = cardsUi.find { it.card.id == wordId }?.card?.english.orEmpty()
        AlertDialog(
            onDismissRequest = { wordIdPendingDelete = null },
            title = { Text("Сөзді жою") },
            text = {
                Text(
                    text = if (label.isNotBlank()) {
                        "«$label» карточкасын жойғыңыз келе ме?"
                    } else {
                        "Бұл карточканы жойғыңыз келе ме?"
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteWord(wordId) { err ->
                            if (err != null) {
                                deleteError = err
                            } else {
                                wordIdPendingDelete = null
                            }
                        }
                    },
                ) {
                    Text("Жою", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { wordIdPendingDelete = null }) {
                    Text("Болдырмау")
                }
            },
        )
    }

    deleteError?.let { err ->
        AlertDialog(
            onDismissRequest = { deleteError = null },
            title = { Text("Қате") },
            text = { Text(err) },
            confirmButton = {
                TextButton(onClick = { deleteError = null }) {
                    Text("Жарайды")
                }
            },
        )
    }
}

@Composable
private fun AddCustomWordDialog(
    onDismiss: () -> Unit,
    onSubmit: (english: String, kazakh: String, exampleEn: String, difficulty: Int, onResult: (String?) -> Unit) -> Unit,
) {
    var english by rememberSaveable { mutableStateOf("") }
    var kazakh by rememberSaveable { mutableStateOf("") }
    var exampleEn by rememberSaveable { mutableStateOf("") }
    var difficulty by rememberSaveable { mutableIntStateOf(2) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Add your word") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Your card is saved on this device, unlocked immediately, and appears in the list by difficulty.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = english,
                    onValueChange = { english = it; errorText = null },
                    label = { Text("English") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
                OutlinedTextField(
                    value = kazakh,
                    onValueChange = { kazakh = it; errorText = null },
                    label = { Text("Kazakh") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
                OutlinedTextField(
                    value = exampleEn,
                    onValueChange = { exampleEn = it; errorText = null },
                    label = { Text("Example (English)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                )
                Text(
                    text = "Difficulty",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "Easy", 2 to "Med", 3 to "Hard").forEach { (tier, label) ->
                        FilterChip(
                            selected = difficulty == tier,
                            onClick = { difficulty = tier },
                            label = { Text(label) },
                            enabled = !busy,
                        )
                    }
                }
                errorText?.let { err ->
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    errorText = null
                    onSubmit(english, kazakh, exampleEn, difficulty) { err ->
                        busy = false
                        if (err != null) {
                            errorText = err
                        } else {
                            english = ""
                            kazakh = ""
                            exampleEn = ""
                            difficulty = 2
                            onDismiss()
                        }
                    }
                },
            ) {
                Text(if (busy) "Saving…" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun vocabCardWordStyle(charCount: Int): TextStyle {
    val typography = MaterialTheme.typography
    val weight = FontWeight.SemiBold
    return when {
        charCount > 40 -> typography.labelMedium.copy(fontWeight = weight)
        charCount > 24 -> typography.bodySmall.copy(fontWeight = weight)
        charCount > 12 -> typography.bodyMedium.copy(fontWeight = weight)
        else -> typography.titleSmall.copy(fontWeight = weight)
    }
}

@Composable
private fun vocabCardExampleStyle(charCount: Int): TextStyle {
    val typography = MaterialTheme.typography
    return when {
        charCount > 70 -> typography.labelSmall
        else -> typography.bodySmall
    }
}

@Composable
private fun VocabCardBody(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

@Composable
private fun VocabFlipCard(
    item: VocabCardUi,
    onRequestDelete: () -> Unit,
) {
    val card = item.card
    var showBack by rememberSaveable(card.id) { mutableStateOf(false) }
    val difficultyTag = when (card.difficulty) {
        1 -> "🟢 Easy"
        2 -> "🟡 Med"
        else -> "🔴 Hard"
    }
    val cardTint = when {
        !item.unlocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        card.difficulty == 1 -> com.example.voiceenglish.ui.theme.GameMintTint
        card.difficulty == 3 -> com.example.voiceenglish.ui.theme.GamePeachTint
        else -> com.example.voiceenglish.ui.theme.GameLavenderTint.copy(alpha = 0.55f)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.88f),
        shape = BabbelCardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = if (item.unlocked) 3.dp else 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = cardTint),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = difficultyTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.unlocked) {
                        TextButton(
                            onClick = { showBack = !showBack },
                            modifier = Modifier.height(32.dp),
                        ) {
                            Text(
                                text = if (showBack) "EN" else "ҚЗ",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    IconButton(
                        onClick = onRequestDelete,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete word",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (!item.unlocked) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        modifier = Modifier.height(40.dp),
                        tint = MaterialTheme.colorScheme.outline,
                    )
                    Text(
                        text = "Unlock with XP from voice practice",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    VocabCardBody(modifier = Modifier.fillMaxSize()) {
                            if (!showBack) {
                                Text(
                                    text = "🇬🇧 English",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = card.english,
                                    style = vocabCardWordStyle(card.english.length),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Text(
                                    text = "🇰🇿 Қазақша",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = card.kazakh,
                                    style = vocabCardWordStyle(card.kazakh.length),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 5,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (card.exampleEn.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = card.exampleEn,
                                            style = vocabCardExampleStyle(card.exampleEn.length),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                    }
                }
            }
        }
    }
}
