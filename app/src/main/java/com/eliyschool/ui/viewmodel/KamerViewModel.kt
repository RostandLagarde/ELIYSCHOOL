package com.eliyschool.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eliyschool.AppContainer
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.local.EarnedBadgeEntity
import com.eliyschool.data.local.LessonEntity
import com.eliyschool.data.local.LessonProgressEntity
import com.eliyschool.data.local.QuizAttemptEntity
import com.eliyschool.data.local.QuizQuestionEntity
import com.eliyschool.data.local.StudyGroupMessageEntity
import com.eliyschool.data.local.SubjectEntity
import com.eliyschool.data.preferences.LearnerProfile
import com.eliyschool.p2p.P2pUiState
import com.eliyschool.ui.theme.ThemePreference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveQuizState(
    val title: String = "",
    val subjectId: String = "",
    val classLevel: ClassLevel = ClassLevel.FORM_5,
    val isTimedMock: Boolean = false,
    val questions: List<QuizQuestionEntity> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val flaggedIndices: Set<Int> = emptySet(),
    val totalDurationSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val isSubmitted: Boolean = false,
    val earnedXp: Int = 0
) {
    val score: Int
        get() = questions.indices.count { idx ->
            selectedAnswers[idx] == questions[idx].correctIndex
        }
}

enum class DownloadStatus { LOADING, FAILED, DONE }

class KamerViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repo = container.curriculumRepository
    private val prefs = container.prefsRepository
    val p2pManager = container.p2pManager

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    val profile: StateFlow<LearnerProfile> = prefs.profileFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        LearnerProfile()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val subjectsForCurrentClass: StateFlow<List<SubjectEntity>> = profile
        .flatMapLatest { p -> repo.getSubjectsForClass(p.classLevel) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSubjects: StateFlow<List<SubjectEntity>> = repo.getAllSubjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLessons: StateFlow<List<LessonEntity>> = repo.getAllLessons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allQuestions: StateFlow<List<QuizQuestionEntity>> = repo.getAllQuestions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val examBankQuestions: StateFlow<List<QuizQuestionEntity>> = repo.getExamBankQuestions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lessonProgressMap: StateFlow<Map<String, LessonProgressEntity>> = repo.getAllLessonProgress()
        .map { list -> list.associateBy { it.lessonId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = repo.getAllQuizAttempts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val earnedBadges: StateFlow<List<EarnedBadgeEntity>> = repo.getEarnedBadges()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val p2pState: StateFlow<P2pUiState> = p2pManager.state

    private val _lessonDownloads = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    /** Download state of lessons being fetched from the server, by lesson id. */
    val lessonDownloads: StateFlow<Map<String, DownloadStatus>> = _lessonDownloads.asStateFlow()

    private val _subjectDownloads = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    /** State of "download whole subject" requests, by subject id. */
    val subjectDownloads: StateFlow<Map<String, DownloadStatus>> = _subjectDownloads.asStateFlow()

    private val _activeQuiz = MutableStateFlow<ActiveQuizState?>(null)
    val activeQuiz: StateFlow<ActiveQuizState?> = _activeQuiz.asStateFlow()
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            container.initializeOfflineData()
            p2pManager.refreshLocalNetworkInfo()
            _isReady.value = true
            repo.refreshCatalog()
        }
    }

    /** Called when a lesson is opened: downloads it if it is not on the phone yet. */
    fun openLesson(lessonId: String) {
        if (_lessonDownloads.value[lessonId] == DownloadStatus.LOADING) return
        _lessonDownloads.update { it + (lessonId to DownloadStatus.LOADING) }
        viewModelScope.launch {
            val ok = repo.ensureLessonDownloaded(lessonId)
            _lessonDownloads.update { it + (lessonId to if (ok) DownloadStatus.DONE else DownloadStatus.FAILED) }
        }
    }

    /** Called when a subject is opened: refreshes its lesson list from the server when online. */
    fun refreshSubject(subjectId: String) {
        viewModelScope.launch { repo.refreshSubject(subjectId) }
    }

    /** Downloads every lesson of a subject so it can be studied offline. */
    fun downloadSubject(subjectId: String) {
        if (_subjectDownloads.value[subjectId] == DownloadStatus.LOADING) return
        _subjectDownloads.update { it + (subjectId to DownloadStatus.LOADING) }
        viewModelScope.launch {
            val ok = repo.downloadSubject(subjectId)
            _subjectDownloads.update { it + (subjectId to if (ok) DownloadStatus.DONE else DownloadStatus.FAILED) }
        }
    }

    fun getSubjectFlow(subjectId: String): Flow<SubjectEntity?> = repo.getSubjectById(subjectId)

    fun getLessonsForSubject(subjectId: String): Flow<List<LessonEntity>> = repo.getLessonsForSubject(subjectId)

    fun getLessonFlow(lessonId: String): Flow<LessonEntity?> = repo.getLessonById(lessonId)

    fun getQuestionsForSubject(subjectId: String): Flow<List<QuizQuestionEntity>> =
        repo.getQuestionsForSubject(subjectId)

    fun getRoomMessages(roomCode: String): Flow<List<StudyGroupMessageEntity>> =
        repo.getRoomMessages(roomCode)

    fun saveOnboarding(name: String, avatarIndex: Int, classLevel: ClassLevel) {
        viewModelScope.launch {
            prefs.saveOnboarding(name, avatarIndex, classLevel)
        }
    }

    fun selectClassLevel(classLevel: ClassLevel) {
        viewModelScope.launch {
            prefs.updateClassLevel(classLevel)
        }
    }

    fun updateIdentity(name: String, avatarIndex: Int) {
        viewModelScope.launch {
            prefs.updateProfileIdentity(name, avatarIndex)
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch {
            prefs.setThemePreference(pref)
        }
    }

    fun completeLesson(lesson: LessonEntity, practiceSolved: Boolean) {
        viewModelScope.launch {
            repo.completeLesson(lesson, practiceSolved)
        }
    }

    fun startQuizSession(
        title: String,
        subjectId: String,
        classLevel: ClassLevel,
        questions: List<QuizQuestionEntity>,
        isTimedMock: Boolean,
        durationMinutes: Int = 10
    ) {
        timerJob?.cancel()
        val totalSec = if (isTimedMock) durationMinutes * 60 else 0
        _activeQuiz.value = ActiveQuizState(
            title = title,
            subjectId = subjectId,
            classLevel = classLevel,
            isTimedMock = isTimedMock,
            questions = questions,
            currentIndex = 0,
            selectedAnswers = emptyMap(),
            flaggedIndices = emptySet(),
            totalDurationSeconds = totalSec,
            remainingSeconds = totalSec,
            isSubmitted = false,
            earnedXp = 0
        )

        if (isTimedMock && totalSec > 0) {
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    val cur = _activeQuiz.value ?: break
                    if (cur.isSubmitted) break
                    if (cur.remainingSeconds <= 1) {
                        _activeQuiz.update { it?.copy(remainingSeconds = 0) }
                        submitActiveQuiz()
                        break
                    } else {
                        _activeQuiz.update { it?.copy(remainingSeconds = it.remainingSeconds - 1) }
                    }
                }
            }
        }
    }

    fun selectQuizAnswer(questionIndex: Int, optionIndex: Int) {
        _activeQuiz.update { cur ->
            if (cur == null || cur.isSubmitted) return@update cur
            cur.copy(selectedAnswers = cur.selectedAnswers + (questionIndex to optionIndex))
        }
    }

    fun navigateQuizQuestion(index: Int) {
        _activeQuiz.update { cur ->
            if (cur == null || index !in cur.questions.indices) return@update cur
            cur.copy(currentIndex = index)
        }
    }

    fun toggleFlagQuestion(index: Int) {
        _activeQuiz.update { cur ->
            if (cur == null || cur.isSubmitted) return@update cur
            val next = if (index in cur.flaggedIndices) cur.flaggedIndices - index else cur.flaggedIndices + index
            cur.copy(flaggedIndices = next)
        }
    }

    fun submitActiveQuiz() {
        val cur = _activeQuiz.value ?: return
        if (cur.isSubmitted) return
        timerJob?.cancel()
        val elapsed = if (cur.isTimedMock) (cur.totalDurationSeconds - cur.remainingSeconds).coerceAtLeast(1) else 60
        viewModelScope.launch {
            val xp = repo.recordQuizAttempt(
                subjectId = cur.subjectId,
                classLevel = cur.classLevel,
                mode = if (cur.isTimedMock) "MOCK_EXAM" else "QUIZ",
                examLabel = cur.title,
                score = cur.score,
                totalQuestions = cur.questions.size,
                durationSeconds = elapsed
            )
            _activeQuiz.update { it?.copy(isSubmitted = true, earnedXp = xp) }
        }
    }

    fun clearActiveQuiz() {
        timerJob?.cancel()
        _activeQuiz.value = null
    }

    // P2P Actions
    fun handleDeepLink(uri: Uri) {
        p2pManager.applyDeepLink(uri)
    }

    fun startHostingRoom(roomCode: String, port: Int) {
        val p = profile.value
        p2pManager.startHostingRoom(
            roomCode = roomCode,
            port = port,
            localPeerId = p.peerId.ifBlank { "KS-LOCAL" },
            localName = p.name.ifBlank { "Scholar" },
            localClassLevel = p.classLevel.displayName
        )
    }

    fun connectToFriend(hostIp: String, port: Int, roomCode: String) {
        val p = profile.value
        p2pManager.connectToHost(
            hostIp = hostIp,
            port = port,
            roomCode = roomCode,
            localPeerId = p.peerId.ifBlank { "KS-LOCAL" },
            localName = p.name.ifBlank { "Scholar" },
            localClassLevel = p.classLevel.displayName
        )
    }

    fun sendGroupChat(roomCode: String, message: String, type: String = "CHAT") {
        val p = profile.value
        p2pManager.sendChatMessage(
            roomCode = roomCode,
            localPeerId = p.peerId.ifBlank { "KS-LOCAL" },
            localName = p.name.ifBlank { "Scholar" },
            text = message,
            messageType = type
        )
    }

    fun launchCollaborativeQuiz(roomCode: String, subject: SubjectEntity) {
        val p = profile.value
        viewModelScope.launch {
            val qs = repo.getQuestionsForSubjectOnce(subject.id)
            p2pManager.broadcastCollaborativeQuiz(
                roomCode = roomCode,
                localPeerId = p.peerId.ifBlank { "KS-LOCAL" },
                localName = p.name.ifBlank { "Scholar" },
                subjectName = "${p.classLevel.shortName} ${subject.name}",
                questions = qs
            )
        }
    }

    fun submitCollaborativeQuizScore(roomCode: String, score: Int, total: Int) {
        val p = profile.value
        p2pManager.sendCollaborativeQuizScore(
            roomCode = roomCode,
            localPeerId = p.peerId.ifBlank { "KS-LOCAL" },
            localName = p.name.ifBlank { "Scholar" },
            score = score,
            total = total
        )
        viewModelScope.launch {
            prefs.awardXpAndUpdateStreak(score * 15 + 20)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        p2pManager.stopAll()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KamerViewModel(container) as T
        }
    }
}
