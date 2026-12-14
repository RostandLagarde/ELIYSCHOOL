package com.eliyschool.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eliyschool.R
import com.eliyschool.data.local.StudyGroupMessageEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.data.preferences.LearnerProfile
import com.eliyschool.p2p.CollaborativeQuizPayload
import com.eliyschool.p2p.ConnectionState
import com.eliyschool.p2p.P2pRole
import com.eliyschool.p2p.P2pUiState
import com.eliyschool.ui.components.VibrantCard
import com.eliyschool.ui.theme.LocalKamerColors

@Composable
fun StudyGroupScreen(
    profile: LearnerProfile,
    p2pState: P2pUiState,
    subjects: List<SubjectEntity>,
    roomMessages: List<StudyGroupMessageEntity>,
    onRefreshIpv4: () -> Unit,
    onProbePublicIpv4: () -> Unit,
    onGenerateCode: () -> String,
    onStartHost: (roomCode: String, port: Int) -> Unit,
    onConnectFriend: (hostIp: String, port: Int, roomCode: String) -> Unit,
    onDisconnect: () -> Unit,
    onSendChat: (roomCode: String, text: String) -> Unit,
    onLaunchCollabQuiz: (roomCode: String, subject: SubjectEntity) -> Unit,
    onSubmitCollabQuizScore: (roomCode: String, score: Int, total: Int) -> Unit,
    onDismissCollabQuiz: () -> Unit,
    buildShareText: () -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val extra = LocalKamerColors.current

    var selectedTabHost by remember { mutableStateOf(true) }
    var hostRoomCode by remember { mutableStateOf(p2pState.roomCode.ifBlank { onGenerateCode() }) }
    var hostPortText by remember { mutableStateOf(p2pState.hostPort.toString()) }

    var joinIpText by remember { mutableStateOf(p2pState.prefillHostIp) }
    var joinPortText by remember { mutableStateOf(p2pState.prefillPort) }
    var joinCodeText by remember { mutableStateOf(p2pState.prefillRoomCode) }

    LaunchedEffect(p2pState.prefillHostIp, p2pState.prefillRoomCode) {
        if (p2pState.prefillHostIp.isNotBlank() || p2pState.prefillRoomCode.isNotBlank()) {
            selectedTabHost = false
            if (p2pState.prefillHostIp.isNotBlank()) joinIpText = p2pState.prefillHostIp
            if (p2pState.prefillPort.isNotBlank()) joinPortText = p2pState.prefillPort
            if (p2pState.prefillRoomCode.isNotBlank()) joinCodeText = p2pState.prefillRoomCode
        }
    }

    var chatInput by remember { mutableStateOf("") }
    var showNetworkGuide by remember { mutableStateOf(false) }
    var showCollabSubjectPicker by remember { mutableStateOf(false) }

    val activeRoomCode = if (p2pState.roomCode.isNotBlank()) p2pState.roomCode else hostRoomCode
    val isLiveSession = p2pState.connectionState == ConnectionState.LISTENING ||
        p2pState.connectionState == ConnectionState.CONNECTED_ENCRYPTED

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
            // Encrypted P2P Hero Header
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, extra.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_p2p_study_group_1797250176649),
                            contentDescription = "Encrypted IPv4 Peer-to-Peer Study Hub",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xEE0F1221), Color(0xAA16223C))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = extra.emeraldAccent.copy(alpha = 0.24f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = extra.emeraldAccent, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "AES-256-GCM + Ephemeral ECDH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = "Encrypted IPv4 Study Hub",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Direct peer-to-peer chat & live collaborative quizzes over 4G/5G/Wi-Fi. Zero cloud database.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE5E2DA)
                            )
                        }
                    }
                }
            }

            // Live Security & Status Banner
            item {
                val statusColor = when (p2pState.connectionState) {
                    ConnectionState.CONNECTED_ENCRYPTED -> extra.emeraldAccent
                    ConnectionState.LISTENING, ConnectionState.CONNECTING -> extra.cobaltAccent
                    ConnectionState.ERROR -> extra.coralAccent
                    ConnectionState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                VibrantCard(
                    borderColor = statusColor.copy(alpha = 0.55f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = statusColor
                                )
                                Text(
                                    text = p2pState.statusBanner,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (p2pState.role != P2pRole.NONE) {
                                OutlinedButton(
                                    onClick = onDisconnect,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("p2p_disconnect_button")
                                ) {
                                    Text("Stop", color = extra.coralAccent)
                                }
                            }
                        }

                        if (p2pState.connectedPeers.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(p2pState.connectedPeers) { peer ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.VerifiedUser,
                                                contentDescription = null,
                                                tint = extra.emeraldAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "${peer.name} (${peer.classLevel})",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Key #${peer.fingerprint}" + (peer.quizScore?.let { " • Quiz: $it/${peer.quizTotal}" } ?: ""),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Active Collaborative Quiz Card (if running)
            val collabQuiz = p2pState.activeCollabQuiz
            if (collabQuiz != null) {
                item {
                    CollaborativeQuizCard(
                        quiz = collabQuiz,
                        onSubmitScore = { sc, tot ->
                            onSubmitCollabQuizScore(activeRoomCode, sc, tot)
                        },
                        onClose = onDismissCollabQuiz
                    )
                }
            }

            // Host vs Join Mode Switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = selectedTabHost,
                        onClick = { selectedTabHost = true },
                        label = { Text("Host Study Room") },
                        leadingIcon = { Icon(Icons.Rounded.CellTower, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_host_room")
                    )
                    FilterChip(
                        selected = !selectedTabHost,
                        onClick = { selectedTabHost = false },
                        label = { Text("Join Friend") },
                        leadingIcon = { Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_join_room")
                    )
                }
            }

            // Host or Join Panel
            if (selectedTabHost) {
                item {
                    VibrantCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Your IPv4 & Secret Code", style = MaterialTheme.typography.titleLarge)
                                IconButton(onClick = onRefreshIpv4) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh IPv4 addresses")
                                }
                            }

                            // Detected IPv4 Interfaces
                            if (p2pState.localIpv4List.isEmpty()) {
                                Text(
                                    text = "No active 4G/5G or Wi-Fi IPv4 detected right now. Enable mobile data or Wi-Fi to host.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                p2pState.localIpv4List.forEach { info ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { clipboard.setText(AnnotatedString(info.address)) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(info.interfaceLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                Text(info.address, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            }
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy IPv4", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            // Optional STUN Public IPv4 Lookup
                            OutlinedButton(
                                onClick = onProbePublicIpv4,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("probe_stun_button")
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = p2pState.publicIpv4?.let { "Public IPv4: $it (Tap to Re-Check)" }
                                        ?: "Detect Public IPv4 (for 2 Locations)"
                                )
                            }
                            if (p2pState.stunStatusNote.isNotBlank()) {
                                Text(
                                    text = p2pState.stunStatusNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = hostRoomCode,
                                    onValueChange = { hostRoomCode = it.uppercase().take(10) },
                                    label = { Text("Secret Code") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("host_code_input")
                                )
                                OutlinedTextField(
                                    value = hostPortText,
                                    onValueChange = { hostPortText = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = { Text("IPv4 Port") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("host_port_input")
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val port = hostPortText.toIntOrNull() ?: 45454
                                        onStartHost(hostRoomCode, port)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("start_host_button")
                                ) {
                                    Text("Start Room", fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        val shareBody = buildShareText()
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Join my ELIYSCHOOL Study Room")
                                            putExtra(Intent.EXTRA_TEXT, shareBody)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Invite Friend via App Link"))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("invite_friend_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Invite Friend")
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    VibrantCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Connect to Friend's IPv4 Room", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "Ask your friend to share their IPv4, port, and secret room code (or open their invite link).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = joinIpText,
                                onValueChange = { joinIpText = it },
                                label = { Text("Friend's IPv4 Address") },
                                placeholder = { Text("e.g. 192.168.43.1 or public IPv4") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_ip_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = joinCodeText,
                                    onValueChange = { joinCodeText = it.uppercase().take(10) },
                                    label = { Text("Shared Secret Code") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .testTag("join_code_input")
                                )
                                OutlinedTextField(
                                    value = joinPortText,
                                    onValueChange = { joinPortText = it.filter { ch -> ch.isDigit() }.take(5) },
                                    label = { Text("Port") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("join_port_input")
                                )
                            }
                            Button(
                                onClick = {
                                    val port = joinPortText.toIntOrNull() ?: 45454
                                    onConnectFriend(joinIpText, port, joinCodeText)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = extra.emeraldAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("connect_friend_button")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Connect Encrypted", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 4G/5G & Two-Location IPv4 Guide
            item {
                VibrantCard(
                    onClick = { showNetworkGuide = !showNetworkGuide }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "4G/5G & Global IPv4 P2P Guide",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showNetworkGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null
                            )
                        }
                        AnimatedVisibility(visible = showNetworkGuide) {
                            Text(
                                text = "• Encryption: Every room derives an HMAC-SHA256 handshake key from your shared secret code and negotiates an ephemeral ECDH P-256 session key for AES-256-GCM encryption—intruders without the code are rejected.\n" +
                                    "• Same Wi-Fi / Hotspot: Use the local IPv4 shown above directly.\n" +
                                    "• Two Locations over 4G/5G: Tap 'Detect Public IPv4'. Note that some mobile carriers use Carrier-Grade NAT (CGNAT) that blocks inbound ports; in that case, have the friend on a reachable Wi-Fi router (with port 45454 forwarded) or direct IPv4 act as Host.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Collaborative Quiz Launcher (works with connected peers or solo room test!)
            item {
                VibrantCard(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    borderColor = extra.goldAccent.copy(alpha = 0.45f)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, tint = extra.goldAccent)
                                Text(
                                    text = "Collaborative Quiz Duel",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = if (isLiveSession) "Encrypted Live" else "Room Ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Button(
                            onClick = { showCollabSubjectPicker = !showCollabSubjectPicker },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extra.goldAccent,
                                contentColor = Color(0xFF1A1402)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("launch_collab_quiz_toggle")
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Pick ${profile.classLevel.shortName} Subject for Group Quiz",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        AnimatedVisibility(visible = showCollabSubjectPicker) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(subjects, key = { it.id }) { subj ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            showCollabSubjectPicker = false
                                            onLaunchCollabQuiz(activeRoomCode, subj)
                                        },
                                        label = { Text(subj.name) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Encrypted Study Group Messages
            item {
                Text(
                    text = "Room Log ($activeRoomCode)",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (roomMessages.isEmpty()) {
                item {
                    VibrantCard {
                        Text(
                            text = "No messages in room $activeRoomCode yet. Start hosting or connect to a friend to discuss lessons and challenge each other!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(roomMessages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == profile.peerId
                    val isSystem = msg.messageType == "SYSTEM"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            isSystem -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            isMine -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(1.dp, extra.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isMine) "${msg.senderName} (You)" else msg.senderName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSystem) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (msg.isEncryptedVerified) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = "AES-256-GCM verified",
                                        tint = extra.emeraldAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Chat Composer
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text("Discuss a formula or question...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("p2p_chat_input")
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    onSendChat(activeRoomCode, chatInput)
                                    chatInput = ""
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("p2p_send_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send encrypted message",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun CollaborativeQuizCard(
    quiz: CollaborativeQuizPayload,
    onSubmitScore: (score: Int, total: Int) -> Unit,
    onClose: () -> Unit
) {
    var qIndex by remember(quiz.quizId) { mutableIntStateOf(0) }
    var answers by remember(quiz.quizId) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var submitted by remember(quiz.quizId) { mutableStateOf(false) }
    val extra = LocalKamerColors.current

    VibrantCard(
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        borderColor = MaterialTheme.colorScheme.primary
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${quiz.title} (by ${quiz.hostName})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close collaborative quiz")
                }
            }

            if (!submitted && quiz.questions.isNotEmpty()) {
                val item = quiz.questions[qIndex]
                Text(
                    text = "Q${qIndex + 1}/${quiz.questions.size}: ${item.questionText}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                item.options.forEachIndexed { idx, opt ->
                    val picked = answers[qIndex] == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { answers = answers + (qIndex to idx) }
                    ) {
                        Text(
                            text = opt,
                            color = if (picked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (qIndex < quiz.questions.lastIndex) {
                        Button(
                            onClick = { qIndex++ },
                            modifier = Modifier.weight(1f)
                        ) { Text("Next Question") }
                    } else {
                        Button(
                            onClick = {
                                val score = quiz.questions.indices.count { i -> answers[i] == quiz.questions[i].correctIndex }
                                submitted = true
                                onSubmitScore(score, quiz.questions.size)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = extra.emeraldAccent, contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) { Text("Submit & Share Score") }
                    }
                }
            } else {
                val score = quiz.questions.indices.count { i -> answers[i] == quiz.questions[i].correctIndex }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = extra.emeraldAccent)
                    Text(
                        text = "Score Sent Encrypted: $score / ${quiz.questions.size}!",
                        style = MaterialTheme.typography.titleMedium,
                        color = extra.emeraldAccent
                    )
                }
            }
        }
    }
}
