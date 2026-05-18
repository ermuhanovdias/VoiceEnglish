package com.example.voiceenglish.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.voiceenglish.auth.AuthViewModel
import com.example.voiceenglish.data.AchievementUiItem
import com.example.voiceenglish.progress.LearningStats
import com.example.voiceenglish.ui.theme.BabbelCardShape
import com.example.voiceenglish.ui.theme.BabbelPrimaryButton
import com.example.voiceenglish.ui.theme.PlayfulListEnter
import com.example.voiceenglish.ui.theme.PlayfulSectionHeader
import com.example.voiceenglish.ui.theme.XpBadge

@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    profileViewModel: ProfileViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sessionEmail by authViewModel.sessionEmail.collectAsStateWithLifecycle()
    val sessionDisplayName by authViewModel.sessionDisplayName.collectAsStateWithLifecycle()
    val stats by profileViewModel.learningStats.collectAsStateWithLifecycle()
    val achievements by profileViewModel.achievementsState.collectAsStateWithLifecycle()
    var showAchievementsDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PlayfulSectionHeader(
            emoji = "🎮",
            title = "Профиль",
            subtitle = "Статистика, жетістіктер және аккаунт",
        )

        PlayfulListEnter(index = 0) {
            AchievementsEntryButton(
                unlockedCount = achievements.unlockedCount,
                totalCount = achievements.totalCount,
                onClick = { showAchievementsDialog = true },
            )
        }

        PlayfulListEnter(index = 1) {
            LearningStatsCard(stats = stats)
        }

        Text(
            text = "Аккаунт",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = "Қонақ ретінде де оқу статистикасы сақталады. Аккаунтқа кірсеңіз, прогресс құрылғыда сақталады.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when (val email = sessionEmail) {
            null -> GuestAccountCard(
                onNavigateToLogin = onNavigateToLogin,
                onNavigateToRegister = onNavigateToRegister,
            )
            else -> SignedInAccountCard(
                email = email,
                displayName = sessionDisplayName?.takeIf { it.isNotBlank() }
                    ?: email.substringBefore('@'),
                onLogout = { authViewModel.logout() },
            )
        }

        OutlinedButton(
            onClick = onNavigateToAdmin,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Әкімші панелі")
        }
    }

    if (showAchievementsDialog) {
        AchievementsDialog(
            state = achievements,
            onDismiss = { showAchievementsDialog = false },
        )
    }
}

@Composable
private fun AchievementsEntryButton(
    unlockedCount: Int,
    totalCount: Int,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = BabbelCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "🏆 Жетістіктер",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Алынған: $unlockedCount / $totalCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = "🏆",
                fontSize = 32.sp,
            )
        }
    }
}

@Composable
private fun AchievementsDialog(
    state: ProfileAchievementsState,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "title") {
                        Text(
                            text = "Жетістіктер",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 40.dp),
                        )
                    }
                    item(key = "count") {
                        Text(
                            text = "${state.unlockedCount} / ${state.totalCount} алынды",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.unlocked.isNotEmpty()) {
                        item(key = "unlocked_hdr") {
                            Text(
                                text = "Алынған",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(state.unlocked, key = { it.definition.id }) { item ->
                            AchievementRow(item = item, unlocked = true)
                        }
                    }
                    if (state.locked.isNotEmpty()) {
                        item(key = "locked_hdr") {
                            Text(
                                text = "Алда",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        items(state.locked, key = { it.definition.id }) { item ->
                            AchievementRow(item = item, unlocked = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LearningStatsCard(stats: LearningStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = BabbelCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "📊 Оқу статистикасы",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                XpBadge(text = "LVL ${stats.level}")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(text = "🔥", fontSize = 44.sp)
                Column {
                    Text(
                        text = "${stats.dayStreak}",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (stats.dayStreak == 1) {
                            "күн қатарынан ойнадыңыз!"
                        } else {
                            "күн қатарынан ойнадыңыз!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Деңгей ${stats.level}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = "${stats.xpIntoLevel} / ${stats.xpForNextLevel} XP",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val levelProgress = if (stats.xpForNextLevel > 0) {
                    stats.xpIntoLevel.toFloat() / stats.xpForNextLevel.toFloat()
                } else {
                    0f
                }
                LinearProgressIndicator(
                    progress = { levelProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Жалпы XP: ${stats.totalXp}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            StatLine(label = "Суретті ойын", value = "${stats.pictureRoundsCompleted} раунд")
            StatLine(
                label = "Дыбыстық жаттығулар",
                value = "${stats.voiceExercisesCompleted} / ${stats.voiceExercisesTotal}",
            )
            StatLine(
                label = "Сөздік",
                value = "${stats.vocabWordsUnlocked} / ${stats.vocabWordsTotal}",
            )
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun AchievementRow(item: AchievementUiItem, unlocked: Boolean) {
    val def = item.definition
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (unlocked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (unlocked) def.emoji else "🔒",
                fontSize = 28.sp,
                modifier = Modifier.width(40.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = def.titleKk,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (unlocked) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = def.descriptionKk,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!unlocked) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun GuestAccountCard(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = BabbelCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Қонақ ретінде кірдіңіз",
                style = MaterialTheme.typography.titleMedium,
            )
            BabbelPrimaryButton(onClick = onNavigateToLogin) {
                Text("Кіру")
            }
            OutlinedButton(
                onClick = onNavigateToRegister,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Тіркелу")
            }
        }
    }
}

@Composable
private fun SignedInAccountCard(
    email: String,
    displayName: String,
    onLogout: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = BabbelCardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "Кірдіңіз", style = MaterialTheme.typography.labelLarge)
            Text(text = displayName, style = MaterialTheme.typography.titleLarge)
            Text(
                text = email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) {
                Text("Шығу")
            }
        }
    }
}
