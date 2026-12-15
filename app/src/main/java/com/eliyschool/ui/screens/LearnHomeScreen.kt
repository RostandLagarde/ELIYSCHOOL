package com.eliyschool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.LessonEntity
import com.eliyschool.data.local.LessonProgressEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.data.preferences.LearnerProfile
import com.eliyschool.ui.components.ClassLevelPickerSheet
import com.eliyschool.ui.components.ProgressRing
import com.eliyschool.ui.components.PushButton
import com.eliyschool.ui.components.subjectIconFor
import com.eliyschool.ui.theme.LocalKamerColors

private val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")

/** Encouraging line for the daily-goal card, depending on how far the learner is today. */
private fun goalMessage(profile: LearnerProfile): String {
    val today = profile.xpTodayNow
    val goal = profile.dailyGoalXp
    return when {
        today >= goal * 2 -> "Double goal! You are on fire today."
        today >= goal -> "Goal reached. Every extra lesson is a bonus!"
        today == 0 && profile.liveStreak > 0 -> "Keep your ${profile.liveStreak}-day streak alive: one lesson is enough."
        today == 0 -> "Start a lesson to light your streak."
        else -> "${goal - today} XP to go. You can do it!"
    }
}

@Composable
fun LearnHomeScreen(
    profile: LearnerProfile,
    subjects: List<SubjectEntity>,
    allLessons: List<LessonEntity>,
    progressMap: Map<String, LessonProgressEntity>,
    onSelectClassLevel: (ClassLevel) -> Unit,
    onOpenSubject: (SubjectEntity) -> Unit,
    onOpenLesson: (LessonEntity) -> Unit,
    onQuickStartExams: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClassPicker by remember { mutableStateOf(false) }
    val extra = LocalKamerColors.current
    val lessonsBySubject = remember(allLessons) { allLessons.groupBy { it.subjectId }.mapValues { (_, v) -> v.sortedBy { it.orderIndex } } }

    // "Continue" = next lesson in the subject the learner worked on most recently
    val continueTarget = remember(subjects, lessonsBySubject, progressMap) {
        val ids = subjects.map { it.id }.toSet()
        val recentSubjectId = progressMap.values.filter { it.subjectId in ids }.maxByOrNull { it.completedAt }?.subjectId
        val ordered = listOfNotNull(subjects.firstOrNull { it.id == recentSubjectId }) + subjects.filter { it.id != recentSubjectId }
        ordered.firstNotNullOfOrNull { s ->
            lessonsBySubject[s.id]?.firstOrNull { progressMap[it.id]?.completed != true }?.let { s to it }
        }
    }

    if (showClassPicker) {
        ClassLevelPickerSheet(
            currentLevel = profile.classLevel,
            onSelect = onSelectClassLevel,
            onDismiss = { showClassPicker = false }
        )
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Daily goal + streak week
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extra.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val today = profile.xpTodayNow
                            ProgressRing(
                                progress = today.toFloat() / profile.dailyGoalXp.coerceAtLeast(1),
                                color = if (today >= profile.dailyGoalXp) extra.emeraldAccent else Color(0xFFF97316),
                                size = 52.dp,
                                stroke = 5.dp
                            ) {
                                Icon(
                                    Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (profile.studiedToday) Color(0xFFF97316) else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Daily goal · ${profile.xpTodayNow}/${profile.dailyGoalXp} XP",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(goalMessage(profile), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${profile.liveStreak}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFFEA580C))
                                Text("day streak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        // Last 7 days: filled = studied that day
                        val week = profile.lastSevenDays()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            week.forEachIndexed { i, (day, xp) ->
                                val dow = ((day + 3) % 7).toInt() // epoch day 0 was a Thursday
                                val isToday = i == week.lastIndex
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        dayLetters[dow],
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Box(
                                        Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(if (xp > 0) Color(0xFFF97316) else MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (xp > 0) Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Continue where you left off
            continueTarget?.let { (subj, lesson) ->
                item {
                    val accent = Color(subj.colorHex)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = accent.copy(alpha = if (extra.isDark) 0.22f else 0.1f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SubjectIcon(subj, size = 40)
                            Column(Modifier.weight(1f)) {
                                Text("Continue · ${subj.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${lesson.durationMinutes} min · +${lesson.xpReward} XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            PushButton(
                                text = "Start",
                                onClick = { onOpenLesson(lesson) },
                                color = accent.darker(0.1f),
                                icon = Icons.Rounded.PlayArrow,
                                height = 38.dp,
                                modifier = Modifier.width(96.dp).testTag("continue_lesson_button")
                            )
                        }
                    }
                }
            }

            // Class level switcher
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${profile.classLevel.displayName} subjects",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { showClassPicker = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("class_picker_pill"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Change class", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Icon(Icons.Rounded.KeyboardArrowDown, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ClassLevel.entries) { level ->
                            val selected = level == profile.classLevel
                            Text(
                                level.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onSelectClassLevel(level) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("quick_level_${level.name}")
                            )
                        }
                    }
                }
            }

            // Subjects, two per row
            val rows = subjects.chunked(2)
            items(rows.size) { r ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows[r].forEach { subject ->
                        val subjLessons = lessonsBySubject[subject.id].orEmpty()
                        val done = subjLessons.count { progressMap[it.id]?.completed == true }
                        SubjectTile(
                            subject = subject,
                            done = done,
                            total = subjLessons.size,
                            onClick = { onOpenSubject(subject) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rows[r].size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Exam prep shortcut
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onQuickStartExams)
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(24.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${profile.classLevel.examTag}: timed mock exams", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("Practise past questions against the clock.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

private fun Color.darker(f: Float) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

@Composable
fun SubjectIcon(subject: SubjectEntity, size: Int = 36) {
    val accent = Color(subject.colorHex)
    Box(
        Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size / 3.5f).dp))
            .background(accent),
        contentAlignment = Alignment.Center
    ) {
        Icon(subjectIconFor(subject.iconKey), contentDescription = null, tint = Color.White, modifier = Modifier.size((size * 0.55f).dp))
    }
}

@Composable
private fun SubjectTile(
    subject: SubjectEntity,
    done: Int,
    total: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalKamerColors.current
    val accent = Color(subject.colorHex)
    val progress = if (total > 0) done.toFloat() / total else 0f
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.cardBorder),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("subject_card_${subject.id}")
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SubjectIcon(subject, 34)
                Spacer(Modifier.weight(1f))
                ProgressRing(progress = progress, color = accent, size = 30.dp, stroke = 3.dp) {
                    Text("${(progress * 100).toInt()}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Text(
                subject.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                minLines = 2
            )
            Text("$done / $total lessons", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
