package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.home.HomeScreen
import com.example.ui.navigation.Screen
import com.example.ui.notebook.NotebookDetailScreen
import com.example.ui.search.GlobalSearchScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.source.SourcePreviewScreen
import com.example.ui.study.InteractiveFlashcardsScreen
import com.example.ui.study.InteractiveQuizScreen
import com.example.ui.theme.ManulaNotebookTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()

            ManulaNotebookTheme(themeMode = preferences.themeMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ManulaNotebookApp(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun ManulaNotebookApp(viewModel: MainViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val notebooks by viewModel.notebookRepository.allNotebooks.collectAsStateWithLifecycle(initialValue = emptyList())
    val currentNotebook by viewModel.currentNotebook.collectAsStateWithLifecycle()
    val currentSources by viewModel.currentSources.collectAsStateWithLifecycle()
    val selectedSourceIds by viewModel.selectedSourceIds.collectAsStateWithLifecycle()
    val currentMessages by viewModel.currentMessages.collectAsStateWithLifecycle()
    val currentNotes by viewModel.currentNotes.collectAsStateWithLifecycle()
    val currentArtifacts by viewModel.currentArtifacts.collectAsStateWithLifecycle()
    val currentQuizzes by viewModel.currentQuizzes.collectAsStateWithLifecycle()
    val currentFlashcards by viewModel.currentFlashcards.collectAsStateWithLifecycle()
    val previewSource by viewModel.previewSource.collectAsStateWithLifecycle()
    val activeQuiz by viewModel.activeQuiz.collectAsStateWithLifecycle()
    val activeFlashcardSet by viewModel.activeFlashcardSet.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val audioPlayerState by viewModel.audioOverviewManager.playerState.collectAsStateWithLifecycle()
    val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

    var currentTab by remember { mutableIntStateOf(0) }

    // Intercept hardware back button
    BackHandler(enabled = currentScreen !is Screen.Home) {
        viewModel.navigateBack()
    }

    when (val screen = currentScreen) {
        is Screen.Home -> {
            HomeScreen(
                notebooks = notebooks,
                isOffline = isOffline,
                onOpenNotebook = { notebookId ->
                    currentTab = 0
                    viewModel.navigateTo(Screen.NotebookDetail(notebookId))
                },
                onCreateNotebook = { title, desc, emoji ->
                    currentTab = 0
                    viewModel.createNotebook(title, desc, emoji)
                },
                onOpenSearch = { viewModel.navigateTo(Screen.GlobalSearch) },
                onOpenSettings = { viewModel.navigateTo(Screen.Settings) }
            )
        }

        is Screen.NotebookDetail -> {
            NotebookDetailScreen(
                notebook = currentNotebook,
                sources = currentSources,
                selectedSourceIds = selectedSourceIds,
                messages = currentMessages,
                notes = currentNotes,
                artifacts = currentArtifacts,
                quizzes = currentQuizzes,
                flashcardSets = currentFlashcards,
                audioPlayerState = audioPlayerState,
                isGenerating = isGenerating,
                isOffline = isOffline,
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                onBack = { viewModel.navigateBack() },
                // Notebook actions
                onRenameNotebook = { title, emoji -> viewModel.renameNotebook(title, emoji) },
                onDuplicateNotebook = { viewModel.duplicateNotebook() },
                onDeleteNotebook = { viewModel.deleteCurrentNotebook() },
                // Source actions
                onToggleSelectSource = { id -> viewModel.toggleSourceSelection(id) },
                onSelectAllSources = { viewModel.selectAllSources() },
                onClearSourceSelection = { viewModel.clearSourceSelection() },
                onOpenSource = { sourceId -> viewModel.navigateTo(Screen.SourcePreview(sourceId)) },
                onRenameSource = { id, title -> viewModel.renameSource(id, title) },
                onDeleteSource = { id -> viewModel.deleteSource(id) },
                onAddFileSource = { uri, type -> viewModel.addFileSource(uri, type) },
                onAddUrlSource = { url, isYt -> viewModel.addUrlSource(url, isYt) },
                onAddPasteSource = { title, content -> viewModel.addPasteSource(title, content) },
                // Chat actions
                onSendMessage = { query -> viewModel.sendChatMessage(query) },
                onClearChat = { viewModel.clearChat() },
                // Note actions
                onCreateNote = { title, content, tags -> viewModel.createNote(title, content, tags) },
                onUpdateNote = { id, title, content, isPinned, tags -> viewModel.updateNote(id, title, content, isPinned, tags) },
                onTogglePinNote = { id -> viewModel.togglePinNote(id) },
                onDeleteNote = { id -> viewModel.deleteNote(id) },
                onAiGenerateNotes = { prompt -> viewModel.generateAiNotes(prompt) },
                // Studio actions
                onRunStudioTool = { tool -> viewModel.runStudioTool(tool) },
                onGenerateQuiz = { diff, count -> viewModel.generateInteractiveQuiz(diff, count) },
                onGenerateFlashcards = { count -> viewModel.generateInteractiveFlashcards(count) },
                onPlayAudio = { viewModel.audioOverviewManager.play() },
                onPauseAudio = { viewModel.audioOverviewManager.pause() },
                onStopAudio = { viewModel.audioOverviewManager.stop() },
                onAudioSpeedChange = { speed -> viewModel.audioOverviewManager.setPlaybackSpeed(speed) },
                onCloseAudioPlayer = { viewModel.audioOverviewManager.stop() },
                onOpenQuiz = { quizId -> viewModel.navigateTo(Screen.QuizPlay(quizId)) },
                onOpenFlashcards = { setId -> viewModel.navigateTo(Screen.FlashcardsPlay(setId)) },
                onDeleteArtifact = { id -> viewModel.deleteArtifact(id) },
                onDeleteQuiz = { id -> viewModel.deleteQuiz(id) },
                onDeleteFlashcardSet = { id -> viewModel.deleteFlashcardSet(id) }
            )
        }

        is Screen.SourcePreview -> {
            SourcePreviewScreen(
                source = previewSource,
                onBack = { viewModel.navigateBack() },
                onDelete = {
                    val id = previewSource?.id
                    if (id != null) viewModel.deleteSource(id)
                },
                onCreateNoteFromSource = { title, content ->
                    viewModel.createNote(title, content, "from_source")
                    viewModel.navigateBack()
                }
            )
        }

        is Screen.QuizPlay -> {
            InteractiveQuizScreen(
                quiz = activeQuiz,
                onSaveScore = { score -> viewModel.saveQuizScore(score) },
                onBack = { viewModel.navigateBack() }
            )
        }

        is Screen.FlashcardsPlay -> {
            InteractiveFlashcardsScreen(
                flashcardSet = activeFlashcardSet,
                onUpdateProgress = { knownCount -> viewModel.updateFlashcardProgress(knownCount) },
                onBack = { viewModel.navigateBack() }
            )
        }

        is Screen.GlobalSearch -> {
            GlobalSearchScreen(
                results = searchResults,
                query = searchQuery,
                onQueryChange = { q -> viewModel.search(q) },
                onOpenNotebook = { nbId ->
                    currentTab = 0
                    viewModel.navigateTo(Screen.NotebookDetail(nbId))
                },
                onOpenSource = { srcId -> viewModel.navigateTo(Screen.SourcePreview(srcId)) },
                onBack = { viewModel.navigateBack() }
            )
        }

        is Screen.Settings -> {
            SettingsScreen(
                preferences = preferences,
                onSaveApiKey = { key -> viewModel.saveCustomApiKey(key) },
                onSelectModel = { model -> viewModel.selectModel(model) },
                onSelectTheme = { mode -> viewModel.selectTheme(mode) },
                onSelectTtsSpeed = { speed ->
                    viewModel.selectTtsSpeed(speed)
                    viewModel.audioOverviewManager.setPlaybackSpeed(speed)
                },
                onClearAllData = { viewModel.clearAllData() },
                onBack = { viewModel.navigateBack() }
            )
        }
    }
}
