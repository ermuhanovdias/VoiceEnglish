package com.example.voiceenglish.ui.admin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.voiceenglish.admin.AdminTab
import com.example.voiceenglish.admin.AdminViewModel
import com.example.voiceenglish.data.VocabWord
import com.example.voiceenglish.data.VoiceExerciseCatalog
import com.example.voiceenglish.supabase.PlayerProgressDto
import com.example.voiceenglish.supabase.ProfileDto
import com.example.voiceenglish.supabase.VocabMasteryDto
import com.example.voiceenglish.supabase.VoiceExerciseProgressDto

@Composable
fun AdminPanelScreen(
    viewModel: AdminViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var wordEditor by remember { mutableStateOf<VocabWord?>(null) }
    var showAddWord by rememberSaveable { mutableStateOf(false) }
    var playerEditor by remember { mutableStateOf<PlayerProgressDto?>(null) }
    var showAddPlayer by rememberSaveable { mutableStateOf(false) }
    var masteryEditor by remember { mutableStateOf<VocabMasteryDto?>(null) }
    var showAddMastery by rememberSaveable { mutableStateOf(false) }
    var voiceEditor by remember { mutableStateOf<VoiceExerciseProgressDto?>(null) }
    var showAddVoice by rememberSaveable { mutableStateOf(false) }
    var profileEditor by remember { mutableStateOf<ProfileDto?>(null) }
    var showAddProfile by rememberSaveable { mutableStateOf(false) }

    var confirmDeleteWord by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDeletePlayer by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDeleteMastery by remember { mutableStateOf<Pair<String, String>?>(null) }
    var confirmDeleteVoice by remember { mutableStateOf<Pair<String, String>?>(null) }
    var confirmDeleteProfile by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmResetPlayer by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }

    val tabs = AdminTab.entries
    val selectedIndex = tabs.indexOf(state.selectedTab).coerceAtLeast(0)
    val exerciseIds = remember { VoiceExerciseCatalog.exercises.map { it.id } }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            when (state.selectedTab) {
                AdminTab.Words -> FabAdd { wordEditor = null; showAddWord = true }
                AdminTab.Players -> FabAdd { playerEditor = null; showAddPlayer = true }
                AdminTab.Mastery -> FabAdd { masteryEditor = null; showAddMastery = true }
                AdminTab.Voice -> FabAdd { voiceEditor = null; showAddVoice = true }
                AdminTab.Profiles -> FabAdd { profileEditor = null; showAddProfile = true }
                AdminTab.Overview, AdminTab.Content -> { }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Әкімші панелі",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { viewModel.refreshAll() }, enabled = !state.busy) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
                TextButton(onClick = { viewModel.logout(); onLogout() }) {
                    Text("Шығу")
                }
            }

            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
            }
            state.message?.let {
                Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 16.dp))
            }

            ScrollableTabRow(selectedTabIndex = selectedIndex, edgePadding = 8.dp) {
                tabs.forEachIndexed { index, tab ->
                    Tab(
                        selected = selectedIndex == index,
                        onClick = { viewModel.selectTab(tab) },
                        text = { Text(tab.title) },
                    )
                }
            }

            if (state.busy) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                when (state.selectedTab) {
                    AdminTab.Overview -> AdminOverviewTab(state.dashboard, state.profiles, viewModel)
                    AdminTab.Words -> AdminWordsTab(
                        words = state.words,
                        onEdit = { wordEditor = it; showAddWord = true },
                        onDelete = { confirmDeleteWord = it.id },
                    )
                    AdminTab.Players -> AdminPlayersTab(
                        players = state.players,
                        profiles = state.profiles,
                        onEdit = { playerEditor = it; showAddPlayer = true },
                        onDelete = { confirmDeletePlayer = it.userId },
                        onReset = { confirmResetPlayer = it.userId },
                        onUnlockAll = { player ->
                            viewModel.unlockAllWordsForUser(player.userId) { err -> actionError = err }
                        },
                    )
                    AdminTab.Mastery -> AdminMasteryTab(
                        mastery = state.mastery,
                        onEdit = { masteryEditor = it; showAddMastery = true },
                        onDelete = { confirmDeleteMastery = it.userId to it.wordId },
                    )
                    AdminTab.Voice -> AdminVoiceTab(
                        rows = state.voiceProgress,
                        onEdit = { voiceEditor = it; showAddVoice = true },
                        onDelete = { confirmDeleteVoice = it.userId to it.exerciseId },
                    )
                    AdminTab.Profiles -> AdminProfilesTab(
                        profiles = state.profiles,
                        onEdit = { profileEditor = it; showAddProfile = true },
                        onDelete = { confirmDeleteProfile = it.id },
                    )
                    AdminTab.Content -> AdminContentTab()
                }
            }
        }
    }

    if (showAddWord) {
        AdminWordEditorDialog(
            existing = wordEditor,
            onDismiss = { showAddWord = false; wordEditor = null },
            onSave = { id, en, kk, ex, d, cb -> viewModel.saveWord(id, en, kk, ex, d, cb) },
        )
    }
    if (showAddPlayer) {
        AdminPlayerEditorDialog(
            existing = playerEditor,
            onDismiss = { showAddPlayer = false; playerEditor = null },
            onSave = { row, cb -> viewModel.savePlayer(row, cb) },
        )
    }
    if (showAddMastery) {
        AdminMasteryEditorDialog(
            existing = masteryEditor,
            onDismiss = { showAddMastery = false; masteryEditor = null },
            onSave = { row, cb -> viewModel.saveMastery(row, cb) },
        )
    }
    if (showAddVoice) {
        AdminVoiceEditorDialog(
            existing = voiceEditor,
            exerciseIds = exerciseIds,
            onDismiss = { showAddVoice = false; voiceEditor = null },
            onSave = { row, cb -> viewModel.saveVoiceProgress(row, cb) },
        )
    }
    if (showAddProfile) {
        AdminProfileEditorDialog(
            existing = profileEditor,
            onDismiss = { showAddProfile = false; profileEditor = null },
            onSave = { row, cb -> viewModel.saveProfile(row, cb) },
        )
    }

    confirmDeleteWord?.let { id ->
        val label = state.words.find { it.id == id }?.english.orEmpty()
        AdminConfirmDialog("Сөзді жою", "«$label» жойылсын ба?", { confirmDeleteWord = null }) {
            viewModel.deleteWord(id) { actionError = it; confirmDeleteWord = null }
        }
    }
    confirmDeletePlayer?.let { id ->
        AdminConfirmDialog("Ойыншы", "user_id $id — барлық деректер жойылады.", { confirmDeletePlayer = null }) {
            viewModel.deletePlayer(id) { actionError = it; confirmDeletePlayer = null }
        }
    }
    confirmResetPlayer?.let { id ->
        AdminConfirmDialog("Нөлдеу", "XP, streak және дыбыс прогрессі нөлденеді.", { confirmResetPlayer = null }) {
            viewModel.resetPlayer(id) { actionError = it; confirmResetPlayer = null }
        }
    }
    confirmDeleteMastery?.let { (uid, wid) ->
        AdminConfirmDialog("Жою", "$uid / $wid", { confirmDeleteMastery = null }) {
            viewModel.deleteMastery(uid, wid) { actionError = it; confirmDeleteMastery = null }
        }
    }
    confirmDeleteVoice?.let { (uid, eid) ->
        AdminConfirmDialog("Жою", "$uid / $eid", { confirmDeleteVoice = null }) {
            viewModel.deleteVoiceProgress(uid, eid) { actionError = it; confirmDeleteVoice = null }
        }
    }
    confirmDeleteProfile?.let { id ->
        AdminConfirmDialog("Профиль", "id: $id", { confirmDeleteProfile = null }) {
            viewModel.deleteProfile(id) { actionError = it; confirmDeleteProfile = null }
        }
    }
    actionError?.let { err ->
        AlertDialog(
            onDismissRequest = { actionError = null },
            title = { Text("Қате") },
            text = { Text(err) },
            confirmButton = {
                TextButton(onClick = { actionError = null }) { Text("Жарайды") }
            },
        )
    }
}

@Composable
private fun FabAdd(onClick: () -> Unit) {
    FloatingActionButton(onClick = onClick) {
        Icon(Icons.Default.Add, contentDescription = "Add")
    }
}
