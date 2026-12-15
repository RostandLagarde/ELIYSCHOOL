package com.eliyschool.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.eliyschool.data.local.LessonEntity
import com.eliyschool.data.local.LessonProgressEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.data.preferences.LearnerProfile
import com.eliyschool.ui.theme.LocalKamerColors
import java.text.Normalizer

private fun fold(s: String): String =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()

/** Searches subjects and lesson titles of the learner's class. */
@Composable
fun SearchScreen(
    profile: LearnerProfile,
    subjects: List<SubjectEntity>,
    allLessons: List<LessonEntity>,
    progressMap: Map<String, LessonProgressEntity>,
    onBack: () -> Unit,
    onOpenSubject: (SubjectEntity) -> Unit,
    onOpenLesson: (LessonEntity) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val extra = LocalKamerColors.current

    val subjectById = remember(subjects) { subjects.associateBy { it.id } }
    val classLessons = remember(allLessons, subjectById) { allLessons.filter { it.subjectId in subjectById } }
    val q = fold(query.trim())
    val subjectHits = remember(q, subjects) { if (q.length < 2) emptyList() else subjects.filter { fold(it.name).contains(q) || fold(it.description).contains(q) } }
    val lessonHits = remember(q, classLessons) {
        if (q.length < 2) emptyList() else classLessons.filter { fold(it.title).contains(q) }.sortedBy { it.orderIndex }.take(60)
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground) }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search ${profile.classLevel.displayName} subjects and lessons") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Clear") }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .testTag("search_input")
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 680.dp).fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (q.length < 2) {
                    item {
                        Text(
                            "Type at least 2 letters, for example \"fraction\", \"photosynthesis\" or \"verb\".",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                } else if (subjectHits.isEmpty() && lessonHits.isEmpty()) {
                    item {
                        Text("No match for \"$query\" in ${profile.classLevel.displayName}.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(8.dp))
                    }
                }
                if (subjectHits.isNotEmpty()) {
                    item { SectionLabel("Subjects") }
                    items(subjectHits, key = { "s_" + it.id }) { s ->
                        ResultRow(onClick = { onOpenSubject(s) }) {
                            SubjectIcon(s, 32)
                            Text(s.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).padding(start = 10.dp))
                        }
                    }
                }
                if (lessonHits.isNotEmpty()) {
                    item { SectionLabel("Lessons (${lessonHits.size})") }
                    items(lessonHits, key = { "l_" + it.id }) { l ->
                        val s = subjectById[l.subjectId]
                        ResultRow(onClick = { onOpenLesson(l) }) {
                            if (s != null) SubjectIcon(s, 32)
                            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(l.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text("${s?.name ?: ""} · Lesson ${l.orderIndex}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                            }
                            if (progressMap[l.id]?.completed == true) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Done", tint = extra.emeraldAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
    )
}

@Composable
private fun ResultRow(onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.Transparent, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}
