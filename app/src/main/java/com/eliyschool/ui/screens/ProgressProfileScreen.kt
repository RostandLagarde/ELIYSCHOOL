package com.eliyschool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eliyschool.R
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.EarnedBadgeEntity
import com.eliyschool.data.local.LessonProgressEntity
import com.eliyschool.data.local.QuizAttemptEntity
import com.eliyschool.data.preferences.LearnerProfile
import com.eliyschool.ui.components.AvatarBadge
import com.eliyschool.ui.components.AvatarPickerRow
import com.eliyschool.ui.components.ClassLevelPickerSheet
import com.eliyschool.ui.components.VibrantCard
import com.eliyschool.ui.theme.LocalKamerColors
import com.eliyschool.ui.theme.ThemePreference

private data class BadgeCatalogItem(
    val id: String,
    val title: String,
    val hint: String,
    val icon: ImageVector
)

private val badgeCatalog = listOf(
    BadgeCatalogItem("first_lesson", "First Spark", "Complete 1 lesson offline", Icons.Rounded.Star),
    BadgeCatalogItem("five_lessons", "Dedicated Scholar", "Complete 5 lessons offline", Icons.Rounded.MenuBook),
    BadgeCatalogItem("first_quiz", "Quiz Challenger", "Finish 1 subject quiz", Icons.Rounded.Bolt),
    BadgeCatalogItem("ace_80", "Sharp Mind 80%+", "Score 80%+ on any quiz or mock", Icons.Rounded.EmojiEvents),
    BadgeCatalogItem("mock_finisher", "Exam Ready", "Finish a timed FSLC/GCE mock", Icons.Rounded.Timer),
    BadgeCatalogItem("p2p_connector", "Study Buddy", "Join or create a private study group", Icons.Rounded.Lock)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressProfileScreen(
    profile: LearnerProfile,
    lessonProgressMap: Map<String, LessonProgressEntity>,
    totalLessonsCount: Int,
    quizAttempts: List<QuizAttemptEntity>,
    earnedBadges: List<EarnedBadgeEntity>,
    onUpdateIdentity: (name: String, avatarIndex: Int) -> Unit,
    onUpdateClassLevel: (ClassLevel) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalKamerColors.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showClassPicker by remember { mutableStateOf(false) }

    val completedLessons = lessonProgressMap.values.count { it.completed }
    val avgAccuracy = if (quizAttempts.isEmpty()) 0 else {
        val totalScore = quizAttempts.sumOf { it.score }
        val totalQs = quizAttempts.sumOf { it.totalQuestions }.coerceAtLeast(1)
        (totalScore * 100) / totalQs
    }
    val unlockedIds = remember(earnedBadges) { earnedBadges.map { it.badgeId }.toSet() }

    if (showClassPicker) {
        ClassLevelPickerSheet(
            currentLevel = profile.classLevel,
            onSelect = onUpdateClassLevel,
            onDismiss = { showClassPicker = false }
        )
    }

    if (showEditDialog) {
        var draftName by remember { mutableStateOf(profile.name) }
        var draftAvatar by remember { mutableIntStateOf(profile.avatarIndex) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Learner Identity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Avatar", style = MaterialTheme.typography.labelLarge)
                    AvatarPickerRow(selectedIndex = draftAvatar, onSelect = { draftAvatar = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateIdentity(draftName, draftAvatar)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity & Level Card
            item {
                VibrantCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarBadge(avatarIndex = profile.avatarIndex, size = 58.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name.ifBlank { "Scholar" },
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    text = "${profile.classLevel.displayName} • Peer ID: ${profile.peerId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit profile")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Level ${profile.levelNumber} • ${profile.rankTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${profile.xpIntoCurrentLevel}/150 XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LinearProgressIndicator(
                            progress = { profile.xpIntoCurrentLevel / 150f },
                            color = extra.goldAccent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                        )

                        TextButton(
                            onClick = { showClassPicker = true },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Switch Class Level (${profile.classLevel.displayName})")
                        }
                    }
                }
            }

            // Summary Stats Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatMiniCard(
                        title = "Lessons",
                        value = "$completedLessons/$totalLessonsCount",
                        icon = Icons.Rounded.MenuBook,
                        tint = extra.cobaltAccent,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        title = "Quiz Avg",
                        value = "$avgAccuracy%",
                        icon = Icons.Rounded.EmojiEvents,
                        tint = extra.emeraldAccent,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        title = "Streak",
                        value = "${profile.streakDays}d",
                        icon = Icons.Rounded.LocalFireDepartment,
                        tint = extra.coralAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Theme Picker (Dark & Milky White!)
            item {
                VibrantCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "App Theme (Dark & Milky White)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                ThemePreference.MILKY_LIGHT to "Milky White",
                                ThemePreference.MIDNIGHT_DARK to "Midnight Dark",
                                ThemePreference.SYSTEM to "System"
                            ).forEach { (pref, label) ->
                                FilterChip(
                                    selected = profile.themePreference == pref,
                                    onClick = { onSetTheme(pref) },
                                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Gamified Badges Grid
            item {
                Text(
                    text = "Achievement Badges (${unlockedIds.size}/${badgeCatalog.size})",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 2
                ) {
                    badgeCatalog.forEach { badge ->
                        val unlocked = badge.id in unlockedIds
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (unlocked) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (unlocked) extra.goldAccent else extra.cardBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth(0.48f)
                                .alpha(if (unlocked) 1f else 0.62f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (unlocked) extra.goldAccent.copy(alpha = 0.22f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = badge.icon,
                                        contentDescription = badge.title,
                                        tint = if (unlocked) extra.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = badge.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = badge.hint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Recent Quiz & Mock History
            item {
                Text(
                    text = "Recent Quizzes & Mocks (${quizAttempts.size})",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            if (quizAttempts.isEmpty()) {
                item {
                    VibrantCard {
                        Text(
                            text = "Take a subject quiz or timed FSLC/GCE mock to see your scores and XP progress here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(quizAttempts.take(10), key = { it.id }) { attempt ->
                    VibrantCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(attempt.examLabel, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${attempt.mode} • ${attempt.score}/${attempt.totalQuestions} correct",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "+${attempt.xpEarned} XP",
                                style = MaterialTheme.typography.labelLarge,
                                color = extra.goldAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(id = R.string.independent_curriculum_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatMiniCard(
    title: String,
    value: String,
    icon: ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    VibrantCard(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
