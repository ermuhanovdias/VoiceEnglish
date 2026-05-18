package com.example.voiceenglish.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.voiceenglish.admin.AdminDashboard
import com.example.voiceenglish.admin.AdminViewModel
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.data.VoiceExerciseCatalog
import com.example.voiceenglish.data.picturegame.PictureNamingCatalog
import com.example.voiceenglish.supabase.PlayerProgressDto
import com.example.voiceenglish.supabase.ProfileDto
import com.example.voiceenglish.supabase.VocabMasteryDto
import com.example.voiceenglish.supabase.VoiceExerciseProgressDto

@Composable
fun AdminOverviewTab(
    dashboard: AdminDashboard,
    profiles: List<ProfileDto>,
    viewModel: AdminViewModel,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { AdminStatCard("Сөздер", "${dashboard.wordCount}") }
        item { AdminStatCard("Ойыншылар", "${dashboard.playerCount}") }
        item { AdminStatCard("Мастерство", "${dashboard.masteryRowCount}") }
        item { AdminStatCard("Дыбыс прогресс", "${dashboard.voiceProgressRowCount}") }
        item { AdminStatCard("Профильдер", "${dashboard.profileCount}") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.seedVocabulary { } }) {
                    Text("Сөздік seed")
                }
                OutlinedButton(onClick = { viewModel.refreshAll() }) {
                    Text("Жаңарту")
                }
            }
        }
        if (profiles.isNotEmpty()) {
            item { Text("Соңғы профильдер", style = MaterialTheme.typography.titleSmall) }
            items(profiles.take(5), key = { it.id }) { p ->
                Text(
                    "${p.displayName} · ${p.email ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun AdminStatCard(title: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title)
            Text(value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun AdminWordsTab(
    words: List<VocabWord>,
    onEdit: (VocabWord) -> Unit,
    onDelete: (VocabWord) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(words, key = { it.id }) { word ->
            AdminEntityCard(
                title = word.english,
                subtitle = word.kazakh,
                meta = "id: ${word.id} · diff ${word.difficulty}",
                onEdit = { onEdit(word) },
                onDelete = { onDelete(word) },
            )
        }
    }
}

@Composable
fun AdminPlayersTab(
    players: List<PlayerProgressDto>,
    profiles: List<ProfileDto>,
    onEdit: (PlayerProgressDto) -> Unit,
    onDelete: (PlayerProgressDto) -> Unit,
    onReset: (PlayerProgressDto) -> Unit,
    onUnlockAll: (PlayerProgressDto) -> Unit,
) {
    val profileById = profiles.associateBy { it.id }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(players, key = { it.userId }) { player ->
            val name = profileById[player.userId]?.displayName
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(name ?: player.userId.take(16) + "…", fontWeight = FontWeight.SemiBold)
                    Text(
                        "XP ${player.totalXp} · 🔥${player.dayStreak} · 🖼${player.pictureRoundIndex}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(player.userId, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { onUnlockAll(player) }) { Text("Барлық сөз") }
                        TextButton(onClick = { onReset(player) }) { Text("Нөлдеу") }
                        IconButton(onClick = { onEdit(player) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { onDelete(player) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMasteryTab(
    mastery: List<VocabMasteryDto>,
    onEdit: (VocabMasteryDto) -> Unit,
    onDelete: (VocabMasteryDto) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf("") }
    val filtered = remember(mastery, filter) {
        val q = filter.trim().lowercase()
        if (q.isEmpty()) mastery
        else mastery.filter {
            it.userId.lowercase().contains(q) || it.wordId.lowercase().contains(q)
        }
    }
    Column {
        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            label = { Text("Іздеу (user / word)") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            singleLine = true,
        )
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { "${it.userId}_${it.wordId}" }) { row ->
                AdminEntityCard(
                    title = row.wordId,
                    subtitle = "user: ${row.userId.take(12)}…",
                    meta = "unlocked=${row.unlocked} · correct=${row.correctCount}",
                    onEdit = { onEdit(row) },
                    onDelete = { onDelete(row) },
                )
            }
        }
    }
}

@Composable
fun AdminVoiceTab(
    rows: List<VoiceExerciseProgressDto>,
    onEdit: (VoiceExerciseProgressDto) -> Unit,
    onDelete: (VoiceExerciseProgressDto) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(rows, key = { "${it.userId}_${it.exerciseId}" }) { row ->
            AdminEntityCard(
                title = row.exerciseId,
                subtitle = "user: ${row.userId.take(12)}…",
                meta = "mask=${row.passedPhraseMask} · done=${row.completed}",
                onEdit = { onEdit(row) },
                onDelete = { onDelete(row) },
            )
        }
    }
}

@Composable
fun AdminProfilesTab(
    profiles: List<ProfileDto>,
    onEdit: (ProfileDto) -> Unit,
    onDelete: (ProfileDto) -> Unit,
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(profiles, key = { it.id }) { profile ->
            AdminEntityCard(
                title = profile.displayName,
                subtitle = profile.email ?: "—",
                meta = "id: ${profile.id}",
                onEdit = { onEdit(profile) },
                onDelete = { onDelete(profile) },
            )
        }
    }
}

@Composable
fun AdminContentTab() {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Дыбыстық жаттығулар", fontWeight = FontWeight.Bold)
                    Text(
                        "Кодта: VoiceExerciseCatalog · ${VoiceExerciseCatalog.exercises.size} жаттығу",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Прогресс: voice_exercise_progress кестесі (админ → Дыбыс)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        items(VoiceExerciseCatalog.exercises, key = { it.id }) { ex ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(ex.title, fontWeight = FontWeight.Medium)
                    Text(ex.id, style = MaterialTheme.typography.labelSmall)
                    Text("${ex.lines.size} сөйлем", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Суретті ойын", fontWeight = FontWeight.Bold)
                    Text(
                        "Кодта: PictureNamingCatalog · ${PictureNamingCatalog.rounds.size} раунд",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Прогресс: player_progress.picture_round_index",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminEntityCard(
    title: String,
    subtitle: String,
    meta: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
                Text(meta, style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun AdminWordEditorDialog(
    existing: VocabWord?,
    onDismiss: () -> Unit,
    onSave: (id: String?, english: String, kazakh: String, exampleEn: String, difficulty: Int, onResult: (String?) -> Unit) -> Unit,
) {
    var english by rememberSaveable(existing?.id) { mutableStateOf(existing?.english.orEmpty()) }
    var kazakh by rememberSaveable(existing?.id) { mutableStateOf(existing?.kazakh.orEmpty()) }
    var exampleEn by rememberSaveable(existing?.id) { mutableStateOf(existing?.exampleEn.orEmpty()) }
    var difficulty by rememberSaveable(existing?.id) { mutableIntStateOf(existing?.difficulty ?: 2) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AdminFormDialog(
        title = if (existing == null) "Жаңа сөз" else "Сөзді өңдеу",
        onDismiss = { if (!busy) onDismiss() },
        onConfirm = {
            busy = true
            onSave(existing?.id, english, kazakh, exampleEn, difficulty) { err ->
                busy = false
                if (err == null) onDismiss() else errorText = err
            }
        },
        confirmEnabled = !busy,
    ) {
        existing?.let { Text("id: ${it.id}", style = MaterialTheme.typography.labelSmall) }
        OutlinedTextField(english, { english = it }, label = { Text("English") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(kazakh, { kazakh = it }, label = { Text("Қазақша") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(exampleEn, { exampleEn = it }, label = { Text("Example") }, modifier = Modifier.fillMaxWidth())
        DifficultyChips(difficulty) { difficulty = it }
        errorText?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
fun AdminPlayerEditorDialog(
    existing: PlayerProgressDto?,
    onDismiss: () -> Unit,
    onSave: (PlayerProgressDto, onResult: (String?) -> Unit) -> Unit,
) {
    var userId by rememberSaveable { mutableStateOf(existing?.userId.orEmpty()) }
    var totalXp by rememberSaveable { mutableStateOf((existing?.totalXp ?: 0).toString()) }
    var pictureRound by rememberSaveable { mutableStateOf((existing?.pictureRoundIndex ?: 0).toString()) }
    var dayStreak by rememberSaveable { mutableStateOf((existing?.dayStreak ?: 0).toString()) }
    var lastActive by rememberSaveable { mutableStateOf(existing?.lastActiveDate.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AdminFormDialog(
        title = if (existing == null) "Жаңа ойыншы" else "Ойыншы",
        onDismiss = { if (!busy) onDismiss() },
        onConfirm = {
            busy = true
            val row = PlayerProgressDto(
                userId = userId.trim(),
                totalXp = totalXp.toIntOrNull() ?: 0,
                pictureRoundIndex = pictureRound.toIntOrNull() ?: 0,
                dayStreak = dayStreak.toIntOrNull() ?: 0,
                lastActiveDate = lastActive.trim().ifBlank { null },
            )
            onSave(row) { err ->
                busy = false
                if (err == null) onDismiss() else errorText = err
            }
        },
        confirmEnabled = !busy,
    ) {
        OutlinedTextField(
            userId,
            { if (existing == null) userId = it },
            label = { Text("user_id") },
            enabled = existing == null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(totalXp, { totalXp = it.filter { c -> c.isDigit() } }, label = { Text("total_xp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(pictureRound, { pictureRound = it.filter { c -> c.isDigit() } }, label = { Text("picture_round") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(dayStreak, { dayStreak = it.filter { c -> c.isDigit() } }, label = { Text("day_streak") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(lastActive, { lastActive = it }, label = { Text("last_active (yyyy-MM-dd)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        errorText?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
fun AdminMasteryEditorDialog(
    existing: VocabMasteryDto?,
    onDismiss: () -> Unit,
    onSave: (VocabMasteryDto, onResult: (String?) -> Unit) -> Unit,
) {
    var userId by rememberSaveable { mutableStateOf(existing?.userId.orEmpty()) }
    var wordId by rememberSaveable { mutableStateOf(existing?.wordId.orEmpty()) }
    var unlocked by rememberSaveable { mutableStateOf(existing?.unlocked ?: true) }
    var correctCount by rememberSaveable { mutableStateOf((existing?.correctCount ?: 0).toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AdminFormDialog(
        title = if (existing == null) "Мастерство қосу" else "Мастерство",
        onDismiss = { if (!busy) onDismiss() },
        onConfirm = {
            busy = true
            onSave(
                VocabMasteryDto(
                    userId = userId.trim(),
                    wordId = wordId.trim(),
                    unlocked = unlocked,
                    correctCount = correctCount.toIntOrNull() ?: 0,
                ),
            ) { err ->
                busy = false
                if (err == null) onDismiss() else errorText = err
            }
        },
        confirmEnabled = !busy,
    ) {
        OutlinedTextField(userId, { userId = it }, label = { Text("user_id") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(wordId, { wordId = it }, label = { Text("word_id") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("unlocked")
            Switch(checked = unlocked, onCheckedChange = { unlocked = it })
        }
        OutlinedTextField(correctCount, { correctCount = it.filter { c -> c.isDigit() } }, label = { Text("correct_count") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        errorText?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
fun AdminVoiceEditorDialog(
    existing: VoiceExerciseProgressDto?,
    exerciseIds: List<String>,
    onDismiss: () -> Unit,
    onSave: (VoiceExerciseProgressDto, onResult: (String?) -> Unit) -> Unit,
) {
    var userId by rememberSaveable { mutableStateOf(existing?.userId.orEmpty()) }
    var exerciseId by rememberSaveable { mutableStateOf(existing?.exerciseId ?: exerciseIds.firstOrNull().orEmpty()) }
    var mask by rememberSaveable { mutableStateOf((existing?.passedPhraseMask ?: 0).toString()) }
    var completed by rememberSaveable { mutableStateOf(existing?.completed ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AdminFormDialog(
        title = if (existing == null) "Дыбыс прогресс" else "Өңдеу",
        onDismiss = { if (!busy) onDismiss() },
        onConfirm = {
            busy = true
            onSave(
                VoiceExerciseProgressDto(
                    userId = userId.trim(),
                    exerciseId = exerciseId.trim(),
                    passedPhraseMask = mask.toIntOrNull() ?: 0,
                    completed = completed,
                ),
            ) { err ->
                busy = false
                if (err == null) onDismiss() else errorText = err
            }
        },
        confirmEnabled = !busy,
    ) {
        OutlinedTextField(userId, { userId = it }, label = { Text("user_id") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(exerciseId, { exerciseId = it }, label = { Text("exercise_id") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (exerciseIds.isNotEmpty()) {
            Text("Мысал: ${exerciseIds.take(3).joinToString()}", style = MaterialTheme.typography.labelSmall)
        }
        OutlinedTextField(mask, { mask = it.filter { c -> c.isDigit() } }, label = { Text("passed_phrase_mask") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("completed")
            Switch(checked = completed, onCheckedChange = { completed = it })
        }
        errorText?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
fun AdminProfileEditorDialog(
    existing: ProfileDto?,
    onDismiss: () -> Unit,
    onSave: (ProfileDto, onResult: (String?) -> Unit) -> Unit,
) {
    var id by rememberSaveable { mutableStateOf(existing?.id.orEmpty()) }
    var email by rememberSaveable { mutableStateOf(existing?.email.orEmpty()) }
    var displayName by rememberSaveable { mutableStateOf(existing?.displayName.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AdminFormDialog(
        title = if (existing == null) "Профиль" else "Профильді өңдеу",
        onDismiss = { if (!busy) onDismiss() },
        onConfirm = {
            busy = true
            onSave(
                ProfileDto(
                    id = id.trim(),
                    email = email.trim().ifBlank { null },
                    displayName = displayName.trim(),
                ),
            ) { err ->
                busy = false
                if (err == null) onDismiss() else errorText = err
            }
        },
        confirmEnabled = !busy,
    ) {
        OutlinedTextField(id, { if (existing == null) id = it }, label = { Text("id (uuid)") }, enabled = existing == null, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(email, { email = it }, label = { Text("email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(displayName, { displayName = it }, label = { Text("display_name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        errorText?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun DifficultyChips(selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1 to "Easy", 2 to "Med", 3 to "Hard").forEach { (tier, label) ->
            FilterChip(selected = selected == tier, onClick = { onSelect(tier) }, label = { Text(label) })
        }
    }
}

@Composable
fun AdminConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Иә", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Жоқ") } },
    )
}

@Composable
private fun AdminFormDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content() } },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = confirmEnabled) { Text("Сақтау") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = confirmEnabled) { Text("Болдырмау") } },
    )
}
