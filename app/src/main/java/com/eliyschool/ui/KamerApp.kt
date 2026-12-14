package com.eliyschool.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.ui.screens.ExamPrepHubScreen
import com.eliyschool.ui.screens.LearnHomeScreen
import com.eliyschool.ui.screens.LessonDownloadScreen
import com.eliyschool.ui.screens.LessonReaderScreen
import com.eliyschool.ui.screens.OnboardingScreen
import com.eliyschool.ui.screens.ProgressProfileScreen
import com.eliyschool.ui.screens.QuizAndMockScreen
import com.eliyschool.ui.screens.StudyGroupActions
import com.eliyschool.ui.screens.StudyGroupScreen
import com.eliyschool.ui.screens.SubjectDetailScreen
import com.eliyschool.ui.theme.EliySchoolTheme
import com.eliyschool.ui.viewmodel.DownloadStatus
import com.eliyschool.ui.viewmodel.KamerViewModel

object Routes {
    const val LEARN = "learn"
    const val EXAMS = "exams"
    const val STUDY_HUB = "study_hub"
    const val PROGRESS = "progress"
    const val SUBJECT_DETAIL = "subject/{subjectId}"
    const val LESSON_READER = "lesson/{lessonId}"
    const val QUIZ_RUNNER = "quiz_runner"

    fun subjectDetail(subjectId: String) = "subject/${Uri.encode(subjectId)}"
    fun lessonReader(lessonId: String) = "lesson/${Uri.encode(lessonId)}"
}

private data class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topTabs = listOf(
    TopTab(Routes.LEARN, "Learn", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    TopTab(Routes.EXAMS, "Exams", Icons.Rounded.Quiz, Icons.Outlined.Quiz),
    TopTab(Routes.STUDY_HUB, "Study Hub", Icons.Rounded.Groups, Icons.Outlined.Groups),
    TopTab(Routes.PROGRESS, "Progress", Icons.Rounded.EmojiEvents, Icons.Outlined.EmojiEvents)
)

@Composable
fun KamerApp(
    viewModel: KamerViewModel,
    pendingDeepLink: Uri?,
    onDeepLinkConsumed: () -> Unit
) {
    val isReady by viewModel.isReady.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val subjects by viewModel.subjectsForCurrentClass.collectAsStateWithLifecycle()
    val allLessons by viewModel.allLessons.collectAsStateWithLifecycle()
    val examBankQuestions by viewModel.examBankQuestions.collectAsStateWithLifecycle()
    val progressMap by viewModel.lessonProgressMap.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val earnedBadges by viewModel.earnedBadges.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(pendingDeepLink, isReady, profile.onboardingCompleted) {
        if (pendingDeepLink != null && isReady) {
            viewModel.handleDeepLink(pendingDeepLink)
            if (profile.onboardingCompleted) {
                navController.navigate(Routes.STUDY_HUB) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                }
            }
            onDeepLinkConsumed()
        }
    }

    EliySchoolTheme(themePreference = profile.themePreference) {
        if (!isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@EliySchoolTheme
        }

        if (!profile.onboardingCompleted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                OnboardingScreen(
                    themePreference = profile.themePreference,
                    onToggleTheme = viewModel::setThemePreference,
                    onComplete = { name, avatarIdx, level ->
                        viewModel.saveOnboarding(name, avatarIdx, level)
                    }
                )
            }
            return@EliySchoolTheme
        }

        val showTopLevelNav = currentRoute in topTabs.map { it.route }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showTopLevelNav && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 3.dp
                        ) {
                            topTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showTopLevelNav && useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("rail_tab_${tab.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.LEARN,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(Routes.LEARN) {
                            LearnHomeScreen(
                                profile = profile,
                                subjects = subjects,
                                allLessons = allLessons,
                                progressMap = progressMap,
                                onSelectClassLevel = viewModel::selectClassLevel,
                                onToggleTheme = viewModel::setThemePreference,
                                onOpenSubject = { subj ->
                                    navController.navigate(Routes.subjectDetail(subj.id))
                                },
                                onQuickStartExams = {
                                    navController.navigate(Routes.EXAMS) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }

                        composable(Routes.EXAMS) {
                            ExamPrepHubScreen(
                                currentClassLevel = profile.classLevel,
                                examQuestions = examBankQuestions,
                                onStartTimedMock = { title, _, durationMin, questions ->
                                    viewModel.startQuizSession(
                                        title = title,
                                        subjectId = questions.firstOrNull()?.subjectId ?: "exam_mock",
                                        classLevel = profile.classLevel,
                                        questions = questions,
                                        isTimedMock = true,
                                        durationMinutes = durationMin
                                    )
                                    navController.navigate(Routes.QUIZ_RUNNER)
                                }
                            )
                        }

                        composable(Routes.STUDY_HUB) {
                            StudyGroupScreen(
                                state = groupsState,
                                subjects = subjects,
                                messagesFor = { id -> viewModel.groupMessages(id) },
                                actions = StudyGroupActions(
                                    onRefresh = { viewModel.refreshGroups() },
                                    onCreate = { name -> viewModel.createGroup(name) },
                                    onJoin = { code -> viewModel.joinGroup(code) },
                                    onOpen = { id -> viewModel.openGroup(id) },
                                    onClose = { viewModel.closeGroup() },
                                    onSend = { id, text -> viewModel.sendGroupMessage(id, text) },
                                    onSendChallenge = { id, subject -> viewModel.sendChallenge(id, subject) },
                                    onTakeChallenge = { id, json -> viewModel.takeChallenge(id, json) },
                                    onOpenQuiz = { navController.navigate(Routes.QUIZ_RUNNER) },
                                    onLeave = { id -> viewModel.leaveGroup(id) },
                                    onDelete = { id -> viewModel.deleteGroup(id) },
                                    onRemoveMember = { id, userId -> viewModel.removeMember(id, userId) },
                                    onRotateCode = { id -> viewModel.rotateInviteCode(id) },
                                    onSetLocked = { id, locked -> viewModel.setGroupLocked(id, locked) },
                                    onDismissError = { viewModel.clearGroupError() }
                                )
                            )
                        }

                        composable(Routes.PROGRESS) {
                            ProgressProfileScreen(
                                profile = profile,
                                lessonProgressMap = progressMap,
                                totalLessonsCount = allLessons.size,
                                quizAttempts = quizAttempts,
                                earnedBadges = earnedBadges,
                                onUpdateIdentity = viewModel::updateIdentity,
                                onUpdateClassLevel = viewModel::selectClassLevel,
                                onSetTheme = viewModel::setThemePreference
                            )
                        }

                        composable(
                            route = Routes.SUBJECT_DETAIL,
                            arguments = listOf(navArgument("subjectId") { type = NavType.StringType })
                        ) { entry ->
                            val subjectId = Uri.decode(entry.arguments?.getString("subjectId") ?: "")
                            LaunchedEffect(subjectId) { viewModel.refreshSubject(subjectId) }
                            val subjectDownloads by viewModel.subjectDownloads.collectAsStateWithLifecycle()
                            val subject by viewModel.getSubjectFlow(subjectId).collectAsStateWithLifecycle(initialValue = null)
                            val lessons by viewModel.getLessonsForSubject(subjectId).collectAsStateWithLifecycle(initialValue = emptyList())
                            val questions by viewModel.getQuestionsForSubject(subjectId).collectAsStateWithLifecycle(initialValue = emptyList())

                            val subj = subject
                            if (subj != null) {
                                val subjLevel = runCatching { ClassLevel.valueOf(subj.classLevel) }.getOrDefault(profile.classLevel)
                                SubjectDetailScreen(
                                    subject = subj,
                                    lessons = lessons,
                                    questions = questions,
                                    progressMap = progressMap,
                                    onBack = { navController.popBackStack() },
                                    onOpenLesson = { l -> navController.navigate(Routes.lessonReader(l.id)) },
                                    onStartSubjectQuiz = {
                                        viewModel.startQuizSession(
                                            title = "${subj.name} Quiz",
                                            subjectId = subj.id,
                                            classLevel = subjLevel,
                                            questions = questions,
                                            isTimedMock = false
                                        )
                                        navController.navigate(Routes.QUIZ_RUNNER)
                                    },
                                    onStartTimedMock = {
                                        viewModel.startQuizSession(
                                            title = "${subj.name} Timed Mock",
                                            subjectId = subj.id,
                                            classLevel = subjLevel,
                                            questions = questions,
                                            isTimedMock = true,
                                            durationMinutes = 10
                                        )
                                        navController.navigate(Routes.QUIZ_RUNNER)
                                    },
                                    downloadStatus = subjectDownloads[subj.id],
                                    onDownloadAll = { viewModel.downloadSubject(subj.id) }
                                )
                            }
                        }

                        composable(
                            route = Routes.LESSON_READER,
                            arguments = listOf(navArgument("lessonId") { type = NavType.StringType })
                        ) { entry ->
                            val lessonId = Uri.decode(entry.arguments?.getString("lessonId") ?: "")
                            val lesson by viewModel.getLessonFlow(lessonId).collectAsStateWithLifecycle(initialValue = null)
                            val lessonDownloads by viewModel.lessonDownloads.collectAsStateWithLifecycle()
                            LaunchedEffect(lessonId) { viewModel.openLesson(lessonId) }

                            val l = lesson
                            if (l == null || !l.hasContent()) {
                                LessonDownloadScreen(
                                    title = l?.title ?: "Lesson",
                                    failed = lessonDownloads[lessonId] == DownloadStatus.FAILED,
                                    onRetry = { viewModel.openLesson(lessonId) },
                                    onBack = { navController.popBackStack() }
                                )
                            } else {
                                LessonReaderScreen(
                                    lesson = l,
                                    isAlreadyCompleted = progressMap[l.id]?.completed == true,
                                    onBack = { navController.popBackStack() },
                                    onCompleteLesson = { solved ->
                                        viewModel.completeLesson(l, solved)
                                    },
                                    onShareLessonTip = { tipText ->
                                        if (!viewModel.shareToLastGroup(tipText)) {
                                            navController.navigate(Routes.STUDY_HUB)
                                        }
                                    }
                                )
                            }
                        }

                        composable(Routes.QUIZ_RUNNER) {
                            val qState = activeQuiz
                            if (qState != null) {
                                QuizAndMockScreen(
                                    quizState = qState,
                                    onSelectAnswer = viewModel::selectQuizAnswer,
                                    onNavigateQuestion = viewModel::navigateQuizQuestion,
                                    onToggleFlag = viewModel::toggleFlagQuestion,
                                    onSubmit = viewModel::submitActiveQuiz,
                                    onExit = {
                                        viewModel.clearActiveQuiz()
                                        navController.popBackStack()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
