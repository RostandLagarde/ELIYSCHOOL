package com.eliyschool.ui

import android.Manifest
import android.app.Activity
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eliyschool.data.local.ClassLevel
import com.eliyschool.data.preferences.LearnerProfile
import com.eliyschool.ui.components.CelebrationOverlay
import com.eliyschool.ui.components.CountBadge
import com.eliyschool.ui.components.LearnerAvatar
import com.eliyschool.ui.components.StatPill
import com.eliyschool.ui.screens.ExamPrepHubScreen
import com.eliyschool.ui.screens.LearnHomeScreen
import com.eliyschool.ui.screens.LessonDownloadScreen
import com.eliyschool.ui.screens.LessonReaderScreen
import com.eliyschool.ui.screens.OnboardingScreen
import com.eliyschool.ui.screens.ProfileScreen
import com.eliyschool.ui.screens.QuizAndMockScreen
import com.eliyschool.ui.screens.SearchScreen
import com.eliyschool.ui.screens.StudyGroupActions
import com.eliyschool.ui.screens.StudyGroupScreen
import com.eliyschool.ui.screens.SubjectDetailScreen
import com.eliyschool.ui.sound.LocalSoundFx
import com.eliyschool.ui.sound.Sfx
import com.eliyschool.ui.theme.EliySchoolTheme
import com.eliyschool.ui.theme.LocalKamerColors
import com.eliyschool.ui.theme.ThemePreference
import com.eliyschool.ui.viewmodel.DownloadStatus
import com.eliyschool.ui.viewmodel.KamerViewModel
import kotlinx.coroutines.delay

object Routes {
    const val LEARN = "learn"
    const val EXAMS = "exams"
    const val STUDY_HUB = "study_hub"
    const val PROFILE = "profile"
    const val SEARCH = "search"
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
    TopTab(Routes.LEARN, "Learn", Icons.Rounded.Home, Icons.Outlined.Home),
    TopTab(Routes.EXAMS, "Exams", Icons.Rounded.WorkspacePremium, Icons.Outlined.WorkspacePremium),
    TopTab(Routes.STUDY_HUB, "Study Hub", Icons.Rounded.Forum, Icons.Outlined.Forum),
    TopTab(Routes.PROFILE, "Profile", Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle)
)

/** Which bottom tab a route belongs to, so the tab stays lit while browsing inside it. */
private fun tabFor(route: String?): String? = when {
    route == null -> null
    route in topTabs.map { it.route } -> route
    route.startsWith("subject") || route.startsWith("lesson") || route == Routes.SEARCH -> Routes.LEARN
    else -> null
}

private fun NavHostController.goToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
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
    val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val examBankQuestions by viewModel.examBankQuestions.collectAsStateWithLifecycle()
    val progressMap by viewModel.lessonProgressMap.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val earnedBadges by viewModel.earnedBadges.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val unread by viewModel.unread.collectAsStateWithLifecycle()
    val sound = LocalSoundFx.current

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(profile.soundOn) { sound?.enabled = profile.soundOn }

    LaunchedEffect(pendingDeepLink, isReady, profile.onboardingCompleted) {
        if (pendingDeepLink != null && isReady) {
            viewModel.handleDeepLink(pendingDeepLink)
            if (profile.onboardingCompleted) navController.goToTab(Routes.STUDY_HUB)
            onDeepLinkConsumed()
        }
    }

    // In-app banner for messages that arrive while the app is open
    var banner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        viewModel.incoming.collect { text ->
            sound?.play(Sfx.MESSAGE)
            banner = text
        }
    }
    LaunchedEffect(banner) {
        if (banner != null) {
            delay(5_000)
            banner = null
        }
    }

    EliySchoolTheme(themePreference = profile.themePreference) {
        SystemBarIcons()

        if (!isReady) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }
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
                    onComplete = { name, avatarIdx, level -> viewModel.saveOnboarding(name, avatarIdx, level) }
                )
            }
            return@EliySchoolTheme
        }

        // Ask once for permission to show Study Hub message notifications (Android 13+)
        var askedNotif by rememberSaveable { mutableStateOf(false) }
        val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        LaunchedEffect(currentRoute, groupsState.groups.size) {
            if (!askedNotif && Build.VERSION.SDK_INT >= 33 && currentRoute == Routes.STUDY_HUB) {
                askedNotif = true
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val focusMode = currentRoute == Routes.QUIZ_RUNNER
        val unreadTotal = unread.values.sum()
        val activeTab = tabFor(currentRoute)

        Box(Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (!focusMode) {
                        AppHeader(
                            profile = profile,
                            onOpenProfile = { navController.goToTab(Routes.PROFILE) },
                            onSearch = { navController.navigate(Routes.SEARCH) { launchSingleTop = true } },
                            onToggleTheme = viewModel::setThemePreference
                        )
                    }
                },
                bottomBar = {
                    if (!focusMode) {
                        BottomNav(
                            activeTab = activeTab,
                            unreadTotal = unreadTotal,
                            onSelect = { route ->
                                if (route == activeTab && currentRoute != route) {
                                    navController.popBackStack(route, inclusive = false)
                                } else {
                                    navController.goToTab(route)
                                }
                            }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .then(
                            if (focusMode) Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                            else Modifier.windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                        )
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.LEARN,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(Routes.LEARN) {
                            LearnHomeScreen(
                                profile = profile,
                                subjects = subjects,
                                allLessons = allLessons,
                                progressMap = progressMap,
                                onSelectClassLevel = viewModel::selectClassLevel,
                                onOpenSubject = { subj -> navController.navigate(Routes.subjectDetail(subj.id)) },
                                onOpenLesson = { l -> navController.navigate(Routes.lessonReader(l.id)) },
                                onQuickStartExams = { navController.goToTab(Routes.EXAMS) }
                            )
                        }

                        composable(Routes.SEARCH) {
                            SearchScreen(
                                profile = profile,
                                subjects = subjects,
                                allLessons = allLessons,
                                progressMap = progressMap,
                                onBack = { navController.popBackStack() },
                                onOpenSubject = { s -> navController.navigate(Routes.subjectDetail(s.id)) },
                                onOpenLesson = { l -> navController.navigate(Routes.lessonReader(l.id)) }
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
                                unread = unread,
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

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                profile = profile,
                                allSubjects = allSubjects,
                                allLessons = allLessons,
                                lessonProgressMap = progressMap,
                                quizAttempts = quizAttempts,
                                earnedBadges = earnedBadges,
                                groupsCount = groupsState.groups.size,
                                onUpdateIdentity = viewModel::updateIdentity,
                                onUpdateAboutMe = viewModel::updateAboutMe,
                                onUpdateClassLevel = viewModel::selectClassLevel,
                                onSetTheme = viewModel::setThemePreference,
                                onSetSound = viewModel::setSoundOn,
                                onSetDailyGoal = viewModel::setDailyGoal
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
                                    avatarIndex = profile.avatarIndex,
                                    onBack = { navController.popBackStack() },
                                    onOpenLesson = { l -> navController.navigate(Routes.lessonReader(l.id)) },
                                    onStartSubjectQuiz = {
                                        viewModel.startQuizSession(
                                            title = "${subj.name} Practice",
                                            subjectId = subj.id,
                                            classLevel = subjLevel,
                                            questions = questions.shuffled().take(10),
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
                                    onCompleteLesson = { solved -> viewModel.completeLesson(l, solved) },
                                    onShareLessonTip = { tipText ->
                                        if (!viewModel.shareToLastGroup(tipText)) navController.goToTab(Routes.STUDY_HUB)
                                    }
                                )
                            }
                        }

                        composable(Routes.QUIZ_RUNNER) {
                            val qState = activeQuiz
                            if (qState != null) {
                                QuizAndMockScreen(
                                    quizState = qState,
                                    avatarIndex = profile.avatarIndex,
                                    onSelectAnswer = viewModel::selectQuizAnswer,
                                    onNavigateQuestion = viewModel::navigateQuizQuestion,
                                    onToggleFlag = viewModel::toggleFlagQuestion,
                                    onSubmit = viewModel::submitActiveQuiz,
                                    onExit = {
                                        viewModel.clearActiveQuiz()
                                        navController.popBackStack()
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                    }

                    // New message banner, just below the sticky header
                    AnimatedVisibility(
                        visible = banner != null && currentRoute != Routes.STUDY_HUB,
                        enter = slideInVertically { -it },
                        exit = slideOutVertically { -it },
                        modifier = Modifier.align(Alignment.TopCenter)
                    ) {
                        MessageBanner(
                            text = banner.orEmpty(),
                            onClick = {
                                banner = null
                                navController.goToTab(Routes.STUDY_HUB)
                            }
                        )
                    }
                }
            }

            CelebrationOverlay(
                celebration = celebration,
                onDismiss = viewModel::dismissCelebration,
                avatarIndex = profile.avatarIndex
            )
        }
    }
}

/** Dark icons on the light theme and light icons on the dark theme, so the clock and battery stay readable. */
@Composable
private fun SystemBarIcons() {
    val view = LocalView.current
    val dark = LocalKamerColors.current.isDark
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
}

/** Sticky top header: avatar and name (opens profile), streak, XP, search and theme. */
@Composable
private fun AppHeader(
    profile: LearnerProfile,
    onOpenProfile: () -> Unit,
    onSearch: () -> Unit,
    onToggleTheme: (ThemePreference) -> Unit
) {
    val extra = LocalKamerColors.current
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
        Column(Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenProfile)
                        .padding(vertical = 4.dp)
                        .testTag("header_profile"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LearnerAvatar(avatarIndex = profile.avatarIndex, size = 36.dp, ring = MaterialTheme.colorScheme.primary)
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(
                            text = profile.name.ifBlank { "Scholar" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Lv ${profile.levelNumber} · ${profile.classLevel.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
                StatPill(
                    icon = Icons.Rounded.LocalFireDepartment,
                    text = "${profile.liveStreak}",
                    tint = if (profile.studiedToday) Color(0xFFF97316) else MaterialTheme.colorScheme.outline,
                    contentDescription = "Day streak"
                )
                StatPill(
                    icon = Icons.Rounded.Star,
                    text = compactNumber(profile.totalXp),
                    tint = extra.goldAccent,
                    contentDescription = "Total XP"
                )
                IconButton(onClick = onSearch, modifier = Modifier.size(40.dp).testTag("header_search")) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search lessons", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
                }
                IconButton(
                    onClick = { onToggleTheme(if (extra.isDark) ThemePreference.MILKY_LIGHT else ThemePreference.MIDNIGHT_DARK) },
                    modifier = Modifier.size(40.dp).testTag("theme_toggle_button")
                ) {
                    Icon(
                        if (extra.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (extra.isDark) "Switch to light theme" else "Switch to dark theme",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

private fun compactNumber(n: Int): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000f)
    n >= 10_000 -> "${n / 1000}k"
    n >= 1_000 -> "%.1fk".format(n / 1000f)
    else -> n.toString()
}

/** Sticky bottom menu with compact icons and an unread badge on Study Hub. */
@Composable
private fun BottomNav(
    activeTab: String?,
    unreadTotal: Int,
    onSelect: (String) -> Unit
) {
    val sound = LocalSoundFx.current
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(58.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                topTabs.forEach { tab ->
                    val selected = tab.route == activeTab
                    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 120.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                sound?.play(Sfx.TAP, 0.4f)
                                onSelect(tab.route)
                            }
                            .padding(vertical = 4.dp)
                            .testTag("nav_tab_${tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box {
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                                    .padding(horizontal = 14.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = null,
                                    tint = color,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            if (tab.route == Routes.STUDY_HUB) {
                                CountBadge(unreadTotal, Modifier.align(Alignment.TopEnd))
                            }
                        }
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            color = color,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBanner(text: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.inverseSurface,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = 6.dp,
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Forum, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(
                text,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
