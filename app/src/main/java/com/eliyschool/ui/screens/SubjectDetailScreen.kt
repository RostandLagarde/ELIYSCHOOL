package com.eliyschool.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.LessonEntity
import com.eliyschool.data.local.LessonProgressEntity
import com.eliyschool.data.local.QuizQuestionEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.ui.components.CompactTopBar
import com.eliyschool.ui.components.JuicyProgressBar
import com.eliyschool.ui.components.LearnerAvatar
import com.eliyschool.ui.components.PushButton
import com.eliyschool.ui.components.VibrantCard
import com.eliyschool.ui.components.darker
import com.eliyschool.ui.theme.LocalKamerColors
import com.eliyschool.ui.viewmodel.DownloadStatus

/** Horizontal offsets that make the lesson path snake left and right. */
private val pathOffsets = listOf(0, 44, 70, 44, 0, -44, -70, -44)

@Composable
fun SubjectDetailScreen(
    subject: SubjectEntity,
    lessons: List<LessonEntity>,
    questions: List<QuizQuestionEntity>,
    progressMap: Map<String, LessonProgressEntity>,
    avatarIndex: Int = 0,
    onBack: () -> Unit,
    onOpenLesson: (LessonEntity) -> Unit,
    onStartSubjectQuiz: () -> Unit,
    onStartTimedMock: () -> Unit,
    downloadStatus: DownloadStatus? = null,
    onDownloadAll: () -> Unit = {}
) {
    val accent = Color(subject.colorHex)
    val extra = LocalKamerColors.current
    val classDisplay = runCatching { ClassLevel.valueOf(subject.classLevel).displayName }.getOrDefault(subject.classLevel)
    val done = lessons.count { progressMap[it.id]?.completed == true }
    val currentIdx = lessons.indexOfFirst { progressMap[it.id]?.completed != true }
    // Units of 12 lessons follow the three school terms (weeks 1-12, 13-24, 25-36).
    val units = remember(lessons) { lessons.chunked(12) }
    var showQuestions by remember { mutableStateOf(false) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CompactTopBar(
            title = { Text(subject.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("subject_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        )
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Subject summary
                item {
                    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, extra.cardBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SubjectIcon(subject, 40)
                                Column(Modifier.weight(1f)) {
                                    Text("$classDisplay · ${subject.examFocus}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text("$done of ${lessons.size} lessons done", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            JuicyProgressBar(progress = if (lessons.isEmpty()) 0f else done.toFloat() / lessons.size, color = accent, modifier = Modifier.fillMaxWidth(), height = 10.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PushButton(
                                    text = "Practice",
                                    onClick = onStartSubjectQuiz,
                                    enabled = questions.isNotEmpty(),
                                    color = accent.darker(0.1f),
                                    icon = Icons.Rounded.Bolt,
                                    height = 40.dp,
                                    modifier = Modifier.weight(1f).testTag("start_subject_quiz_button")
                                )
                                PushButton(
                                    text = "Timed mock",
                                    onClick = onStartTimedMock,
                                    enabled = questions.isNotEmpty(),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    icon = Icons.Rounded.Timer,
                                    height = 40.dp,
                                    modifier = Modifier.weight(1f).testTag("start_subject_mock_button")
                                )
                            }
                        }
                    }
                }

                // The lesson path, one unit per school term
                units.forEachIndexed { u, unitLessons ->
                    val first = u * 12
                    val unitDone = unitLessons.count { progressMap[it.id]?.completed == true }
                    item(key = "unit_$u") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (u % 2 == 0) accent.darker(0.15f) else accent.darker(0.32f),
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("UNIT ${u + 1} · TERM ${u + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                    Text(
                                        "Lessons ${first + 1}–${first + unitLessons.size}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Text("$unitDone/${unitLessons.size}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                if (unitDone == unitLessons.size) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = "Unit complete", tint = Color(0xFFFFD43B), modifier = Modifier.padding(start = 6.dp).size(22.dp))
                                }
                            }
                        }
                    }
                    itemsIndexed(unitLessons, key = { _, l -> l.id }) { i, lesson ->
                        val idx = first + i
                        val completed = progressMap[lesson.id]?.completed == true
                        PathNode(
                            lesson = lesson,
                            number = idx + 1,
                            offset = pathOffsets[idx % pathOffsets.size],
                            completed = completed,
                            current = idx == currentIdx,
                            perfect = progressMap[lesson.id]?.practiceSolved == true,
                            accent = accent,
                            avatarIndex = avatarIndex,
                            onClick = { onOpenLesson(lesson) }
                        )
                    }
                }

                // Must-memorise flashcards built from every lesson's key facts
                val memoriseFacts = lessons.flatMap { l -> l.memoriseList().map { l.title to it } }
                if (memoriseFacts.isNotEmpty()) {
                    item { MemoriseFlashcardDeck(facts = memoriseFacts, accent = accent) }
                }

                // Offline download status for this subject
                item {
                    val offline = lessons.count { it.downloaded }
                    VibrantCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                if (offline == lessons.size && lessons.isNotEmpty()) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$offline of ${lessons.size} lessons saved on this phone", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    when (downloadStatus) {
                                        DownloadStatus.LOADING -> "Downloading…"
                                        DownloadStatus.FAILED -> "Download failed. Check your internet connection."
                                        else -> "Lessons download when you open them. Save them all to study offline."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (downloadStatus == DownloadStatus.LOADING) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            } else if (offline < lessons.size) {
                                TextButton(onClick = onDownloadAll, modifier = Modifier.testTag("download_subject_button")) { Text("Save all") }
                            }
                        }
                    }
                }

                // Past questions with worked solutions (folded to keep the page short)
                if (questions.isNotEmpty()) {
                    item {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { showQuestions = !showQuestions }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Questions with step-by-step solutions (${questions.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(if (showQuestions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    if (showQuestions) {
                        itemsIndexed(questions, key = { _, q -> "q_" + q.id }) { idx, q ->
                            PastQuestionExpandableCard(index = idx + 1, question = q, accent = accent)
                        }
                    }
                }
            }
        }
    }

    // Open the path at the learner's next lesson
    LaunchedEffect(lessons.size > 0) {
        if (currentIdx > 3) {
            val unitIdx = currentIdx / 12
            // 1 summary item + for each earlier unit: header + its lessons
            listState.scrollToItem(1 + unitIdx + currentIdx - 2)
        }
    }
}

/** One lesson on the path: a round button that snakes left/right, with its title underneath. */
@Composable
private fun PathNode(
    lesson: LessonEntity,
    number: Int,
    offset: Int,
    completed: Boolean,
    current: Boolean,
    perfect: Boolean,
    accent: Color,
    avatarIndex: Int,
    onClick: () -> Unit
) {
    val extra = LocalKamerColors.current
    val gold = Color(0xFFF5B301)
    val face = when {
        completed -> if (perfect) gold else accent
        current -> accent
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val iconTint = if (completed || current) Color.White else MaterialTheme.colorScheme.onSurface
    // Only the next lesson pulses (an infinite animation on every node would waste battery)
    val scale = if (current) {
        val pulse = rememberInfiniteTransition(label = "node")
        pulse.animateFloat(1f, 1.07f, infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "s").value
    } else 1f

    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(Modifier.offset(x = offset.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (current) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.inverseSurface)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LearnerAvatar(avatarIndex, size = 18.dp)
                    Text("START", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.inverseOnSurface)
                }
                Spacer(Modifier.height(4.dp))
            }
            Box(
                Modifier
                    .scale(scale)
                    .size(width = 58.dp, height = 54.dp)
                    .clickable(onClick = onClick)
                    .testTag("lesson_card_${lesson.id}"),
                contentAlignment = Alignment.TopCenter
            ) {
                // 3D lip under the round button
                Box(Modifier.size(width = 58.dp, height = 50.dp).align(Alignment.BottomCenter).clip(CircleShape).background(face.darker(0.25f)))
                Box(
                    Modifier
                        .size(width = 58.dp, height = 50.dp)
                        .clip(CircleShape)
                        .background(face)
                        .then(if (current) Modifier.border(3.dp, accent.copy(alpha = 0.35f), CircleShape) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        completed && perfect -> Icon(Icons.Rounded.Star, contentDescription = "Done with a perfect quick check", tint = Color.White, modifier = Modifier.size(26.dp))
                        completed -> Icon(Icons.Rounded.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(26.dp))
                        current -> Icon(Icons.Rounded.PlayArrow, contentDescription = "Start", tint = iconTint, modifier = Modifier.size(28.dp))
                        else -> Text("$number", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = iconTint)
                    }
                }
            }
            Text(
                lesson.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (current) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 170.dp).padding(top = 3.dp)
            )
        }
    }
}

@Composable
fun PastQuestionExpandableCard(
    index: Int,
    question: QuizQuestionEntity,
    accent: Color
) {
    var expanded by remember { mutableStateOf(false) }
    val extra = LocalKamerColors.current

    VibrantCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("question_preview_${question.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "Q$index • ${question.yearLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Hide solution" else "Show step-by-step solution",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = question.questionText,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val opts = question.optionsList()
                    val answerText = opts.getOrElse(question.correctIndex) { "" }
                    Text(
                        text = "Correct Answer: $answerText",
                        style = MaterialTheme.typography.titleSmall,
                        color = extra.emeraldAccent
                    )
                    question.solutionSteps().forEach { step ->
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (question.examinerTip.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = extra.goldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Tip: ${question.examinerTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Splits a fact such as "Kwashiorkor – protein" or "Capital: Yaoundé" into a prompt and an
 * answer so learners can test recall before revealing it.
 */
private fun splitFact(fact: String): Pair<String, String?> {
    val separators = listOf(" = ", " – ", " - ", ": ", " → ")
    for (sep in separators) {
        val i = fact.indexOf(sep)
        if (i in 1 until fact.length - sep.length) {
            return fact.substring(0, i).trim() to fact.substring(i + sep.length).trim()
        }
    }
    return fact to null
}

@Composable
fun MemoriseFlashcardDeck(
    facts: List<Pair<String, String>>,
    accent: Color
) {
    var index by remember(facts) { mutableIntStateOf(0) }
    var revealed by remember(facts) { mutableStateOf(false) }
    val (lessonTitle, fact) = facts[index.coerceIn(0, facts.lastIndex)]
    val (front, back) = splitFact(fact)

    VibrantCard(
        borderColor = accent.copy(alpha = 0.6f),
        onClick = { revealed = !revealed },
        modifier = Modifier.testTag("memorise_flashcard")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Must-Memorise Drill",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${index + 1} / ${facts.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
            Text(
                text = lessonTitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = front,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (back != null) {
                Text(
                    text = if (revealed) back else "Tap to reveal the answer",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (revealed) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (revealed) accent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        index = if (index == 0) facts.lastIndex else index - 1
                        revealed = false
                    }
                ) { Text("Previous") }
                TextButton(
                    onClick = {
                        index = (index + 1) % facts.size
                        revealed = false
                    }
                ) { Text("Next fact") }
            }
        }
    }
}
