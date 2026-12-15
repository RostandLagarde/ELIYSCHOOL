package com.eliyschool.ui.screens

import com.eliyschool.ui.components.CompactTopBar

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import com.eliyschool.ui.components.AnswerFeedbackPanel
import com.eliyschool.ui.components.ConfettiBurst
import com.eliyschool.ui.components.JuicyProgressBar
import com.eliyschool.ui.components.LearnerAvatar
import com.eliyschool.ui.components.PushButton
import com.eliyschool.ui.sound.LocalSoundFx
import com.eliyschool.ui.sound.Sfx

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
    avatarIndex: Int = 0,
    onSelectAnswer: (Int, Int) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onToggleFlag: (Int) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    // Practice quizzes run one question at a time with instant feedback, like a game
    if (!quizState.isTimedMock && !quizState.isSubmitted && quizState.questions.isNotEmpty()) {
        PracticeRunner(
            state = quizState,
            onSelectAnswer = onSelectAnswer,
            onNavigateQuestion = onNavigateQuestion,
            onSubmit = onSubmit,
            onExit = onExit
        )
        return
    }
    val extra = LocalKamerColors.current

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CompactTopBar(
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
                    avatarIndex = avatarIndex,
                    onDone = onExit
                )
            }
        }
    }
}

/** Game-style practice: answer, check, instant feedback with sound, combo counter, progress bar. */
@Composable
private fun PracticeRunner(
    state: ActiveQuizState,
    onSelectAnswer: (Int, Int) -> Unit,
    onNavigateQuestion: (Int) -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit
) {
    val extra = LocalKamerColors.current
    val sound = LocalSoundFx.current
    val idx = state.currentIndex
    val q = state.questions[idx]
    val picked = state.selectedAnswers[idx]
    var checked by remember(idx) { mutableStateOf(false) }
    var combo by remember { mutableIntStateOf(0) }
    var bestCombo by remember { mutableIntStateOf(0) }
    val isCorrect = picked == q.correctIndex
    val letters = listOf("A", "B", "C", "D", "E")

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().widthIn(max = 680.dp).align(Alignment.TopCenter)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExit, modifier = Modifier.testTag("quiz_exit_button")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Quit practice", tint = MaterialTheme.colorScheme.onBackground)
                }
                JuicyProgressBar(
                    progress = (idx + if (checked) 1 else 0).toFloat() / state.questions.size,
                    color = extra.emeraldAccent,
                    modifier = Modifier.weight(1f),
                    height = 12.dp
                )
                Row(Modifier.padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Combo", tint = if (combo > 0) Color(0xFFF97316) else MaterialTheme.colorScheme.outline, modifier = Modifier.size(20.dp))
                    Text("$combo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
                }
            }

            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Column {
                    Text(
                        "Question ${idx + 1} of ${state.questions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (combo >= 3) {
                        Text(
                            "$combo in a row! Keep going!",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFEA580C),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(q.questionText, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                } }
                itemsIndexed(q.optionsList()) { optIdx, opt ->
                    val selected = picked == optIdx
                    val showRight = checked && optIdx == q.correctIndex
                    val showWrong = checked && selected && !isCorrect
                    val border = when {
                        showRight -> extra.emeraldAccent
                        showWrong -> extra.coralAccent
                        selected -> MaterialTheme.colorScheme.primary
                        else -> extra.cardBorder
                    }
                    val bg = when {
                        showRight -> MaterialTheme.colorScheme.secondaryContainer
                        showWrong -> MaterialTheme.colorScheme.errorContainer
                        selected -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surface
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(if (selected || showRight) 2.dp else 1.dp, border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !checked) {
                                sound?.play(Sfx.TAP, 0.4f)
                                onSelectAnswer(idx, optIdx)
                            }
                            .testTag("quiz_option_$optIdx")
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).border(1.5.dp, border, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(letters.getOrElse(optIdx) { "${optIdx + 1}" }, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Text(opt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        }
                    }
                }
                item { Spacer(Modifier.height(140.dp)) }
            }

            if (!checked) {
                PushButton(
                    text = "Check",
                    onClick = {
                        checked = true
                        if (isCorrect) {
                            combo += 1
                            bestCombo = maxOf(bestCombo, combo)
                            sound?.play(Sfx.CORRECT)
                        } else {
                            combo = 0
                            sound?.play(Sfx.WRONG)
                        }
                    },
                    enabled = picked != null,
                    color = extra.emeraldAccent,
                    clickSound = false,
                    modifier = Modifier.fillMaxWidth().padding(16.dp).testTag("quiz_check_button")
                )
            }
        }

        val explanation = buildString {
            if (!isCorrect) append("Correct answer: ").append(q.optionsList().getOrElse(q.correctIndex) { "" }).append("\n")
            append(q.solutionSteps().take(3).joinToString("\n"))
            if (q.examinerTip.isNotBlank()) append("\nTip: ").append(q.examinerTip)
        }
        AnswerFeedbackPanel(
            visible = checked,
            correct = isCorrect,
            title = if (isCorrect) listOf("Excellent!", "Correct!", "Great job!", "Spot on!")[idx % 4] else "Not quite",
            detail = explanation.trim(),
            buttonText = if (idx < state.questions.lastIndex) "Continue" else "See results",
            onContinue = {
                if (idx < state.questions.lastIndex) onNavigateQuestion(idx + 1) else onSubmit()
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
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
    avatarIndex: Int,
    onDone: () -> Unit
) {
    val extra = LocalKamerColors.current
    val sound = LocalSoundFx.current
    val total = state.questions.size.coerceAtLeast(1)
    val score = state.score
    val pct = (score * 100) / total
    val passed = pct >= 50
    // Victory and applause for a pass, a gentle "try again" tune otherwise
    LaunchedEffect(Unit) {
        if (passed) {
            sound?.play(Sfx.VICTORY)
            kotlinx.coroutines.delay(400)
            sound?.play(Sfx.APPLAUSE, 0.7f)
        } else {
            sound?.play(Sfx.DEFEAT)
        }
    }
    Box(Modifier.fillMaxSize()) {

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
                    LearnerAvatar(avatarIndex = avatarIndex, size = 64.dp, ring = if (passed) extra.goldAccent else MaterialTheme.colorScheme.outline)
                    Text(
                        text = when {
                            pct == 100 -> "Perfect score!"
                            pct >= 80 -> "Outstanding!"
                            passed -> "Well done!"
                            else -> "Keep practising!"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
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
    if (passed) ConfettiBurst(trigger = 1)
    }
}
