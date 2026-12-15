package com.eliyschool.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.EarnedBadgeEntity
import com.eliyschool.data.local.LessonEntity
import com.eliyschool.data.local.LessonProgressEntity
import com.eliyschool.data.local.QuizAttemptEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.data.preferences.LearnerProfile
import com.eliyschool.ui.components.AvatarPickerGrid
import com.eliyschool.ui.components.ClassLevelPickerSheet
import com.eliyschool.ui.components.JuicyProgressBar
import com.eliyschool.ui.components.LearnerAvatar
import com.eliyschool.ui.components.avatarCatalog
import com.eliyschool.ui.theme.LocalKamerColors
import com.eliyschool.ui.theme.ThemePreference
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class BadgeInfo(val id: String, val title: String, val hint: String, val icon: ImageVector, val color: Color)

private val badgeCatalog = listOf(
    BadgeInfo("first_lesson", "First Spark", "Complete 1 lesson", Icons.Rounded.Star, Color(0xFFF59E0B)),
    BadgeInfo("five_lessons", "Dedicated Scholar", "Complete 5 lessons", Icons.Rounded.MenuBook, Color(0xFF2563EB)),
    BadgeInfo("first_quiz", "Quiz Challenger", "Finish 1 practice quiz", Icons.Rounded.Bolt, Color(0xFF7C3AED)),
    BadgeInfo("ace_80", "Sharp Mind", "Score 80%+ on a quiz", Icons.Rounded.EmojiEvents, Color(0xFFEAB308)),
    BadgeInfo("mock_finisher", "Exam Ready", "Finish a timed mock", Icons.Rounded.Timer, Color(0xFFDC2626)),
    BadgeInfo("p2p_connector", "Study Buddy", "Join a study group", Icons.Rounded.Groups, Color(0xFF059669))
)

private fun dateOf(epochDay: Long): String =
    if (epochDay <= 0) "—" else SimpleDateFormat("d MMM yyyy", Locale.UK).format(Date(epochDay * 86_400_000L))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profile: LearnerProfile,
    allSubjects: List<SubjectEntity>,
    allLessons: List<LessonEntity>,
    lessonProgressMap: Map<String, LessonProgressEntity>,
    quizAttempts: List<QuizAttemptEntity>,
    earnedBadges: List<EarnedBadgeEntity>,
    groupsCount: Int,
    onUpdateIdentity: (name: String, avatarIndex: Int) -> Unit,
    onUpdateAboutMe: (motto: String, school: String, dreamJob: String, favourite: String) -> Unit,
    onUpdateClassLevel: (ClassLevel) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetDailyGoal: (Int) -> Unit
) {
    val extra = LocalKamerColors.current
    var editing by remember { mutableStateOf(false) }
    var showClassPicker by remember { mutableStateOf(false) }

    val subjectById = remember(allSubjects) { allSubjects.associateBy { it.id } }
    val completed = lessonProgressMap.values.filter { it.completed }
    val perfect = completed.count { it.practiceSolved }
    val totalQ = quizAttempts.sumOf { it.totalQuestions }
    val avgScore = if (totalQ == 0) null else quizAttempts.sumOf { it.score } * 100 / totalQ
    val mocks = quizAttempts.count { it.mode == "MOCK_EXAM" }
    val unlocked = earnedBadges.map { it.badgeId }.toSet()
    val classSubjects = allSubjects.filter { it.classLevel == profile.classLevel.name }
    val lessonsBySubject = remember(allLessons) { allLessons.groupingBy { it.subjectId }.eachCount() }
    val doneBySubject = completed.groupingBy { it.subjectId }.eachCount()

    // Strongest and weakest subjects from quiz accuracy (at least 3 questions answered)
    val accuracyBySubject = quizAttempts.groupBy { it.subjectId }
        .mapValues { (_, list) -> list.sumOf { it.score } to list.sumOf { it.totalQuestions } }
        .filter { it.value.second >= 3 && subjectById.containsKey(it.key) }
        .mapValues { it.value.first * 100 / it.value.second }
    val strongest = accuracyBySubject.maxByOrNull { it.value }
    val weakest = accuracyBySubject.filter { it.key != strongest?.key }.minByOrNull { it.value }
    val mostStudied = doneBySubject.filterKeys { subjectById.containsKey(it) }.maxByOrNull { it.value }

    if (showClassPicker) {
        ClassLevelPickerSheet(currentLevel = profile.classLevel, onSelect = onUpdateClassLevel, onDismiss = { showClassPicker = false })
    }
    if (editing) {
        EditProfileDialog(
            profile = profile,
            subjectNames = classSubjects.map { it.name },
            onDismiss = { editing = false },
            onSave = { name, avatar, motto, school, dream, fav ->
                onUpdateIdentity(name, avatar)
                onUpdateAboutMe(motto, school, dream, fav)
                editing = false
            }
        )
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Introduction card
            item {
                val style = avatarCatalog[profile.avatarIndex.mod(avatarCatalog.size)]
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extra.cardBorder)) {
                    Column {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .background(Brush.horizontalGradient(listOf(style.bgTop, style.bgBottom)))
                        ) {
                            IconButton(
                                onClick = { editing = true },
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)).testTag("edit_profile_button")
                            ) { Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = Color(0xFF111111), modifier = Modifier.size(18.dp)) }
                        }
                        Column(Modifier.padding(horizontal = 16.dp).offset(y = (-36).dp)) {
                            Box(Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface).padding(3.dp)) {
                                LearnerAvatar(profile.avatarIndex, size = 72.dp)
                            }
                            Text(profile.name.ifBlank { "Scholar" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "${profile.classLevel.displayName} · ${profile.classLevel.examTag}" + (if (profile.school.isNotBlank()) " · ${profile.school}" else ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ProfileChip(Icons.Rounded.MilitaryTech, profile.rankTitle, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                ProfileChip(Icons.Rounded.CalendarMonth, "Since ${dateOf(profile.joinedEpochDay)}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface)
                            }
                            Text(
                                if (profile.motto.isNotBlank()) "“${profile.motto}”" else "Tap the pencil to add your motto, school and dream job.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = if (profile.motto.isNotBlank()) FontStyle.Italic else FontStyle.Normal,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        Column(Modifier.padding(start = 16.dp, end = 16.dp).offset(y = (-24).dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            InfoLine(Icons.Rounded.Work, "Dream job", profile.dreamJob.ifBlank { "Not set yet" })
                            InfoLine(Icons.Rounded.Favorite, "Favourite subject", profile.favouriteSubject.ifBlank { "Not set yet" })
                            mostStudied?.let { (sid, n) -> InfoLine(Icons.Rounded.MenuBook, "Most studied", "${subjectById[sid]?.name} ($n lessons)") }
                        }
                    }
                }
            }

            // Level
            item {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extra.cardBorder)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Level ${profile.levelNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Text("${profile.xpIntoCurrentLevel} / 150 XP to level ${profile.levelNumber + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                        JuicyProgressBar(profile.xpIntoCurrentLevel / 150f, extra.goldAccent, Modifier.fillMaxWidth())
                    }
                }
            }

            // Statistics
            item {
                val stats = listOf(
                    Triple(Icons.Rounded.LocalFireDepartment, "${profile.liveStreak} days", "Streak (best ${maxOf(profile.bestStreak, profile.liveStreak)})") to Color(0xFFF97316),
                    Triple(Icons.Rounded.Star, "${profile.totalXp}", "Total XP") to extra.goldAccent,
                    Triple(Icons.Rounded.CheckCircle, "${completed.size}", "Lessons done ($perfect perfect)") to extra.emeraldAccent,
                    Triple(Icons.Rounded.Quiz, "${quizAttempts.size}", "Quizzes ($mocks mocks)") to Color(0xFF7C3AED),
                    Triple(Icons.Rounded.Percent, avgScore?.let { "$it%" } ?: "—", "Average score") to Color(0xFF2563EB),
                    Triple(Icons.Rounded.Groups, "$groupsCount", "Study groups") to Color(0xFF0891B2)
                )
                FlowRow(maxItemsInEachRow = 2, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    stats.forEach { (t, color) ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, extra.cardBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(t.first, null, tint = color, modifier = Modifier.size(22.dp))
                                Column {
                                    Text(t.second, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(t.third, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // This week's XP
            item {
                val week = profile.lastSevenDays()
                val max = (week.maxOfOrNull { it.second } ?: 0).coerceAtLeast(profile.dailyGoalXp)
                val letters = listOf("M", "T", "W", "T", "F", "S", "S")
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extra.cardBorder)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("This week · ${week.sumOf { it.second }} XP", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Row(Modifier.fillMaxWidth().height(96.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                            week.forEachIndexed { i, (day, xp) ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                    if (xp > 0) Text("$xp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Box(
                                        Modifier
                                            .width(18.dp)
                                            .height((60f * xp / max).coerceAtLeast(3f).dp)
                                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                            .background(if (xp >= profile.dailyGoalXp) extra.emeraldAccent else if (xp > 0) Color(0xFFF97316) else MaterialTheme.colorScheme.surfaceVariant)
                                    )
                                    Text(
                                        letters[((day + 3) % 7).toInt()],
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (i == week.lastIndex) FontWeight.ExtraBold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Text("Green bars reached your daily goal of ${profile.dailyGoalXp} XP.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // Strengths
            if (strongest != null) {
                item {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extra.cardBorder)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Strengths", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            InfoLine(Icons.Rounded.TrendingUp, "Best subject", "${subjectById[strongest.key]?.name} · ${strongest.value}%")
                            weakest?.let { InfoLine(Icons.Rounded.FitnessCenter, "Needs practice", "${subjectById[it.key]?.name} · ${it.value}%") }
                        }
                    }
                }
            }

            // Badges
            item {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extra.cardBorder)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Badges · ${unlocked.size}/${badgeCatalog.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        FlowRow(maxItemsInEachRow = 3, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            badgeCatalog.forEach { b ->
                                val got = b.id in unlocked
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        Modifier.size(44.dp).clip(CircleShape).background(if (got) b.color else MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(if (got) b.icon else Icons.Rounded.Lock, null, tint = if (got) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                                    }
                                    Text(b.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(b.hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }

            // Recent quizzes
            if (quizAttempts.isNotEmpty()) {
                item {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extra.cardBorder)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Recent quizzes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            quizAttempts.take(5).forEach { a ->
                                val pct = if (a.totalQuestions > 0) a.score * 100 / a.totalQuestions else 0
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(a.examLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${a.score}/${a.totalQuestions}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pct >= 50) extra.emeraldAccent else extra.coralAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Settings
            item {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extra.cardBorder)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Settings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Row(
                            Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { showClassPicker = true }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.School, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                            Text("Class", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).padding(start = 10.dp))
                            Text(profile.classLevel.displayName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                            Text("Sound effects", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).padding(start = 10.dp))
                            Switch(checked = profile.soundOn, onCheckedChange = onSetSound, modifier = Modifier.testTag("sound_switch"))
                        }
                        Text("Daily goal", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(30 to "Casual", 50 to "Regular", 100 to "Serious", 150 to "Intense").forEach { (xp, label) ->
                                SmallChoice("$label\n$xp XP", profile.dailyGoalXp == xp, Modifier.weight(1f)) { onSetDailyGoal(xp) }
                            }
                        }
                        Text("Theme", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(ThemePreference.MILKY_LIGHT to "Light", ThemePreference.MIDNIGHT_DARK to "Dark", ThemePreference.SYSTEM to "Phone").forEach { (t, label) ->
                                SmallChoice(label, profile.themePreference == t, Modifier.weight(1f)) { onSetTheme(t) }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun ProfileChip(icon: ImageVector, text: String, bg: Color, fg: Color) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
    }
}

@Composable
private fun InfoLine(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text("$label: ", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(start = 8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SmallChoice(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    )
}

@Composable
private fun EditProfileDialog(
    profile: LearnerProfile,
    subjectNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (name: String, avatar: Int, motto: String, school: String, dream: String, fav: String) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var avatar by remember { mutableIntStateOf(profile.avatarIndex) }
    var motto by remember { mutableStateOf(profile.motto) }
    var school by remember { mutableStateOf(profile.school) }
    var dream by remember { mutableStateOf(profile.dreamJob) }
    var fav by remember { mutableStateOf(profile.favouriteSubject) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit my profile") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.take(30) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Avatar", style = MaterialTheme.typography.labelLarge)
                AvatarPickerGrid(selectedIndex = avatar, onSelect = { avatar = it }, itemSize = 40.dp)
                OutlinedTextField(motto, { motto = it.take(140) }, label = { Text("My motto") }, placeholder = { Text("e.g. Hard work beats talent") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(school, { school = it.take(80) }, label = { Text("School") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(dream, { dream = it.take(60) }, label = { Text("Dream job") }, placeholder = { Text("e.g. Doctor, Engineer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(fav, { fav = it.take(60) }, label = { Text("Favourite subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (subjectNames.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subjectNames.take(14).forEach { n ->
                            SuggestionChip(onClick = { fav = n }, label = { Text(n, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(name, avatar, motto, school, dream, fav) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
