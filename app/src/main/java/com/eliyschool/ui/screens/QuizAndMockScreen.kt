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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eliyschool.ui.components.VibrantCard
import com.eliyschool.ui.theme.LocalKamerColors
import com.eliyschool.ui.viewmodel.ActiveQuizState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizAndMockScreen(
    quizState: ActiveQuizState,
    onSelectAnswer: (Int, Int) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onToggleFlag: (Int) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    val extra = LocalKamerColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(quizState.title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onExit, modifier = Modifier.testTag("quiz_exit_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit")
                    }
                },
                actions = {
                    if (quizState.isTimedMock && !quizState.isSubmitted) {
                        val min = quizState.remainingSeconds / 60
                        val sec = quizState.remainingSeconds % 60
                        val urgent = quizState.remainingSeconds < 60
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (urgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "Remaining time",
                                    tint = if (urgent) extra.coralAccent else extra.goldAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "%02d:%02d".format(min, sec),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (urgent) extra.coralAccent else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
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
            if (quizState.questions.isEmpty()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("No questions loaded.", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = onExit) { Text("Back") }
                }
            } else if (!quizState.isSubmitted) {
                ActiveQuestionView(
                    state = quizState,
                    onSelectAnswer = onSelectAnswer,
                    onNavigateQuestion = onNavigateQuestion,
                    onToggleFlag = onToggleFlag,
                    onSubmit = onSubmit
                )
            } else {
                QuizResultsAndSolutionsView(
                    state = quizState,
                    onDone = onExit
                )
            }
        }
    }
}

@Composable
private fun ActiveQuestionView(
    state: ActiveQuizState,
    onSelectAnswer: (Int, Int) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onToggleFlag: (Int) -> Unit,
    onSubmit: () -> Unit
) {
    val extra = LocalKamerColors.current
    val idx = state.currentIndex
    val q = state.questions[idx]
    val picked = state.selectedAnswers[idx]
    val isFlagged = idx in state.flaggedIndices

    Column(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Question Navigator Palette
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(state.questions) { qIdx, _ ->
                val isCurrent = qIdx == idx
                val isAnswered = state.selectedAnswers.containsKey(qIdx)
                val flagged = qIdx in state.flaggedIndices
                val bg = when {
                    isCurrent -> MaterialTheme.colorScheme.primary
                    flagged -> MaterialTheme.colorScheme.tertiaryContainer
                    isAnswered -> MaterialTheme.colorScheme.secondaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                val fg = when {
                    isCurrent -> MaterialTheme.colorScheme.onPrimary
                    flagged -> MaterialTheme.colorScheme.onTertiaryContainer
                    isAnswered -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = CircleShape,
                    color = bg,
                    modifier = Modifier
                        .size(38.dp)
                        .clickable { onNavigateQuestion(qIdx) }
                        .testTag("quiz_nav_dot_$qIdx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${qIdx + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = fg
                        )
                    }
                }
            }
        }

        // Question Card
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                VibrantCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Question ${idx + 1}/${state.questions.size} • ${q.yearLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = { onToggleFlag(idx) },
                                modifier = Modifier.testTag("flag_question_button")
                            ) {
                                Icon(
                                    imageVector = if (isFlagged) Icons.Rounded.Flag else Icons.Outlined.Flag,
                                    contentDescription = "Flag for review",
                                    tint = if (isFlagged) extra.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = q.questionText,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            val options = q.optionsList()
            val letters = listOf("A", "B", "C", "D")
            itemsIndexed(options) { optIdx, optText ->
                val isSelected = picked == optIdx
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else extra.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { onSelectAnswer(idx, optIdx) }
                        .testTag("quiz_option_$optIdx")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letters.getOrElse(optIdx) { "${optIdx + 1}" },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = optText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Bottom Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onNavigateQuestion(idx - 1) },
                enabled = idx > 0,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Prev")
            }

            if (idx < state.questions.lastIndex) {
                Button(
                    onClick = { onNavigateQuestion(idx + 1) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quiz_next_button")
                ) {
                    Text("Next")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            } else {
                Button(
                    onClick = onSubmit,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extra.emeraldAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quiz_submit_button")
                ) {
                    Text("Submit (${state.selectedAnswers.size}/${state.questions.size})", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (idx < state.questions.lastIndex) {
            OutlinedButton(
                onClick = onSubmit,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_finish_early_button")
            ) {
                Text("Finish & Grade Now (${state.selectedAnswers.size}/${state.questions.size} answered)")
            }
        }
    }
}

@Composable
private fun QuizResultsAndSolutionsView(
    state: ActiveQuizState,
    onDone: () -> Unit
) {
    val extra = LocalKamerColors.current
    val total = state.questions.size.coerceAtLeast(1)
    val score = state.score
    val pct = (score * 100) / total

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = extra.goldAccent,
                        modifier = Modifier.size(46.dp)
                    )
                    Text(
                        text = "$score / $total Correct ($pct%)",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = extra.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "+${state.earnedXp} XP Earned!",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = if (pct >= 80) "Outstanding mastery!" else if (pct >= 50) "Good effort! Review the worked steps below." else "Keep practising — read each step-by-step solution below!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            Text(
                text = "Detailed Step-by-Step Solutions",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        itemsIndexed(state.questions) { qIdx, q ->
            val userChoice = state.selectedAnswers[qIdx]
            val isCorrect = userChoice == q.correctIndex
            val opts = q.optionsList()

            VibrantCard(
                borderColor = if (isCorrect) extra.emeraldAccent.copy(alpha = 0.5f) else extra.coralAccent.copy(alpha = 0.5f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Question ${qIdx + 1} • ${q.yearLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isCorrect) extra.emeraldAccent else extra.coralAccent
                        )
                        Icon(
                            imageVector = if (isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                            contentDescription = null,
                            tint = if (isCorrect) extra.emeraldAccent else extra.coralAccent
                        )
                    }

                    Text(
                        text = q.questionText,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "Your Answer: ${userChoice?.let { opts.getOrNull(it) } ?: "Not answered"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCorrect) extra.emeraldAccent else extra.coralAccent
                    )
                    Text(
                        text = "Correct Answer: ${opts.getOrElse(q.correctIndex) { "" }}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = extra.emeraldAccent
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        q.solutionSteps().forEach { step ->
                            Text(text = step, style = MaterialTheme.typography.bodyMedium)
                        }
                        if (q.examinerTip.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = extra.goldAccent, modifier = Modifier.size(16.dp))
                                Text(text = "Tip: ${q.examinerTip}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onDone,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("quiz_done_button")
            ) {
                Text("Back to Studies", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
