package com.eliyschool.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eliyschool.R
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.QuizQuestionEntity
import com.eliyschool.ui.components.VibrantCard
import com.eliyschool.ui.theme.LocalKamerColors

enum class ExamBoardFilter(val label: String, val boardKey: String?) {
    ALL("All Past Papers", null),
    FSLC("FSLC (Class 6)", "FSLC"),
    GCE_O("GCE O-Level", "GCE_O_LEVEL"),
    GCE_A("GCE A-Level", "GCE_A_LEVEL")
}

@Composable
fun ExamPrepHubScreen(
    currentClassLevel: ClassLevel,
    examQuestions: List<QuizQuestionEntity>,
    onStartTimedMock: (title: String, board: ExamBoardFilter, durationMin: Int, questions: List<QuizQuestionEntity>) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultBoard = when (currentClassLevel) {
        ClassLevel.CLASS_1, ClassLevel.CLASS_2, ClassLevel.CLASS_3,
        ClassLevel.CLASS_4, ClassLevel.CLASS_5, ClassLevel.CLASS_6 -> ExamBoardFilter.FSLC
        ClassLevel.FORM_1, ClassLevel.FORM_2, ClassLevel.FORM_3,
        ClassLevel.FORM_4, ClassLevel.FORM_5 -> ExamBoardFilter.GCE_O
        ClassLevel.LOWER_SIXTH, ClassLevel.UPPER_SIXTH -> ExamBoardFilter.GCE_A
    }

    var selectedBoard by remember { mutableStateOf(defaultBoard) }
    var selectedMinutes by remember { mutableIntStateOf(15) }
    val extra = LocalKamerColors.current

    val filtered = remember(examQuestions, selectedBoard) {
        if (selectedBoard.boardKey == null) examQuestions
        else examQuestions.filter { it.examBoard == selectedBoard.boardKey }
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
            // Exam Hero Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, extra.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_exam_trophy_1797250176853),
                            contentDescription = "FSLC and GCE Exam Preparation",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(172.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(172.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xEE0F1221), Color(0x99161D3B))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "FSLC • GCE O-Level • GCE A-Level",
                                style = MaterialTheme.typography.labelLarge,
                                color = extra.goldAccent
                            )
                            Text(
                                text = "Exam Vault & Timed Mocks",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Past paper questions with full step-by-step solutions—100% offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFE5E2DA)
                            )
                        }
                    }
                }
            }

            // Board Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ExamBoardFilter.entries) { board ->
                        val active = board == selectedBoard
                        FilterChip(
                            selected = active,
                            onClick = { selectedBoard = board },
                            label = { Text(board.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("exam_board_${board.name}")
                        )
                    }
                }
            }

            // Timed Mock Launcher Card
            item {
                VibrantCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    borderColor = extra.emeraldAccent.copy(alpha = 0.45f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = extra.emeraldAccent)
                            Text(
                                text = "Launch Timed Mock Exam",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Text(
                            text = "Test yourself under real exam pressure with auto-submit, question flagging, and full worked solutions at the end.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 15, 30).forEach { mins ->
                                FilterChip(
                                    selected = selectedMinutes == mins,
                                    onClick = { selectedMinutes = mins },
                                    label = { Text("$mins min") }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val pool = filtered.ifEmpty { examQuestions }.shuffled().take(10)
                                onStartTimedMock(
                                    "${selectedBoard.label} Mock",
                                    selectedBoard,
                                    selectedMinutes,
                                    pool
                                )
                            },
                            enabled = filtered.isNotEmpty() || examQuestions.isNotEmpty(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extra.emeraldAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("launch_timed_mock_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Start ${selectedMinutes}-Min ${selectedBoard.label} Mock (${filtered.size} Qs)",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Past Paper Browser
            item {
                Text(
                    text = "Past Questions & Step-by-Step Solutions (${filtered.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            itemsIndexed(filtered, key = { _, q -> q.id }) { idx, q ->
                val accent = when (q.examBoard) {
                    "FSLC" -> extra.amberAccentCompat()
                    "GCE_O_LEVEL" -> extra.cobaltAccent
                    else -> extra.violetAccent
                }
                PastQuestionExpandableCard(index = idx + 1, question = q, accent = accent)
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun com.eliyschool.ui.theme.KamerExtraColors.amberAccentCompat(): Color = this.goldAccent
