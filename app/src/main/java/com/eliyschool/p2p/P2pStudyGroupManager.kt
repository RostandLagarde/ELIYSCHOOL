package com.eliyschool.p2p

import android.net.Uri
import com.eliyschool.data.local.QuizQuestionEntity
import com.eliyschool.data.local.StudyGroupMessageEntity
import com.eliyschool.data.repository.CurriculumRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList

enum class P2pRole { NONE, HOST, GUEST }

enum class ConnectionState { IDLE, LISTENING, CONNECTING, CONNECTED_ENCRYPTED, ERROR }

data class ConnectedPeerInfo(
    val peerId: String,
    val name: String,
    val classLevel: String,
    val remoteIp: String,
    val fingerprint: String,
    val quizScore: Int? = null,
    val quizTotal: Int? = null
)

data class CollaborativeQuizPayload(
    val quizId: String,
    val title: String,
    val subjectName: String,
    val hostName: String,
    val questions: List<CollabQuizItem>
)

data class CollabQuizItem(
    val id: String,
    val questionText: String,
    val options: List<String>,
    val correctIndex: Int,
    val solutionSummary: String
)

data class P2pUiState(
    val role: P2pRole = P2pRole.NONE,
    val connectionState: ConnectionState = ConnectionState.IDLE,
    val roomCode: String = "",
    val hostPort: Int = DEFAULT_PORT,
    val localIpv4List: List<LocalIpv4Info> = emptyList(),
    val publicIpv4: String? = null,
    val stunStatusNote: String = "",
    val connectedPeers: List<ConnectedPeerInfo> = emptyList(),
    val statusBanner: String = "Offline ready. Start or join an encrypted IPv4 room anytime.",
    val activeCollabQuiz: CollaborativeQuizPayload? = null,
    val prefillHostIp: String = "",
    val prefillPort: String = DEFAULT_PORT.toString(),
    val prefillRoomCode: String = ""
) {
    companion object {
        const val DEFAULT_PORT = 45454
    }
}

class P2pStudyGroupManager(
    private val repository: CurriculumRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(P2pUiState())
    val state: StateFlow<P2pUiState> = _state.asStateFlow()

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val activeSessions = CopyOnWriteArrayList<PeerSession>()

    private inner class PeerSession(
        val socket: Socket,
        val writer: BufferedWriter,
        val crypto: PeerCryptoEngine,
        var peerInfo: ConnectedPeerInfo
    ) {
        @Synchronized
        fun sendEncrypted(jsonPayload: String): Boolean {
            return try {
                val frame = crypto.encryptFrame(jsonPayload)
                writer.write(frame)
                writer.newLine()
                writer.flush()
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun refreshLocalNetworkInfo() {
        val addrs = Ipv4NetworkDiscovery.getLocalIpv4Addresses()
        _state.update { it.copy(localIpv4List = addrs) }
    }

    fun probePublicIpv4() {
        val port = _state.value.hostPort
        _state.update { it.copy(stunStatusNote = "Probing public IPv4 via STUN...") }
        scope.launch {
            val res = Ipv4NetworkDiscovery.discoverPublicIpv4ViaStun(port)
            _state.update {
                it.copy(
                    publicIpv4 = res.publicIp,
                    stunStatusNote = res.note
                )
            }
        }
    }

    fun applyDeepLink(uri: Uri) {
        val host = uri.getQueryParameter("host") ?: ""
        val port = uri.getQueryParameter("port") ?: P2pUiState.DEFAULT_PORT.toString()
        val code = uri.getQueryParameter("code") ?: ""
        if (host.isNotBlank() || code.isNotBlank()) {
            _state.update {
                it.copy(
                    prefillHostIp = host,
                    prefillPort = port,
                    prefillRoomCode = code.uppercase(),
                    statusBanner = "Invite loaded! Verify your name and tap Connect."
                )
            }
        }
    }

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    fun startHostingRoom(
        roomCode: String,
        port: Int,
        localPeerId: String,
        localName: String,
        localClassLevel: String
    ) {
        stopAll()
        val cleanCode = roomCode.trim().uppercase()
        if (cleanCode.length < 4) {
            _state.update {
                it.copy(
                    connectionState = ConnectionState.ERROR,
                    statusBanner = "Room code must be at least 4 characters for strong key derivation."
                )
            }
            return
        }

        refreshLocalNetworkInfo()
        _state.update {
            it.copy(
                role = P2pRole.HOST,
                connectionState = ConnectionState.LISTENING,
                roomCode = cleanCode,
                hostPort = port,
                connectedPeers = emptyList(),
                statusBanner = "Listening on IPv4 port $port (AES-256-GCM + ECDH ready). Share your IPv4 & code!"
            )
        }

        acceptJob = scope.launch {
            try {
                val bindAddr = InetAddress.getByName("0.0.0.0")
                val srv = ServerSocket(port, 8, bindAddr)
                serverSocket = srv

                repository.saveStudyGroupMessage(
                    StudyGroupMessageEntity(
                        roomCode = cleanCode,
                        senderName = "Security Engine",
                        senderId = "SYSTEM",
                        content = "Encrypted IPv4 Room $cleanCode opened on port $port. Waiting for friends...",
                        messageType = "SYSTEM",
                        isEncryptedVerified = true
                    )
                )

                while (isActive && !srv.isClosed) {
                    val client = srv.accept()
                    launch {
                        handleSocketHandshakeAndLoop(
                            socket = client,
                            roomCode = cleanCode,
                            localPeerId = localPeerId,
                            localName = localName,
                            localClassLevel = localClassLevel,
                            isHost = true
                        )
                    }
                }
            } catch (e: Exception) {
                if (isActive && _state.value.role == P2pRole.HOST) {
                    _state.update {
                        it.copy(
                            connectionState = ConnectionState.ERROR,
                            statusBanner = "Host socket closed: ${e.localizedMessage ?: "Port unavailable"}"
                        )
                    }
                }
            }
        }
    }

    fun connectToHost(
        hostIp: String,
        port: Int,
        roomCode: String,
        localPeerId: String,
        localName: String,
        localClassLevel: String
    ) {
        stopAll()
        val cleanIp = hostIp.trim()
        val cleanCode = roomCode.trim().uppercase()
        if (cleanIp.isEmpty() || cleanCode.length < 4) {
            _state.update {
                it.copy(
                    connectionState = ConnectionState.ERROR,
                    statusBanner = "Enter your friend's IPv4 address and shared room code."
                )
            }
            return
        }

        _state.update {
            it.copy(
                role = P2pRole.GUEST,
                connectionState = ConnectionState.CONNECTING,
                roomCode = cleanCode,
                hostPort = port,
                connectedPeers = emptyList(),
                statusBanner = "Connecting over IPv4 to $cleanIp:$port..."
            )
        }

        acceptJob = scope.launch {
            try {
                // Force IPv4 resolution if hostname/IP is provided
                val targetAddr = InetAddress.getAllByName(cleanIp)
                    .firstOrNull { it is Inet4Address }
                    ?: InetAddress.getByName(cleanIp)

                val socket = Socket()
                socket.connect(InetSocketAddress(targetAddr, port), 8000)
                handleSocketHandshakeAndLoop(
                    socket = socket,
                    roomCode = cleanCode,
                    localPeerId = localPeerId,
                    localName = localName,
                    localClassLevel = localClassLevel,
                    isHost = false
                )
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        connectionState = ConnectionState.ERROR,
                        statusBanner = "Could not reach $cleanIp:$port (${e.localizedMessage ?: "Timeout / carrier NAT"}). " +
                            "On 4G/5G CGNAT, have the peer on Wi-Fi/Hotspot or reachable IPv4 act as Host."
                    )
                }
            }
        }
    }

    private suspend fun handleSocketHandshakeAndLoop(
        socket: Socket,
        roomCode: String,
        localPeerId: String,
        localName: String,
        localClassLevel: String,
        isHost: Boolean
    ) {
        val remoteIp = socket.inetAddress?.hostAddress ?: "IPv4"
        var session: PeerSession? = null
        try {
            socket.soTimeout = 0
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
            val crypto = PeerCryptoEngine(roomCode)

            // Send authenticated ECDH HELLO
            val helloJson = JSONObject().apply {
                put("type", "HELLO")
                put("peerId", localPeerId)
                put("name", localName)
                put("classLevel", localClassLevel)
                put("pubKey", crypto.localPublicKeyBase64())
                put("hmac", crypto.signHandshake(localPeerId))
            }.toString()
            writer.write(helloJson)
            writer.newLine()
            writer.flush()

            // Wait for peer HELLO
            val helloLine = reader.readLine() ?: throw IllegalStateException("Peer disconnected during handshake")
            val helloObj = JSONObject(helloLine)
            if (helloObj.optString("type") != "HELLO") {
                throw IllegalStateException("Unexpected handshake message")
            }

            val remotePeerId = helloObj.getString("peerId")
            val remoteName = helloObj.optString("name", "Scholar")
            val remoteClass = helloObj.optString("classLevel", "")
            val remotePubKey = helloObj.getString("pubKey")
            val remoteHmac = helloObj.getString("hmac")

            val verified = crypto.verifyAndEstablishSession(
                remotePeerId = remotePeerId,
                localPeerId = localPeerId,
                remotePubKeyBase64 = remotePubKey,
                remoteHmacBase64 = remoteHmac
            )
            if (!verified) {
                repository.saveStudyGroupMessage(
                    StudyGroupMessageEntity(
                        roomCode = roomCode,
                        senderName = "Security Engine",
                        senderId = "SYSTEM",
                        content = "Blocked unauthenticated connection from $remoteIp (wrong room code or tampered key).",
                        messageType = "SYSTEM",
                        isEncryptedVerified = false
                    )
                )
                socket.close()
                if (!isHost) {
                    _state.update {
                        it.copy(
                            connectionState = ConnectionState.ERROR,
                            statusBanner = "Handshake rejected: Room code mismatch or untrusted key."
                        )
                    }
                }
                return
            }

            val info = ConnectedPeerInfo(
                peerId = remotePeerId,
                name = remoteName,
                classLevel = remoteClass,
                remoteIp = remoteIp,
                fingerprint = crypto.safetyFingerprint
            )
            session = PeerSession(socket, writer, crypto, info)
            activeSessions.add(session)
            syncPeersState()
            repository.unlockStudyGroupBadge()

            repository.saveStudyGroupMessage(
                StudyGroupMessageEntity(
                    roomCode = roomCode,
                    senderName = "Security Engine",
                    senderId = "SYSTEM",
                    content = "$remoteName ($remoteIp) joined via AES-256-GCM • Key ID #${crypto.safetyFingerprint}",
                    messageType = "SYSTEM",
                    isEncryptedVerified = true
                )
            )

            while (!socket.isClosed) {
                val frame = reader.readLine() ?: break
                val decrypted = crypto.decryptFrame(frame)
                if (decrypted == null) {
                    repository.saveStudyGroupMessage(
                        StudyGroupMessageEntity(
                            roomCode = roomCode,
                            senderName = "Security Engine",
                            senderId = "SYSTEM",
                            content = "Dropped a tampered or replayed packet from $remoteName.",
                            messageType = "SYSTEM",
                            isEncryptedVerified = false
                        )
                    )
                    continue
                }
                handleDecryptedPayload(roomCode, decrypted, session)
                // If we are host and have other peers, relay encrypted message to them too
                if (isHost && activeSessions.size > 1) {
                    activeSessions.filter { it !== session }.forEach { other ->
                        other.sendEncrypted(decrypted)
                    }
                }
            }
        } catch (_: Exception) {
            // Peer closed or errored
        } finally {
            session?.let { s ->
                activeSessions.remove(s)
                syncPeersState()
                scope.launch {
                    repository.saveStudyGroupMessage(
                        StudyGroupMessageEntity(
                            roomCode = roomCode,
                            senderName = "Security Engine",
                            senderId = "SYSTEM",
                            content = "${s.peerInfo.name} left the study session.",
                            messageType = "SYSTEM",
                            isEncryptedVerified = true
                        )
                    )
                }
            }
            runCatching { socket.close() }
        }
    }

    private suspend fun handleDecryptedPayload(
        roomCode: String,
        jsonStr: String,
        fromSession: PeerSession
    ) {
        val obj = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return
        when (obj.optString("type")) {
            "CHAT", "LESSON_SHARE" -> {
                repository.saveStudyGroupMessage(
                    StudyGroupMessageEntity(
                        roomCode = roomCode,
                        senderName = obj.optString("senderName", fromSession.peerInfo.name),
                        senderId = obj.optString("senderId", fromSession.peerInfo.peerId),
                        content = obj.optString("body", ""),
                        messageType = obj.optString("type"),
                        isEncryptedVerified = true
                    )
                )
            }
            "QUIZ_CHALLENGE" -> {
                val arr = obj.optJSONArray("questions") ?: return
                val items = mutableListOf<CollabQuizItem>()
                for (i in 0 until arr.length()) {
                    val qObj = arr.getJSONObject(i)
                    val optsArr = qObj.getJSONArray("options")
                    val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
                    items.add(
                        CollabQuizItem(
                            id = qObj.getString("id"),
                            questionText = qObj.getString("questionText"),
                            options = opts,
                            correctIndex = qObj.getInt("correctIndex"),
                            solutionSummary = qObj.optString("solutionSummary", "")
                        )
                    )
                }
                val quizPayload = CollaborativeQuizPayload(
                    quizId = obj.optString("quizId"),
                    title = obj.optString("title"),
                    subjectName = obj.optString("subjectName"),
                    hostName = obj.optString("senderName", fromSession.peerInfo.name),
                    questions = items
                )
                _state.update { it.copy(activeCollabQuiz = quizPayload) }
                repository.saveStudyGroupMessage(
                    StudyGroupMessageEntity(
                        roomCode = roomCode,
                        senderName = quizPayload.hostName,
                        senderId = fromSession.peerInfo.peerId,
                        content = "Started collaborative quiz: ${quizPayload.subjectName} (${items.size} questions)!",
                        messageType = "QUIZ_CHALLENGE",
                        isEncryptedVerified = true
                    )
                )
            }
            "QUIZ_SCORE" -> {
                val score = obj.optInt("score", 0)
                val total = obj.optInt("total", 0)
                val senderName = obj.optString("senderName", fromSession.peerInfo.name)
                fromSession.peerInfo = fromSession.peerInfo.copy(quizScore = score, quizTotal = total)
                syncPeersState()
                repository.saveStudyGroupMessage(
                    StudyGroupMessageEntity(
                        roomCode = roomCode,
                        senderName = senderName,
                        senderId = fromSession.peerInfo.peerId,
                        content = "Finished the collaborative quiz with $score / $total!",
                        messageType = "QUIZ_CHALLENGE",
                        isEncryptedVerified = true
                    )
                )
            }
        }
    }

    fun sendChatMessage(
        roomCode: String,
        localPeerId: String,
        localName: String,
        text: String,
        messageType: String = "CHAT"
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val payload = JSONObject().apply {
            put("type", messageType)
            put("senderId", localPeerId)
            put("senderName", localName)
            put("body", clean)
        }.toString()

        scope.launch {
            activeSessions.forEach { it.sendEncrypted(payload) }
            repository.saveStudyGroupMessage(
                StudyGroupMessageEntity(
                    roomCode = roomCode,
                    senderName = localName,
                    senderId = localPeerId,
                    content = clean,
                    messageType = messageType,
                    isEncryptedVerified = true
                )
            )
        }
    }

    fun broadcastCollaborativeQuiz(
        roomCode: String,
        localPeerId: String,
        localName: String,
        subjectName: String,
        questions: List<QuizQuestionEntity>
    ) {
        if (questions.isEmpty()) return
        val selected = questions.take(5)
        val qArray = JSONArray()
        val items = selected.map { q ->
            val opts = q.optionsList()
            qArray.put(JSONObject().apply {
                put("id", q.id)
                put("questionText", q.questionText)
                put("options", JSONArray(opts))
                put("correctIndex", q.correctIndex)
                put("solutionSummary", q.solutionSteps().firstOrNull() ?: q.examinerTip)
            })
            CollabQuizItem(
                id = q.id,
                questionText = q.questionText,
                options = opts,
                correctIndex = q.correctIndex,
                solutionSummary = q.solutionSteps().firstOrNull() ?: q.examinerTip
            )
        }
        val quizId = "CQ-${System.currentTimeMillis()}"
        val quizPayload = CollaborativeQuizPayload(
            quizId = quizId,
            title = "$subjectName Group Challenge",
            subjectName = subjectName,
            hostName = localName,
            questions = items
        )
        val wireJson = JSONObject().apply {
            put("type", "QUIZ_CHALLENGE")
            put("quizId", quizId)
            put("title", quizPayload.title)
            put("subjectName", subjectName)
            put("senderName", localName)
            put("questions", qArray)
        }.toString()

        _state.update { it.copy(activeCollabQuiz = quizPayload) }
        scope.launch {
            activeSessions.forEach { it.sendEncrypted(wireJson) }
            repository.saveStudyGroupMessage(
                StudyGroupMessageEntity(
                    roomCode = roomCode,
                    senderName = localName,
                    senderId = localPeerId,
                    content = "Launched collaborative quiz: $subjectName (${items.size} questions).",
                    messageType = "QUIZ_CHALLENGE",
                    isEncryptedVerified = true
                )
            )
        }
    }

    fun sendCollaborativeQuizScore(
        roomCode: String,
        localPeerId: String,
        localName: String,
        score: Int,
        total: Int
    ) {
        val wireJson = JSONObject().apply {
            put("type", "QUIZ_SCORE")
            put("senderName", localName)
            put("score", score)
            put("total", total)
        }.toString()
        scope.launch {
            activeSessions.forEach { it.sendEncrypted(wireJson) }
            repository.saveStudyGroupMessage(
                StudyGroupMessageEntity(
                    roomCode = roomCode,
                    senderName = localName,
                    senderId = localPeerId,
                    content = "Scored $score / $total on the collaborative quiz!",
                    messageType = "QUIZ_CHALLENGE",
                    isEncryptedVerified = true
                )
            )
        }
    }

    fun dismissActiveCollabQuiz() {
        _state.update { it.copy(activeCollabQuiz = null) }
    }

    fun buildInviteShareText(localName: String): String {
        val st = _state.value
        val bestIp = st.publicIpv4
            ?: st.localIpv4List.firstOrNull()?.address
            ?: "YOUR_IPV4"
        val code = st.roomCode.ifBlank { "STUDY1" }
        val deepLink = "eliyschool://join?host=$bestIp&port=${st.hostPort}&code=$code&name=${Uri.encode(localName)}"
        return """
            Join my encrypted ELIYSCHOOL Study Group!
            1. Open ELIYSCHOOL (or install via the shared app link) & set your Learner ID.
            2. Tap Study Hub -> Join Friend.
            3. Enter IPv4: $bestIp  |  Port: ${st.hostPort}
            4. Shared Secret Code: $code
            Quick Open Link: $deepLink
        """.trimIndent()
    }

    private fun syncPeersState() {
        val list = activeSessions.map { it.peerInfo }
        _state.update { cur ->
            val newConnState = when {
                list.isNotEmpty() -> ConnectionState.CONNECTED_ENCRYPTED
                cur.role == P2pRole.HOST && serverSocket?.isClosed == false -> ConnectionState.LISTENING
                else -> cur.connectionState
            }
            val banner = when {
                list.isNotEmpty() -> "AES-256-GCM tunnel active with ${list.size} peer(s)."
                cur.role == P2pRole.HOST -> "Listening on IPv4 port ${cur.hostPort}. Ready for peers."
                else -> cur.statusBanner
            }
            cur.copy(connectedPeers = list, connectionState = newConnState, statusBanner = banner)
        }
    }

    fun stopAll() {
        acceptJob?.cancel()
        acceptJob = null
        activeSessions.forEach { runCatching { it.socket.close() } }
        activeSessions.clear()
        runCatching { serverSocket?.close() }
        serverSocket = null
        _state.update {
            it.copy(
                role = P2pRole.NONE,
                connectionState = ConnectionState.IDLE,
                connectedPeers = emptyList(),
                activeCollabQuiz = null,
                statusBanner = "Disconnected. Core study features remain 100% available offline."
            )
        }
    }
}
