package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ExamMateDatabase
import com.example.data.local.LocalExamMateRepository
import com.example.ui.screens.AiChatScreen
import com.example.ui.screens.EcosystemHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubSection
import com.example.ui.screens.NotebooksScreen
import com.example.ui.screens.StudyHubScreen
import com.example.ui.theme.ExamMateTheme
import com.example.ui.theme.examMateBackgroundBrush
import com.example.ui.viewmodel.ExamMateViewModel

private enum class MainTab(
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Default.Home, "nav_home"),
    CHAT(R.string.nav_chat, Icons.AutoMirrored.Filled.Chat, "nav_chat"),
    NOTEBOOKS(R.string.nav_notebooks, Icons.Default.AutoStories, "nav_notebooks"),
    STUDY(R.string.nav_study, Icons.Default.Quiz, "nav_study"),
    HUB(R.string.nav_hub, Icons.Default.Apps, "nav_hub")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = ExamMateDatabase.getInstance(applicationContext)
        val repo = LocalExamMateRepository(db.dao())

        setContent {
            val vm: ExamMateViewModel = viewModel(factory = ExamMateViewModel.factory(repo))
            val profile by vm.profile.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val isDark = when (profile.themeMode.uppercase()) {
                "DARK" -> true
                "SYSTEM" -> systemDark
                else -> false
            }

            ExamMateTheme(themeMode = profile.themeMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(examMateBackgroundBrush(isDark))
                ) {
                    ExamMateAppShell(vm = vm)
                }
            }
        }
    }
}

@Composable
private fun ExamMateAppShell(vm: ExamMateViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val activeConvId by vm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()
    val activeModeId by vm.activeChatMode.collectAsStateWithLifecycle()
    val chatBusy by vm.chatBusy.collectAsStateWithLifecycle()

    val notebooks by vm.notebooks.collectAsStateWithLifecycle()
    val activeNotebookId by vm.activeNotebookId.collectAsStateWithLifecycle()
    val activeSources by vm.activeSources.collectAsStateWithLifecycle()
    val allSources by vm.allSources.collectAsStateWithLifecycle()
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
    val quizState by vm.quizState.collectAsStateWithLifecycle()
    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var studyInitialTab by remember { mutableIntStateOf(0) }
    var hubSection by remember { mutableStateOf(HubSection.MENU) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.consumeSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        tonalElevation = 4.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = {
                                    currentTab = tab
                                    if (tab != MainTab.HUB) hubSection = HubSection.MENU
                                },
                                icon = { Icon(tab.icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = {
                                    currentTab = tab
                                    if (tab != MainTab.HUB) hubSection = HubSection.MENU
                                },
                                icon = { Icon(tab.icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        MainTab.HOME -> HomeScreen(
                            profile = profile,
                            notebooks = notebooks,
                            flashcards = flashcards,
                            quizzes = quizzes,
                            tasks = tasks,
                            sessions = sessions,
                            onOpenChat = { currentTab = MainTab.CHAT },
                            onOpenNotebooks = { currentTab = MainTab.NOTEBOOKS },
                            onOpenStudy = {
                                studyInitialTab = 2
                                currentTab = MainTab.STUDY
                            },
                            onOpenGoogleApps = {
                                hubSection = HubSection.GOOGLE_APPS
                                currentTab = MainTab.HUB
                            },
                            onToggleTask = { vm.toggleTask(it.id, !it.completed) }
                        )

                        MainTab.CHAT -> AiChatScreen(
                            conversations = conversations,
                            activeConversationId = activeConvId,
                            messages = activeMessages,
                            activeModeId = activeModeId,
                            isBusy = chatBusy,
                            indexedSourceCount = allSources.size,
                            onSelectMode = vm::setChatMode,
                            onNewChat = vm::startNewChat,
                            onSelectConversation = vm::selectConversation,
                            onTogglePin = vm::togglePinConversation,
                            onDeleteConversation = vm::deleteConversation,
                            onSendMessage = vm::sendChatMessage,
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
                                currentTab = MainTab.STUDY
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
                            projects = projects,
                            tasks = tasks,
                            notebooks = notebooks,
                            youtubeItems = youtubeItems,
                            sessions = sessions,
                            quizzes = quizzes,
                            memories = memories,
                            onSaveProfile = vm::updateProfile,
                            onSetThemeMode = vm::setThemeMode,
                            onToggleMemory = vm::toggleMemoryEnabled,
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
    }
}
