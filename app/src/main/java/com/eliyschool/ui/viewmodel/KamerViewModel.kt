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
import com.eliyschool.data.remote.ApiException
import com.eliyschool.data.remote.StudyGroup
import org.json.JSONArray
import org.json.JSONObject
import com.eliyschool.ui.theme.ThemePreference
import com.eliyschool.ui.components.Celebration
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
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

data class GroupsUiState(
    val groups: List<StudyGroup> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val openGroupId: String? = null,
    val lastGroupId: String? = null,
    val myUserId: Int = 0
)

class KamerViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repo = container.curriculumRepository
    private val prefs = container.prefsRepository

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
            _isReady.value = true
            repo.refreshCatalog()
        }
        viewModelScope.launch {
            delay(4_000L)
            while (true) {
                checkMessages()
                delay(30_000L)
            }
        }
    }

    /** Checks messages right away (e.g. when the app comes back to the screen). */
    fun checkMessagesNow() {
        viewModelScope.launch { checkMessages() }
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
            groupsRepo.updateDisplayName(name)
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        viewModelScope.launch {
            prefs.setThemePreference(pref)
        }
    }

    private val _celebration = MutableStateFlow<Celebration?>(null)
    /** Celebration card to show over the app (lesson finished, level up, daily goal). */
    val celebration: StateFlow<Celebration?> = _celebration.asStateFlow()
    private var celebrationCounter = 0

    fun dismissCelebration() { _celebration.value = null }

    fun completeLesson(lesson: LessonEntity, practiceSolved: Boolean) {
        viewModelScope.launch {
            val before = prefs.profileFlow.first()
            val xp = repo.completeLesson(lesson, practiceSolved)
            val after = prefs.profileFlow.first()
            val goalJustMet = before.xpTodayNow < after.dailyGoalXp && after.xpTodayNow >= after.dailyGoalXp
            val streakUp = after.liveStreak > before.liveStreak
            val msg = buildList {
                add(if (practiceSolved) "You nailed the quick check too!" else "Lesson done. Review the quick check to earn full XP next time.")
                if (streakUp) add("Streak: ${after.liveStreak} day${if (after.liveStreak > 1) "s" else ""} in a row!")
                if (goalJustMet) add("Daily goal reached!")
            }.joinToString("\n")
            _celebration.value = Celebration(
                id = ++celebrationCounter,
                title = if (practiceSolved) "Brilliant work!" else "Lesson complete!",
                message = msg,
                xp = xp,
                positive = true,
                levelUp = if (after.levelNumber > before.levelNumber) after.levelNumber else null
            )
        }
    }

    fun setSoundOn(on: Boolean) = viewModelScope.launch { prefs.setSoundOn(on) }

    fun setDailyGoal(xp: Int) = viewModelScope.launch { prefs.setDailyGoal(xp) }

    fun updateAboutMe(motto: String, school: String, dreamJob: String, favouriteSubject: String) =
        viewModelScope.launch { prefs.updateAboutMe(motto, school, dreamJob, favouriteSubject) }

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
            reportChallengeScore(cur)
        }
    }

    fun clearActiveQuiz() {
        timerJob?.cancel()
        _activeQuiz.value = null
    }

    // ------------------------------------------------------------ private study groups

    private val groupsRepo = container.groupsRepository
    private val _groupsState = MutableStateFlow(GroupsUiState())
    val groupsState: StateFlow<GroupsUiState> = _groupsState.asStateFlow()
    private var pollJob: Job? = null
    private var activeChallengeGroupId: String? = null

    private fun myName(): String = profile.value.name.ifBlank { "Learner" }

    private fun friendlyError(e: Throwable): String = when ((e as? ApiException)?.code) {
        "invalid_code" -> "That code is not valid. Check it with the group owner."
        "group_locked" -> "This group is closed to new members."
        "group_full" -> "This group is full."
        "too_many_attempts" -> "Too many tries. Please wait a while and try again."
        "not_found" -> "This group is no longer available."
        "owner_must_delete_or_transfer" -> "You own this group. Delete it instead of leaving."
        null -> "No internet connection. Study groups need the internet."
        else -> "Something went wrong (${(e as ApiException).code})."
    }

    private fun groupAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _groupsState.update { it.copy(loading = true, error = null) }
            try {
                block()
            } catch (e: Exception) {
                _groupsState.update { it.copy(error = friendlyError(e)) }
            } finally {
                _groupsState.update { it.copy(loading = false) }
            }
        }
    }

    private fun upsertGroup(g: StudyGroup) {
        _groupsState.update { st -> st.copy(groups = listOf(g) + st.groups.filter { it.id != g.id }) }
    }

    fun refreshGroups() = groupAction {
        val list = groupsRepo.listGroups(myName())
        _groupsState.update { it.copy(groups = list, myUserId = groupsRepo.myUserId()) }
    }

    fun createGroup(groupName: String) = groupAction {
        val g = groupsRepo.createGroup(myName(), groupName)
        upsertGroup(g)
        repo.unlockStudyGroupBadge()
        openGroup(g.id)
    }

    fun joinGroup(code: String) = groupAction {
        val g = groupsRepo.joinGroup(myName(), code)
        upsertGroup(g)
        repo.unlockStudyGroupBadge()
        openGroup(g.id)
    }

    fun clearGroupError() = _groupsState.update { it.copy(error = null) }

    fun groupMessages(groupId: String): Flow<List<StudyGroupMessageEntity>> = groupsRepo.messages(groupId)

    /** Opens a group and keeps its conversation up to date while it is open. */
    fun openGroup(groupId: String) {
        _groupsState.update { it.copy(openGroupId = groupId, lastGroupId = groupId) }
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (true) {
                runCatching { groupsRepo.syncMessages(myName(), groupId) }
                    .onFailure { e -> if ((e as? ApiException)?.status == 404) { closeGroup(); refreshGroups(); return@launch } }
                runCatching { groupsRepo.markRead(groupId) }
                _unread.update { it - groupId }
                com.eliyschool.notifications.MessageNotifier.cancel(container.appContext, groupId)
                delay(4_000L)
            }
        }
    }

    fun closeGroup() {
        pollJob?.cancel()
        _groupsState.update { it.copy(openGroupId = null) }
    }

    fun sendGroupMessage(groupId: String, text: String, kind: String = "chat") = groupAction {
        if (text.isNotBlank()) groupsRepo.send(myName(), groupId, kind, text.trim())
    }

    /** Shares a lesson tip with the last opened group. Returns false when there is no group yet. */
    fun shareToLastGroup(text: String): Boolean {
        val gid = _groupsState.value.lastGroupId ?: return false
        sendGroupMessage(gid, text)
        return true
    }

    fun leaveGroup(groupId: String) = groupAction {
        groupsRepo.leaveGroup(myName(), groupId)
        closeGroup()
        _groupsState.update { st -> st.copy(groups = st.groups.filter { it.id != groupId }, lastGroupId = null) }
    }

    fun deleteGroup(groupId: String) = groupAction {
        groupsRepo.deleteGroup(myName(), groupId)
        closeGroup()
        _groupsState.update { st -> st.copy(groups = st.groups.filter { it.id != groupId }, lastGroupId = null) }
    }

    fun removeMember(groupId: String, userId: Int) = groupAction { upsertGroup(groupsRepo.removeMember(myName(), groupId, userId)) }

    fun rotateInviteCode(groupId: String) = groupAction { upsertGroup(groupsRepo.rotateCode(myName(), groupId)) }

    fun setGroupLocked(groupId: String, locked: Boolean) = groupAction { upsertGroup(groupsRepo.setLocked(myName(), groupId, locked)) }

    /** Sends a quiz challenge (up to 10 questions of a subject) to the group. */
    fun sendChallenge(groupId: String, subject: SubjectEntity) = groupAction {
        var qs = repo.getQuestionsForSubjectOnce(subject.id)
        if (qs.size < 5) {
            repo.downloadSubject(subject.id)
            qs = repo.getQuestionsForSubjectOnce(subject.id)
        }
        if (qs.isEmpty()) throw ApiException(0, "no_questions")
        val picked = qs.shuffled().take(10)
        val body = JSONObject()
            .put("subjectId", subject.id)
            .put("title", subject.name)
            .put("classLevel", subject.classLevel)
            .put("questionIds", JSONArray(picked.map { it.id }))
        groupsRepo.send(myName(), groupId, "challenge", body.toString())
    }

    /** Starts a challenge received in a group. Returns true when the quiz is ready to show. */
    suspend fun takeChallenge(groupId: String, challengeJson: String): Boolean {
        val o = runCatching { JSONObject(challengeJson) }.getOrNull() ?: return false
        val subjectId = o.optString("subjectId")
        val ids = o.optJSONArray("questionIds") ?: return false
        val wanted = List(ids.length()) { ids.getString(it) }
        var qs = repo.getQuestionsByIds(wanted)
        if (qs.size < wanted.size) {
            repo.downloadSubject(subjectId)
            qs = repo.getQuestionsByIds(wanted)
        }
        if (qs.isEmpty()) return false
        val level = runCatching { ClassLevel.valueOf(o.optString("classLevel")) }.getOrDefault(profile.value.classLevel)
        activeChallengeGroupId = groupId
        startQuizSession("Group challenge: " + o.optString("title"), subjectId, level, qs, isTimedMock = false)
        return true
    }

    private fun reportChallengeScore(state: ActiveQuizState) {
        val gid = activeChallengeGroupId ?: return
        activeChallengeGroupId = null
        sendGroupMessage(gid, "${myName()} scored ${state.score}/${state.questions.size} on ${state.title.removePrefix("Group challenge: ")}", kind = "score")
    }

    fun handleDeepLink(uri: Uri) {
        if (uri.host == "open") {
            val gid = uri.getQueryParameter("group") ?: return
            refreshGroups()
            openGroup(gid)
            return
        }
        val code = uri.getQueryParameter("code") ?: return
        joinGroup(code)
    }

    // ------------------------------------------------------------ unread messages

    private val _unread = MutableStateFlow<Map<String, Int>>(emptyMap())
    /** Unread message count per study group. */
    val unread: StateFlow<Map<String, Int>> = _unread.asStateFlow()

    private val _incoming = MutableSharedFlow<String>(extraBufferCapacity = 4)
    /** One line per newly arrived message batch, for the in-app banner. */
    val incoming: SharedFlow<String> = _incoming

    private suspend fun checkMessages() {
        if (!com.eliyschool.notifications.AppVisibility.foreground) return
        val list = runCatching { groupsRepo.checkUnread(myName(), skipGroupId = _groupsState.value.openGroupId) }.getOrNull() ?: return
        _unread.value = list.filter { it.unread.isNotEmpty() }.associate { it.groupId to it.unread.size }
        val fresh = list.filter { it.fresh.isNotEmpty() }
        if (fresh.isNotEmpty()) {
            val g = fresh.last()
            val m = g.fresh.last()
            val more = fresh.sumOf { it.fresh.size } - 1
            _incoming.tryEmit(
                "${m.senderName} · ${g.groupName}: ${com.eliyschool.notifications.MessageNotifier.preview(m)}" +
                    if (more > 0) "  (+$more more)" else ""
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        pollJob?.cancel()
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KamerViewModel(container) as T
        }
    }
}
