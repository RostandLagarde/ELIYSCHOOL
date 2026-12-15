package com.eliyschool.ui.screens

import com.eliyschool.ui.components.CompactTopBar

import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eliyschool.data.local.StudyGroupMessageEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.data.remote.GroupsRepository
import com.eliyschool.data.remote.StudyGroup
import com.eliyschool.ui.components.VibrantCard
import com.eliyschool.ui.viewmodel.GroupsUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StudyGroupActions(
    val onRefresh: () -> Unit,
    val onCreate: (String) -> Unit,
    val onJoin: (String) -> Unit,
    val onOpen: (String) -> Unit,
    val onClose: () -> Unit,
    val onSend: (groupId: String, text: String) -> Unit,
    val onSendChallenge: (groupId: String, subject: SubjectEntity) -> Unit,
    /** Starts a received challenge; returns true when the quiz screen should open. */
    val onTakeChallenge: suspend (groupId: String, json: String) -> Boolean,
    val onOpenQuiz: () -> Unit,
    val onLeave: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onRemoveMember: (groupId: String, userId: Int) -> Unit,
    val onRotateCode: (String) -> Unit,
    val onSetLocked: (groupId: String, locked: Boolean) -> Unit,
    val onDismissError: () -> Unit
)

@Composable
fun StudyGroupScreen(
    state: GroupsUiState,
    subjects: List<SubjectEntity>,
    unread: Map<String, Int> = emptyMap(),
    messagesFor: (String) -> Flow<List<StudyGroupMessageEntity>>,
    actions: StudyGroupActions
) {
    LaunchedEffect(Unit) { actions.onRefresh() }
    val open = state.groups.find { it.id == state.openGroupId }
    if (open != null) {
        androidx.activity.compose.BackHandler { actions.onClose() }
        GroupRoom(open, state, subjects, messagesFor(open.id), actions)
    } else {
        GroupList(state, unread, actions)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupList(state: GroupsUiState, unread: Map<String, Int>, actions: StudyGroupActions) {
    var showCreate by remember { mutableStateOf(false) }
    var showJoin by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CompactTopBar(
                title = { Text("Study Hub") },
                actions = {
                    IconButton(onClick = actions.onRefresh) { Icon(Icons.Rounded.Refresh, contentDescription = "Refresh") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    VibrantCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Private study groups", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                "Only people with your group's secret code can join. Nobody else can see the group or its messages. " +
                                    "The owner can change the code, close the group to new members and remove members.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { showCreate = true }, modifier = Modifier.weight(1f).testTag("create_group_button")) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Create")
                                }
                                OutlinedButton(onClick = { showJoin = true }, modifier = Modifier.weight(1f).testTag("join_group_button")) {
                                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Join with code")
                                }
                            }
                        }
                    }
                }
                state.error?.let { err -> item { ErrorCard(err, actions.onDismissError) } }
                if (state.loading && state.groups.isEmpty()) {
                    item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                }
                if (!state.loading && state.groups.isEmpty() && state.error == null) {
                    item {
                        Text(
                            "You are not in any group yet. Create one for your class or ask a friend for their code.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(state.groups, key = { it.id }) { g ->
                    VibrantCard(onClick = { actions.onOpen(g.id) }, modifier = Modifier.fillMaxWidth().testTag("group_${g.id}")) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)) {
                                Text(g.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${g.members.size} member${if (g.members.size == 1) "" else "s"}" +
                                        (if (g.isOwner) " · you are the owner" else "") +
                                        (if (g.locked) " · closed" else ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val n = unread[g.id] ?: 0
                            if (n > 0) {
                                Text(
                                    "$n new",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier
                                        .background(androidx.compose.ui.graphics.Color(0xFFDC2626), androidx.compose.foundation.shape.RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        TextInputDialog(
            title = "Create a study group",
            label = "Group name (e.g. Form 5 Science)",
            confirm = "Create",
            onConfirm = { actions.onCreate(it); showCreate = false },
            onDismiss = { showCreate = false }
        )
    }
    if (showJoin) {
        TextInputDialog(
            title = "Join a study group",
            label = "Secret code (10 letters/numbers)",
            confirm = "Join",
            onConfirm = { actions.onJoin(it); showJoin = false },
            onDismiss = { showJoin = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupRoom(
    group: StudyGroup,
    state: GroupsUiState,
    subjects: List<SubjectEntity>,
    messagesFlow: Flow<List<StudyGroupMessageEntity>>,
    actions: StudyGroupActions
) {
    val messages by messagesFlow.collectAsState(initial = emptyList())
    var draft by remember { mutableStateOf("") }
    var showInfo by remember { mutableStateOf(false) }
    var showChallenge by remember { mutableStateOf(false) }
    var confirmExit by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Scaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CompactTopBar(
                title = { Text(group.name, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = actions.onClose) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { showChallenge = true }, modifier = Modifier.testTag("send_challenge_button")) {
                        Icon(Icons.Rounded.Quiz, contentDescription = "Send a quiz challenge")
                    }
                    IconButton(onClick = { showInfo = !showInfo }) { Icon(Icons.Rounded.Info, contentDescription = "Group info") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { inner ->
        Column(Modifier.fillMaxSize().padding(inner).imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 680.dp).weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.error?.let { err -> item { ErrorCard(err, actions.onDismissError) } }
                if (showInfo) {
                    item {
                        GroupInfoCard(
                            group = group,
                            myUserId = state.myUserId,
                            onShare = { code ->
                                val text = "Join my ELIYSCHOOL study group \"${group.name}\".\n" +
                                    "Open ELIYSCHOOL → Study Hub → Join with code: ${GroupsRepository.prettyCode(code)}\n" +
                                    "Or tap: eliyschool://join?code=$code"
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                                        "Share invite"
                                    )
                                )
                            },
                            actions = actions,
                            onExit = { confirmExit = true }
                        )
                    }
                }
                items(messages, key = { it.id }) { m ->
                    MessageItem(m, onTakeChallenge = {
                        scope.launch { if (actions.onTakeChallenge(group.id, m.content)) actions.onOpenQuiz() }
                    })
                }
            }
            Row(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 2000) draft = it },
                    placeholder = { Text("Ask a question or share a tip…") },
                    modifier = Modifier.weight(1f).heightIn(max = 140.dp).testTag("group_message_input")
                )
                IconButton(
                    onClick = { actions.onSend(group.id, draft); draft = "" },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.testTag("group_send_button")
                ) { Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send") }
            }
        }
    }

    if (showChallenge) {
        AlertDialog(
            onDismissRequest = { showChallenge = false },
            title = { Text("Send a quiz challenge") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(subjects, key = { it.id }) { s ->
                        TextButton(
                            onClick = { actions.onSendChallenge(group.id, s); showChallenge = false },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(s.name, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showChallenge = false }) { Text("Cancel") } }
        )
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text(if (group.isOwner) "Delete this group?" else "Leave this group?") },
            text = {
                Text(
                    if (group.isOwner) "All messages will be deleted for every member. This cannot be undone."
                    else "You will need a new code from the owner to come back."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmExit = false
                    if (group.isOwner) actions.onDelete(group.id) else actions.onLeave(group.id)
                }) { Text(if (group.isOwner) "Delete" else "Leave") }
            },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun GroupInfoCard(
    group: StudyGroup,
    myUserId: Int,
    onShare: (String) -> Unit,
    actions: StudyGroupActions,
    onExit: () -> Unit
) {
    VibrantCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (group.isOwner && group.inviteCode != null) {
                Text("Secret invite code", style = MaterialTheme.typography.labelLarge)
                Text(
                    GroupsRepository.prettyCode(group.inviteCode),
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("group_invite_code")
                )
                Text(
                    "Give this code only to people you want in the group. Make a new code if it was shared by mistake.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onShare(group.inviteCode) }) { Text("Share invite") }
                    OutlinedButton(onClick = { actions.onRotateCode(group.id) }) { Text("New code") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Closed to new members", style = MaterialTheme.typography.bodyMedium)
                        Text("Nobody can join, even with the code.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = group.locked, onCheckedChange = { actions.onSetLocked(group.id, it) })
                }
            }
            Text("Members (${group.members.size})", style = MaterialTheme.typography.labelLarge)
            group.members.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        m.name + (if (m.role == "owner") " (owner)" else "") + (if (m.userId == myUserId) " · you" else ""),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (group.isOwner && m.role != "owner") {
                        TextButton(onClick = { actions.onRemoveMember(group.id, m.userId) }) { Text("Remove") }
                    }
                }
            }
            TextButton(onClick = onExit) {
                Text(if (group.isOwner) "Delete group" else "Leave group", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun MessageItem(m: StudyGroupMessageEntity, onTakeChallenge: () -> Unit) {
    val mine = m.senderId == "me"
    val time = remember(m.timestamp) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(m.timestamp)) }
    when (m.messageType) {
        "SYSTEM" -> Text(
            "${m.content} · $time",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
        )
        "CHALLENGE" -> {
            val title = remember(m.content) { runCatching { JSONObject(m.content).optString("title") }.getOrDefault("Quiz") }
            val count = remember(m.content) { runCatching { JSONObject(m.content).optJSONArray("questionIds")?.length() ?: 0 }.getOrDefault(0) }
            VibrantCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("${m.senderName} sent a challenge", style = MaterialTheme.typography.titleSmall)
                    }
                    Text("$title · $count questions · $time", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = onTakeChallenge) { Text("Take the challenge") }
                }
            }
        }
        "SCORE" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
            Text("${m.content} · $time", style = MaterialTheme.typography.bodySmall)
        }
        else -> Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (!mine) Text(m.senderName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(m.content, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(2.dp))
                    Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(text: String, onDismiss: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
            TextButton(onClick = onDismiss) { Text("OK") }
        }
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    confirm: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { if (it.length <= 60) value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.testTag("group_dialog_input")
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.trim()) }, enabled = value.isNotBlank()) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
