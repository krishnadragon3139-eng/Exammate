package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.repository.ExamMateRepository
import com.example.ui.components.EditorialTag
import com.example.ui.components.HairlineDivider
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EcosystemHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubSection
import com.example.ui.screens.NotebooksScreen
import com.example.ui.screens.StudyHubScreen
import com.example.ui.screens.UnconfiguredFirebaseScreen
import com.example.ui.screens.studio.MediaStudioScreen
import com.example.ui.theme.ExamMateTheme
import com.example.ui.viewmodel.ExamMateViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class MainTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    CHAT(R.string.nav_chat, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chat"),
    NOTEBOOKS(R.string.nav_notebooks, Icons.Filled.AutoStories, Icons.Outlined.AutoStories, "nav_notebooks"),
    STUDIO(R.string.nav_studio, Icons.Filled.MovieCreation, Icons.Outlined.MovieCreation, "nav_studio"),
    STUDY(R.string.nav_study, Icons.Filled.Quiz, Icons.Outlined.Quiz, "nav_study"),
    HUB(R.string.nav_hub, Icons.Filled.Apps, Icons.Outlined.Apps, "nav_hub")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must install Firebase App Check provider before any Firebase / AI Logic call.
        val initResult = configureAppCheck(this, intent)
        enableEdgeToEdge()

        var repoError: String? = null
        val repo = if (initResult.ready && FirebaseApp.getApps(this).isNotEmpty()) {
            try {
                ExamMateRepository(applicationContext)
            } catch (e: Throwable) {
                repoError = "${e.javaClass.simpleName}: ${e.message ?: "repository init failed"}"
                null
            }
        } else null

        val diagnosticError = initResult.error ?: repoError

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()

            if (!initResult.ready || repo == null) {
                val snackbarHostState = remember { SnackbarHostState() }
                ExamMateTheme(themeMode = "LIGHT") {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            UnconfiguredFirebaseScreen(
                                initError = diagnosticError,
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }
                            )
                        }
                    }
                }
                return@setContent
            }

            val credentialManager = remember(context) { CredentialManager.create(context) }

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var autoSignInAttempted by remember { mutableStateOf(false) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            LaunchedEffect(Unit) {
                if (!autoSignInAttempted && Firebase.auth.currentUser == null) {
                    autoSignInAttempted = true
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                        onUnauthenticated = {},
                        scope = scope
                    )
                }
            }

            val signedInUser = currentUser
            if (signedInUser == null) {
                ExamMateTheme(themeMode = "LIGHT") {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        AuthScreen(
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
                        )
                    }
                }
            } else {
                val uid = signedInUser.uid
                key(uid) {
                    val vm: ExamMateViewModel = viewModel(
                        key = uid,
                        factory = ExamMateViewModel.factory(
                            uid = uid,
                            displayName = signedInUser.displayName ?: "Scholar",
                            repo = repo
                        )
                    )
                    val profile by vm.profile.collectAsStateWithLifecycle()

                    ExamMateTheme(themeMode = profile.themeMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        ) {
                            ExamMateAppShell(
                                vm = vm,
                                userEmail = signedInUser.email,
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = { currentUser = null }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamMateAppShell(
    vm: ExamMateViewModel,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val activeConvId by vm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val activeModeId by vm.activeChatMode.collectAsStateWithLifecycle()
    val chatBusy by vm.chatBusy.collectAsStateWithLifecycle()
    val streamingChatText by vm.streamingChatText.collectAsStateWithLifecycle()
    val chatError by vm.chatError.collectAsStateWithLifecycle()

    val notebooks by vm.notebooks.collectAsStateWithLifecycle()
    val activeNotebookId by vm.activeNotebookId.collectAsStateWithLifecycle()
    val activeSources by vm.activeSources.collectAsStateWithLifecycle()
    val activeOutputs by vm.activeOutputs.collectAsStateWithLifecycle()
    val notebookBusy by vm.notebookBusy.collectAsStateWithLifecycle()
    val notebookAnswer by vm.notebookAnswer.collectAsStateWithLifecycle()
    val notebookCitations by vm.notebookCitations.collectAsStateWithLifecycle()

    val flashcards by vm.flashcards.collectAsStateWithLifecycle()
    val quizzes by vm.quizzes.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val memories by vm.memories.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val youtubeItems by vm.youtubeItems.collectAsStateWithLifecycle()

    val toolBusy by vm.toolBusy.collectAsStateWithLifecycle()
    val toolResult by vm.toolResult.collectAsStateWithLifecycle()
    val quizBusy by vm.quizBusy.collectAsStateWithLifecycle()
    val quizState by vm.quizState.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var studyInitialTab by remember { mutableIntStateOf(0) }
    var hubSection by remember { mutableStateOf(HubSection.MENU) }
    var sidebarCollapsed by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeSnackbar()
        }
    }

    val navigateToTab: (MainTab) -> Unit = { tab ->
        currentTab = tab
        if (tab != MainTab.HUB) hubSection = HubSection.MENU
        scope.launch { drawerState.close() }
    }

    val navigateToHub: (HubSection) -> Unit = { target ->
        hubSection = target
        currentTab = MainTab.HUB
        scope.launch { drawerState.close() }
    }

    val sidebarContent: @Composable (Boolean, () -> Unit) -> Unit = { collapsed, onToggle ->
        EditorialSidebarContent(
            currentTab = currentTab,
            currentHubSection = hubSection,
            collapsed = collapsed,
            displayName = profile.name.ifBlank { "Scholar" },
            userEmail = userEmail,
            onToggleCollapse = onToggle,
            onSelectTab = navigateToTab,
            onSelectHubSection = navigateToHub,
            onSignOut = {
                scope.launch { drawerState.close() }
                onSignOut()
            }
        )
    }

    val mainContentPane: @Composable () -> Unit = {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth()
                    .widthIn(max = 740.dp)
            ) {
                when (currentTab) {
                    MainTab.HOME -> HomeScreen(
                        profile = profile,
                        notebooks = notebooks,
                        flashcards = flashcards,
                        quizzes = quizzes,
                        tasks = tasks,
                        sessions = sessions,
                        onOpenChat = { navigateToTab(MainTab.CHAT) },
                        onOpenNotebooks = { navigateToTab(MainTab.NOTEBOOKS) },
                        onOpenStudy = {
                            studyInitialTab = 2
                            navigateToTab(MainTab.STUDY)
                        },
                        onOpenGoogleApps = { navigateToHub(HubSection.GOOGLE_APPS) },
                        onToggleTask = { vm.toggleTask(it.id, !it.completed) }
                    )

                    MainTab.CHAT -> AiChatScreen(
                        conversations = conversations,
                        activeConversationId = activeConvId,
                        messages = activeMessages,
                        activeModeId = activeModeId,
                        defaultModelLabel = profile.defaultModel,
                        isBusy = chatBusy,
                        streamingText = streamingChatText,
                        chatError = chatError,
                        activeSourceCount = activeSources.size,
                        onSelectMode = vm::setChatMode,
                        onNewChat = vm::startNewChat,
                        onSelectConversation = vm::selectConversation,
                        onTogglePin = vm::togglePinConversation,
                        onDeleteConversation = vm::deleteConversation,
                        onSendMessage = vm::sendChatMessage,
                        onDismissError = vm::clearChatError,
                        onNotify = vm::showMessage
                    )

                    MainTab.NOTEBOOKS -> NotebooksScreen(
                        notebooks = notebooks,
                        activeNotebookId = activeNotebookId,
                        sources = activeSources,
                        outputs = activeOutputs,
                        isBusy = notebookBusy,
                        answerText = notebookAnswer,
                        citations = notebookCitations,
                        onSelectNotebook = vm::selectNotebook,
                        onCreateNotebook = vm::createNotebook,
                        onDeleteNotebook = vm::deleteNotebook,
                        onAddSource = vm::addSource,
                        onDeleteSource = vm::deleteSource,
                        onAskNotebook = vm::askNotebook,
                        onGenerateOutput = vm::generateNotebookOutput,
                        onDeleteOutput = vm::deleteNotebookOutput,
                        onBuildFlashcards = { vm.buildFlashcardsFromNotebook(it) },
                        onLaunchQuiz = { vm.launchQuizFromNotebook(it) },
                        onOpenStudyQuizTab = {
                            studyInitialTab = 2
                            navigateToTab(MainTab.STUDY)
                        },
                        onNotify = vm::showMessage
                    )

                    MainTab.STUDIO -> MediaStudioScreen(
                        notebooks = notebooks,
                        activeNotebookId = activeNotebookId,
                        activeSources = activeSources,
                        onSelectNotebook = vm::selectNotebook,
                        onSaveNoteToNotebook = { nbId, title, content ->
                            vm.addSource(nbId, title, "TEXT", content, null)
                        },
                        onNotify = vm::showMessage
                    )

                    MainTab.STUDY -> StudyHubScreen(
                        initialTab = studyInitialTab,
                        notebooks = notebooks,
                        flashcards = flashcards,
                        quizzes = quizzes,
                        toolBusy = toolBusy,
                        toolResult = toolResult,
                        quizBusy = quizBusy,
                        quizState = quizState,
                        onRunTool = vm::runStudyTool,
                        onAddFlashcard = { t, s, q, a -> vm.addFlashcard(t, s, q, a) },
                        onGenerateFlashcards = { t, s, n -> vm.generateFlashcards(t, s, n) },
                        onMarkFlashcard = vm::markFlashcard,
                        onDeleteFlashcard = vm::deleteFlashcard,
                        onStartQuiz = { t, s, nbId -> vm.startTopicQuiz(t, s, nbId) },
                        onSelectQuizAnswer = vm::selectQuizAnswer,
                        onNextQuestion = vm::nextQuizQuestion,
                        onPrevQuestion = vm::prevQuizQuestion,
                        onSubmitQuiz = vm::submitQuiz,
                        onCloseQuiz = vm::closeQuiz
                    )

                    MainTab.HUB -> EcosystemHubScreen(
                        section = hubSection,
                        onNavigate = { hubSection = it },
                        profile = profile,
                        userEmail = userEmail,
                        projects = projects,
                        tasks = tasks,
                        notebooks = notebooks,
                        youtubeItems = youtubeItems,
                        sessions = sessions,
                        quizzes = quizzes,
                        memories = memories,
                        onSaveProfile = vm::updateProfile,
                        onSetThemeMode = vm::setThemeMode,
                        onSetDefaultModel = vm::setDefaultModel,
                        onToggleMemory = vm::toggleMemoryEnabled,
                        onSignOut = onSignOut,
                        onAddProject = vm::addProject,
                        onDeleteProject = vm::deleteProject,
                        onAddTask = vm::addTask,
                        onToggleTask = vm::toggleTask,
                        onDeleteTask = vm::deleteTask,
                        onAddYoutube = vm::addYoutubeItem,
                        onSummarizeYoutube = vm::summarizeYoutubeItem,
                        onSendYoutubeToNotebook = vm::sendYoutubeToNotebook,
                        onDeleteYoutube = vm::deleteYoutubeItem,
                        onLogSession = vm::logStudySession,
                        onAddMemory = vm::addMemory,
                        onDeleteMemory = vm::deleteMemory
                    )
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 760.dp

        if (isWide) {
            val animatedWidth by animateDpAsState(
                targetValue = if (sidebarCollapsed) 68.dp else 236.dp,
                animationSpec = tween(durationMillis = 180),
                label = "sidebar_width"
            )
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(animatedWidth)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        sidebarContent(sidebarCollapsed) {
                            sidebarCollapsed = !sidebarCollapsed
                        }
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        mainContentPane()
                    }
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                scrimColor = Color.Black.copy(alpha = 0.28f),
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.width(268.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        drawerTonalElevation = 0.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        ) {
                            sidebarContent(false) {
                                scope.launch { drawerState.close() }
                            }
                        }
                    }
                }
            ) {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("sidebar_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Menu,
                                        contentDescription = "Open navigation sidebar",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                Text(
                                    text = if (currentTab == MainTab.HUB && hubSection != HubSection.MENU) {
                                        hubSection.title
                                    } else {
                                        stringResource(currentTab.labelRes)
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                EditorialTag(
                                    text = "V100",
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                            }
                            HairlineDivider()
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        mainContentPane()
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialSidebarContent(
    currentTab: MainTab,
    currentHubSection: HubSection,
    collapsed: Boolean,
    displayName: String,
    userEmail: String?,
    onToggleCollapse: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onSelectHubSection: (HubSection) -> Unit,
    onSignOut: () -> Unit
) {
    val workspaceLinks = listOf(
        Triple(HubSection.PROJECTS, "Projects", Icons.Outlined.Folder),
        Triple(HubSection.TASKS, "Tasks", Icons.Outlined.TaskAlt),
        Triple(HubSection.YOUTUBE, "YouTube", Icons.Outlined.PlayCircle),
        Triple(HubSection.ANALYTICS, "Analytics", Icons.Outlined.Analytics),
        Triple(HubSection.MEMORY, "Memory", Icons.Outlined.Psychology)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (collapsed) 10.dp else 12.dp, vertical = 12.dp)
    ) {
        // Brand + Collapse toggle
        Row(
            modifier = Modifier.fillMaxWidth().height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.SpaceBetween
        ) {
            if (!collapsed) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.exammate_light_logo_1798462118534),
                        contentDescription = stringResource(R.string.content_desc_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                    )
                    Text(
                        text = "ExamMate",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                    EditorialTag(text = "V100")
                }
            }
            IconButton(
                onClick = onToggleCollapse,
                modifier = Modifier.testTag("sidebar_collapse_button")
            ) {
                Icon(
                    imageVector = if (collapsed) Icons.Outlined.Menu else Icons.Outlined.ChevronLeft,
                    contentDescription = if (collapsed) "Expand sidebar" else "Collapse sidebar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (!collapsed) {
                Text(
                    text = "WORKSPACE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            MainTab.entries.forEach { tab ->
                val label = stringResource(tab.labelRes)
                val selected = currentTab == tab && (tab != MainTab.HUB || currentHubSection == HubSection.MENU || currentHubSection == HubSection.GOOGLE_APPS)
                SidebarRow(
                    label = label,
                    icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    selected = selected,
                    collapsed = collapsed,
                    testTag = tab.testTag,
                    onClick = { onSelectTab(tab) }
                )
            }

            Spacer(Modifier.height(10.dp))
            HairlineDivider(modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(10.dp))

            if (!collapsed) {
                Text(
                    text = "LIBRARY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            workspaceLinks.forEach { (section, label, icon) ->
                SidebarRow(
                    label = label,
                    icon = icon,
                    selected = currentTab == MainTab.HUB && currentHubSection == section,
                    collapsed = collapsed,
                    testTag = "sidebar_${section.name.lowercase()}",
                    onClick = { onSelectHubSection(section) }
                )
            }
        }

        HairlineDivider(modifier = Modifier.padding(vertical = 8.dp))

        SidebarRow(
            label = "Settings",
            icon = Icons.Outlined.Settings,
            selected = currentTab == MainTab.HUB && currentHubSection == HubSection.SETTINGS,
            collapsed = collapsed,
            testTag = "sidebar_settings",
            onClick = { onSelectHubSection(HubSection.SETTINGS) }
        )

        if (!collapsed) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.firstOrNull()?.uppercase() ?: "S",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onSignOut) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign out",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            IconButton(
                onClick = onSignOut,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign out",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SidebarRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    collapsed: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
    val border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null
    val fg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = border,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (collapsed) 0.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(19.dp),
                tint = fg
            )
            if (!collapsed) {
                Spacer(Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
