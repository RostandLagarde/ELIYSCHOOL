package com.eliyschool.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.LessonEntity
import com.eliyschool.data.local.LessonProgressEntity
import com.eliyschool.data.local.QuizQuestionEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.ui.components.VibrantCard
import com.eliyschool.ui.components.subjectIconFor
import com.eliyschool.ui.theme.LocalKamerColors
import com.eliyschool.ui.viewmodel.DownloadStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subject: SubjectEntity,
    lessons: List<LessonEntity>,
    questions: List<QuizQuestionEntity>,
    progressMap: Map<String, LessonProgressEntity>,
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(subject.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("subject_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Subject Hero Card
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = accent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(accent, accent.copy(alpha = 0.78f))
                                    )
                                )
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = subjectIconFor(subject.iconKey),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "$classDisplay • ${subject.examFocus}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    Text(
                                        text = subject.name,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                }
                            }
                            Text(
                                text = subject.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.94f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onStartSubjectQuiz,
                                    enabled = questions.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = accent
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_subject_quiz_button")
                                ) {
                                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Practice Quiz", fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = onStartTimedMock,
                                    enabled = questions.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = androidx.compose.foundation.BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("start_subject_mock_button")
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Timed Mock", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Must-memorise flashcard drill built from every lesson's key facts
                val memoriseFacts = lessons.flatMap { l -> l.memoriseList().map { l.title to it } }
                if (memoriseFacts.isNotEmpty()) {
                    item {
                        MemoriseFlashcardDeck(facts = memoriseFacts, accent = accent)
                    }
                }

                // Offline download status for this subject
                item {
                    val offline = lessons.count { it.downloaded }
                    VibrantCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                if (offline == lessons.size && lessons.isNotEmpty()) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = accent
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$offline of ${lessons.size} lessons saved on this phone",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when (downloadStatus) {
                                        DownloadStatus.LOADING -> "Downloading…"
                                        DownloadStatus.FAILED -> "Download failed. Check your internet connection."
                                        else -> "Lessons download when you open them. Save them all to study offline."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (downloadStatus == DownloadStatus.LOADING) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else if (offline < lessons.size) {
                                TextButton(
                                    onClick = onDownloadAll,
                                    modifier = Modifier.testTag("download_subject_button")
                                ) { Text("Save all") }
                            }
                        }
                    }
                }

                // Lessons List Header
                item {
                    Text(
                        text = "Lessons (${lessons.size})",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                itemsIndexed(lessons, key = { _, l -> l.id }) { idx, lesson ->
                    val completed = progressMap[lesson.id]?.completed == true
                    VibrantCard(
                        onClick = { onOpenLesson(lesson) },
                        borderColor = if (completed) extra.emeraldAccent.copy(alpha = 0.55f) else extra.cardBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lesson_card_${lesson.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (completed) extra.emeraldAccent.copy(alpha = 0.16f)
                                        else accent.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (completed) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = extra.emeraldAccent
                                    )
                                } else {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = accent
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = lesson.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Schedule,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${lesson.durationMinutes} min",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "+${lesson.xpReward} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extra.goldAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Icon(
                                Icons.Rounded.PlayArrow,
                                contentDescription = "Start lesson",
                                tint = accent
                            )
                        }
                    }
                }

                // Past Questions & Worked Solutions Section
                if (questions.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Questions & Step-by-Step Solutions (${questions.size})",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    itemsIndexed(questions, key = { _, q -> q.id }) { idx, q ->
                        PastQuestionExpandableCard(index = idx + 1, question = q, accent = accent)
                    }
                }

                item { Spacer(Modifier.height(20.dp)) }
            }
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
