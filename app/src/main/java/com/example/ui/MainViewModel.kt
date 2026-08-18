package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioOverviewManager
import com.example.data.local.AppDatabase
import com.example.data.local.entity.*
import com.example.data.model.ProcessingStatus
import com.example.data.model.SourceType
import com.example.data.model.StudioToolType
import com.example.data.network.*
import com.example.data.repository.*
import com.example.data.retrieval.SourceRetrievalEngine
import com.example.domain.DocumentParser
import com.example.ui.navigation.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val retrievalEngine = SourceRetrievalEngine()
    private val preferencesRepository = UserPreferencesRepository(application)
    private val geminiApiClient = GeminiApiClient()
    private val documentParser = DocumentParser(application, geminiApiClient)
    private val webExtractor = WebExtractor()
    private val youTubeHelper = YouTubeTranscriptHelper()
    val audioOverviewManager = AudioOverviewManager(application)

    val notebookRepository = NotebookRepository(
        database.notebookDao(),
        database.sourceDao(),
        database.noteDao(),
        database.chatDao(),
        database.studioDao()
    )
    val sourceRepository = SourceRepository(
        database.sourceDao(),
        database.notebookDao(),
        retrievalEngine
    )
    val chatRepository = ChatRepository(database.chatDao(), database.notebookDao())
    val noteRepository = NoteRepository(database.noteDao(), database.notebookDao())
    val studioRepository = StudioRepository(database.studioDao(), database.notebookDao())
    val searchRepository = SearchRepository(database.searchDao())

    // UI Navigation State
    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    // Notebook Detail State
    private val _activeNotebookId = MutableStateFlow<Long?>(null)
    val activeNotebookId: StateFlow<Long?> = _activeNotebookId.asStateFlow()

    val currentNotebook: StateFlow<NotebookEntity?> = _activeNotebookId.flatMapLatest { id ->
        if (id == null) flowOf(null) else notebookRepository.getNotebook(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val currentSources: StateFlow<List<SourceEntity>> = _activeNotebookId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else sourceRepository.getSourcesForNotebook(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentNotes: StateFlow<List<NoteEntity>> = _activeNotebookId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else noteRepository.getNotes(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val currentMessages: StateFlow<List<ChatMessageEntity>> = _activeConversationId.flatMapLatest { convId ->
        if (convId == null) flowOf(emptyList()) else chatRepository.getMessages(convId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentArtifacts: StateFlow<List<StudioArtifactEntity>> = _activeNotebookId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else studioRepository.getArtifacts(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentQuizzes: StateFlow<List<QuizEntity>> = _activeNotebookId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else studioRepository.getQuizzes(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentFlashcards: StateFlow<List<FlashcardSetEntity>> = _activeNotebookId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else studioRepository.getFlashcards(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected sources filter for scoping
    private val _selectedSourceIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedSourceIds: StateFlow<Set<Long>> = _selectedSourceIds.asStateFlow()

    // Single item views
    private val _previewSourceId = MutableStateFlow<Long?>(null)
    val previewSource: StateFlow<SourceEntity?> = _previewSourceId.flatMapLatest { id ->
        if (id == null) flowOf(null) else sourceRepository.getSource(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _activeQuizId = MutableStateFlow<Long?>(null)
    private val _activeQuiz = MutableStateFlow<QuizEntity?>(null)
    val activeQuiz: StateFlow<QuizEntity?> = _activeQuiz.asStateFlow()

    private val _activeFlashcardSetId = MutableStateFlow<Long?>(null)
    private val _activeFlashcardSet = MutableStateFlow<FlashcardSetEntity?>(null)
    val activeFlashcardSet: StateFlow<FlashcardSetEntity?> = _activeFlashcardSet.asStateFlow()

    // Global Search State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow(SearchResults(emptyList(), emptyList(), emptyList(), emptyList()))
    val searchResults: StateFlow<SearchResults> = _searchResults.asStateFlow()

    // Loading & Network States
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    // Preferences
    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.preferences

    init {
        // Observe preferences to sync with GeminiApiClient
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                geminiApiClient.updateConfig(prefs.customApiKey, prefs.selectedModel)
                audioOverviewManager.setPlaybackSpeed(prefs.ttsSpeed)
            }
        }
    }

    // Navigation
    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
        when (screen) {
            is Screen.NotebookDetail -> {
                _activeNotebookId.value = screen.notebookId
                viewModelScope.launch {
                    val convs = chatRepository.getConversations(screen.notebookId).first()
                    if (convs.isNotEmpty()) {
                        _activeConversationId.value = convs.first().id
                    } else {
                        val newConvId = chatRepository.createConversation(screen.notebookId)
                        _activeConversationId.value = newConvId
                    }
                }
            }
            is Screen.SourcePreview -> {
                _previewSourceId.value = screen.sourceId
            }
            is Screen.QuizPlay -> {
                _activeQuizId.value = screen.quizId
                viewModelScope.launch {
                    _activeQuiz.value = studioRepository.getQuiz(screen.quizId)
                }
            }
            is Screen.FlashcardsPlay -> {
                _activeFlashcardSetId.value = screen.setId
                viewModelScope.launch {
                    _activeFlashcardSet.value = studioRepository.getFlashcardSet(screen.setId)
                }
            }
            else -> {}
        }
    }

    fun navigateBack() {
        when (val screen = _currentScreen.value) {
            is Screen.SourcePreview, is Screen.QuizPlay, is Screen.FlashcardsPlay -> {
                val nbId = _activeNotebookId.value
                if (nbId != null) {
                    _currentScreen.value = Screen.NotebookDetail(nbId)
                } else {
                    _currentScreen.value = Screen.Home
                }
            }
            is Screen.NotebookDetail, is Screen.GlobalSearch, is Screen.Settings -> {
                _currentScreen.value = Screen.Home
            }
            else -> {}
        }
    }

    // Notebooks
    fun createNotebook(title: String, description: String, emoji: String) {
        viewModelScope.launch {
            val id = notebookRepository.createNotebook(title, description, emoji)
            navigateTo(Screen.NotebookDetail(id))
        }
    }

    fun renameNotebook(title: String, emoji: String) {
        val id = _activeNotebookId.value ?: return
        viewModelScope.launch {
            val current = currentNotebook.value ?: return@launch
            notebookRepository.updateNotebook(id, title, current.description, emoji, current.colorHex)
        }
    }

    fun duplicateNotebook() {
        val id = _activeNotebookId.value ?: return
        viewModelScope.launch {
            val newId = notebookRepository.duplicateNotebook(id)
            if (newId > 0) {
                navigateTo(Screen.NotebookDetail(newId))
            }
        }
    }

    fun deleteCurrentNotebook() {
        val id = _activeNotebookId.value ?: return
        viewModelScope.launch {
            notebookRepository.deleteNotebook(id)
            _currentScreen.value = Screen.Home
        }
    }

    // Sources Management
    fun toggleSourceSelection(sourceId: Long) {
        val current = _selectedSourceIds.value.toMutableSet()
        if (current.contains(sourceId)) current.remove(sourceId) else current.add(sourceId)
        _selectedSourceIds.value = current
    }

    fun selectAllSources() {
        _selectedSourceIds.value = currentSources.value.map { it.id }.toSet()
    }

    fun clearSourceSelection() {
        _selectedSourceIds.value = emptySet()
    }

    fun addFileSource(uri: Uri, type: SourceType) {
        val notebookId = _activeNotebookId.value ?: return
        viewModelScope.launch {
            val sourceId = sourceRepository.addSource(
                notebookId = notebookId,
                title = "Importing file...",
                type = type,
                uriOrUrl = uri.toString(),
                status = ProcessingStatus.PROCESSING
            )

            val parseResult = documentParser.parseUri(uri, type)
            parseResult.fold(
                onSuccess = { parsed ->
                    sourceRepository.renameSource(sourceId, parsed.title)
                    sourceRepository.updateSourceContent(
                        sourceId = sourceId,
                        processedContent = parsed.textContent,
                        status = ProcessingStatus.READY
                    )
                },
                onFailure = { error ->
                    sourceRepository.updateSourceContent(
                        sourceId = sourceId,
                        processedContent = "",
                        status = ProcessingStatus.FAILED,
                        errorMessage = error.message ?: "Failed to process document"
                    )
                }
            )
        }
    }

    fun addUrlSource(url: String, isYouTube: Boolean) {
        val notebookId = _activeNotebookId.value ?: return
        viewModelScope.launch {
            if (isYouTube) {
                val sourceId = sourceRepository.addSource(
                    notebookId = notebookId,
                    title = "Importing YouTube...",
                    type = SourceType.YOUTUBE,
                    uriOrUrl = url,
                    status = ProcessingStatus.PROCESSING
                )

                val result = youTubeHelper.fetchVideoDetails(url)
                result.fold(
                    onSuccess = { yt ->
                        sourceRepository.renameSource(sourceId, yt.title)
                        sourceRepository.updateSourceContent(
                            sourceId = sourceId,
                            processedContent = yt.transcriptText,
                            status = ProcessingStatus.READY
                        )
                    },
                    onFailure = { err ->
                        sourceRepository.updateSourceContent(
                            sourceId = sourceId,
                            processedContent = "",
                            status = ProcessingStatus.FAILED,
                            errorMessage = err.message ?: "Failed to load YouTube video details"
                        )
                    }
                )
            } else {
                val sourceId = sourceRepository.addSource(
                    notebookId = notebookId,
                    title = "Importing Webpage...",
                    type = SourceType.WEBSITE,
                    uriOrUrl = url,
                    status = ProcessingStatus.PROCESSING
                )

                val result = webExtractor.extract(url)
                result.fold(
                    onSuccess = { web ->
                        sourceRepository.renameSource(sourceId, web.title)
                        sourceRepository.updateSourceContent(
                            sourceId = sourceId,
                            processedContent = web.text,
                            status = ProcessingStatus.READY
                        )
                    },
                    onFailure = { err ->
                        sourceRepository.updateSourceContent(
                            sourceId = sourceId,
                            processedContent = "",
                            status = ProcessingStatus.FAILED,
                            errorMessage = err.message ?: "Failed to extract web content"
                        )
                    }
                )
            }
        }
    }

    fun addPasteSource(title: String, content: String) {
        val notebookId = _activeNotebookId.value ?: return
        viewModelScope.launch {
            sourceRepository.addSource(
                notebookId = notebookId,
                title = title,
                type = SourceType.PASTE,
                rawContent = content,
                processedContent = content,
                status = ProcessingStatus.READY
            )
        }
    }

    fun renameSource(sourceId: Long, newTitle: String) {
        viewModelScope.launch {
            sourceRepository.renameSource(sourceId, newTitle)
        }
    }

    fun deleteSource(sourceId: Long) {
        viewModelScope.launch {
            sourceRepository.deleteSource(sourceId)
            if (_previewSourceId.value == sourceId) {
                navigateBack()
            }
        }
    }

    // Grounded Chat with Citations
    fun sendChatMessage(userQuery: String) {
        val notebookId = _activeNotebookId.value ?: return
        val convId = _activeConversationId.value ?: return
        if (userQuery.isBlank() || _isGenerating.value) return

        viewModelScope.launch {
            chatRepository.saveMessage(notebookId, convId, role = "user", content = userQuery)
            _isGenerating.value = true

            val allSources = currentSources.value
            val selectedIds = _selectedSourceIds.value
            val activeSources = if (selectedIds.isEmpty()) allSources else allSources.filter { selectedIds.contains(it.id) }

            val chunks = if (selectedIds.isEmpty()) {
                sourceRepository.getAllChunksForNotebook(notebookId)
            } else {
                sourceRepository.getChunksForSources(selectedIds.toList())
            }

            if (activeSources.isEmpty() || chunks.isEmpty()) {
                chatRepository.saveMessage(
                    notebookId = notebookId,
                    conversationId = convId,
                    role = "model",
                    content = "Please add or select at least one source so I can ground answers in your research material."
                )
                _isGenerating.value = false
                return@launch
            }

            val retrievalResult = retrievalEngine.retrieveRelevantContext(userQuery, activeSources, chunks)

            val systemInstruction = """
                You are Manula Notebook, an AI research and study assistant.
                Answer the user's question accurately and strictly based on the provided SOURCE MATERIALS below.
                
                CRITICAL CITATION RULES:
                1. Cite every factual assertion using brackets containing the source number, for example [1], [2].
                2. Use ONLY the source numbers provided in the context blocks. Do not invent citations.
                3. If the sources do not contain sufficient information to answer the question, state clearly what is found and note what is missing.
                4. Maintain a clear, objective, and academic tone.
            """.trimIndent()

            val prompt = """
                === SOURCE MATERIALS ===
                ${retrievalResult.formattedContext}
                
                === RESEARCH QUESTION ===
                $userQuery
            """.trimIndent()

            val geminiResult = geminiApiClient.generateContent(
                contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt)))),
                systemInstruction = systemInstruction
            )

            geminiResult.fold(
                onSuccess = { responseText ->
                    val usedCitations = retrievalEngine.extractUsedCitations(responseText, retrievalResult.citationMap)
                    val citationsJsonArray = JSONArray()
                    usedCitations.forEach { c ->
                        val obj = JSONObject()
                        obj.put("index", c.index)
                        obj.put("sourceId", c.sourceId)
                        obj.put("sourceTitle", c.sourceTitle)
                        obj.put("pageOrSection", c.pageOrSection)
                        obj.put("excerpt", c.excerpt)
                        citationsJsonArray.put(obj)
                    }

                    chatRepository.saveMessage(
                        notebookId = notebookId,
                        conversationId = convId,
                        role = "model",
                        content = responseText,
                        citationsJson = citationsJsonArray.toString()
                    )
                },
                onFailure = { error ->
                    chatRepository.saveMessage(
                        notebookId = notebookId,
                        conversationId = convId,
                        role = "model",
                        content = "Unable to generate answer: ${error.message ?: "Unknown error"}. Check your network connection or API key in Settings.",
                        isError = true
                    )
                }
            )

            _isGenerating.value = false
        }
    }

    fun clearChat() {
        val convId = _activeConversationId.value ?: return
        viewModelScope.launch {
            chatRepository.clearMessages(convId)
        }
    }

    // Notes
    fun createNote(title: String, content: String, tags: String = "") {
        val notebookId = _activeNotebookId.value ?: return
        viewModelScope.launch {
            noteRepository.createNote(notebookId, title, content, tags)
        }
    }

    fun updateNote(id: Long, title: String, content: String, isPinned: Boolean, tags: String = "") {
        viewModelScope.launch {
            noteRepository.updateNote(id, title, content, isPinned, tags)
        }
    }

    fun togglePinNote(id: Long) {
        viewModelScope.launch {
            noteRepository.togglePin(id)
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            noteRepository.deleteNote(id)
        }
    }

    fun generateAiNotes(promptInstruction: String) {
        val notebookId = _activeNotebookId.value ?: return
        viewModelScope.launch {
            _isGenerating.value = true
            val chunks = sourceRepository.getAllChunksForNotebook(notebookId)
            val contextText = chunks.take(8).joinToString("\n\n") { it.chunkContent }

            val prompt = """
                Based on these source materials, please execute this note creation instruction:
                $promptInstruction
                
                Materials:
                $contextText
            """.trimIndent()

            val result = geminiApiClient.generateContent(
                contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt))))
            )

            result.onSuccess { generatedContent ->
                noteRepository.createNote(
                    notebookId = notebookId,
                    title = "AI Synthesis: ${promptInstruction.take(30)}...",
                    content = generatedContent,
                    tags = "ai_generated"
                )
            }
            _isGenerating.value = false
        }
    }

    // Studio Tools
    fun runStudioTool(toolType: StudioToolType) {
        val notebookId = _activeNotebookId.value ?: return
        viewModelScope.launch {
            _isGenerating.value = true
            val chunks = sourceRepository.getAllChunksForNotebook(notebookId)
            val contextText = chunks.take(10).joinToString("\n\n") { it.chunkContent }

            val toolPrompt = when (toolType) {
                StudioToolType.SUMMARY -> "Provide an executive summary of these research materials with clear thematic sections and high-level findings."
                StudioToolType.STUDY_GUIDE -> "Create a comprehensive study guide complete with core concepts, review questions, learning objectives, and memory aids."
                StudioToolType.FAQ -> "Generate a Frequently Asked Questions (FAQ) document containing the 6 most important questions and detailed answers from these materials."
                StudioToolType.BRIEFING -> "Generate a formal briefing document suitable for stakeholders or researchers, summarizing background, key insights, and actionable conclusions."
                StudioToolType.KEY_POINTS -> "Extract and bullet-point the essential key takeaways, data points, and facts."
                StudioToolType.TIMELINE -> "Construct a chronological timeline or structured conceptual evolution of the events/findings described in these materials."
                StudioToolType.GLOSSARY -> "Generate a technical glossary defining all key terms, jargon, acronyms, and specialized concepts."
                StudioToolType.AUDIO_OVERVIEW -> "Generate an engaging, natural-sounding spoken audio overview narrative explaining the main discoveries and insights for a listener."
            }

            val result = geminiApiClient.generateContent(
                contents = listOf(
                    GeminiContent(
                        role = "user",
                        parts = listOf(
                            GeminiPart(text = "$toolPrompt\n\n=== SOURCE MATERIALS ===\n$contextText")
                        )
                    )
                )
            )

            result.fold(
                onSuccess = { content ->
                    studioRepository.saveArtifact(
                        notebookId = notebookId,
                        toolType = toolType,
                        title = "${toolType.displayName} (${System.currentTimeMillis() % 1000})",
                        content = content
                    )

                    if (toolType == StudioToolType.AUDIO_OVERVIEW) {
                        audioOverviewManager.prepareScript(
                            title = "Audio Overview - ${currentNotebook.value?.title ?: "Research"}",
                            script = content
                        )
                    }
                },
                onFailure = { error ->
                    Log.e("MainViewModel", "Studio tool execution failed", error)
                }
            )

            _isGenerating.value = false
        }
    }

    fun generateInteractiveQuiz(difficulty: String, count: Int) {
        val notebookId = _activeNotebookId.value ?: return
        viewModelScope.launch {
            _isGenerating.value = true
            val chunks = sourceRepository.getAllChunksForNotebook(notebookId)
            val contextText = chunks.take(8).joinToString("\n\n") { it.chunkContent }

            val prompt = """
                Generate a $count-question multiple choice practice quiz with difficulty "$difficulty" based strictly on the source materials provided.
                Output MUST be valid JSON conforming to this exact structure (no extra markdown outside the JSON):
                [
                  {
                    "question": "Clear question text?",
                    "options": ["Option A", "Option B", "Option C", "Option D"],
                    "correctOptionIndex": 0,
                    "explanation": "Detailed explanation of why Option A is correct based on the source."
                  }
                ]
                
                Materials:
                $contextText
            """.trimIndent()

            val result = geminiApiClient.generateContent(
                contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt)))),
                config = GeminiGenerationConfig(responseMimeType = "application/json")
            )

            result.onSuccess { jsonStr ->
                try {
                    val cleanJson = jsonStr.replace("```json", "").replace("```", "").trim()
                    val quizId = studioRepository.saveQuiz(
                        notebookId = notebookId,
                        title = "$difficulty Quiz (${currentNotebook.value?.title ?: "Notebook"})",
                        difficulty = difficulty,
                        questionsJson = cleanJson,
                        totalQuestions = count
                    )
                    navigateTo(Screen.QuizPlay(quizId))
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Failed to parse quiz JSON", e)
                }
            }
            _isGenerating.value = false
        }
    }

    fun generateInteractiveFlashcards(count: Int) {
        val notebookId = _activeNotebookId.value ?: return
        viewModelScope.launch {
            _isGenerating.value = true
            val chunks = sourceRepository.getAllChunksForNotebook(notebookId)
            val contextText = chunks.take(8).joinToString("\n\n") { it.chunkContent }

            val prompt = """
                Generate $count flashcards for studying the source materials.
                Output MUST be valid JSON conforming to this exact structure:
                [
                  {
                    "front": "Key Term or Question",
                    "back": "Clear, concise definition or explanation",
                    "hint": "Brief memory clue or context"
                  }
                ]
                
                Materials:
                $contextText
            """.trimIndent()

            val result = geminiApiClient.generateContent(
                contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt)))),
                config = GeminiGenerationConfig(responseMimeType = "application/json")
            )

            result.onSuccess { jsonStr ->
                try {
                    val cleanJson = jsonStr.replace("```json", "").replace("```", "").trim()
                    val setId = studioRepository.saveFlashcardSet(
                        notebookId = notebookId,
                        title = "Flashcard Deck (${currentNotebook.value?.title ?: "Notebook"})",
                        cardsJson = cleanJson,
                        totalCards = count
                    )
                    navigateTo(Screen.FlashcardsPlay(setId))
                } catch (e: Exception) {
                    Log.e("MainViewModel", "Failed to parse flashcards JSON", e)
                }
            }
            _isGenerating.value = false
        }
    }

    fun saveQuizScore(score: Int) {
        val quizId = _activeQuizId.value ?: return
        viewModelScope.launch {
            studioRepository.updateQuizScore(quizId, score)
        }
    }

    fun updateFlashcardProgress(knownCount: Int) {
        val setId = _activeFlashcardSetId.value ?: return
        viewModelScope.launch {
            studioRepository.updateFlashcardProgress(setId, knownCount)
        }
    }

    fun deleteArtifact(id: Long) = viewModelScope.launch { studioRepository.deleteArtifact(id) }
    fun deleteQuiz(id: Long) = viewModelScope.launch { studioRepository.deleteQuiz(id) }
    fun deleteFlashcardSet(id: Long) = viewModelScope.launch { studioRepository.deleteFlashcardSet(id) }

    // Search
    fun search(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = searchRepository.search(query)
        }
    }

    // Settings
    fun saveCustomApiKey(key: String) {
        preferencesRepository.setCustomApiKey(key)
    }

    fun selectModel(model: String) {
        preferencesRepository.setSelectedModel(model)
    }

    fun selectTheme(mode: ThemeMode) {
        preferencesRepository.setThemeMode(mode)
    }

    fun selectTtsSpeed(speed: Float) {
        preferencesRepository.setTtsSpeed(speed)
    }

    fun clearAllData() {
        viewModelScope.launch {
            database.clearAllTables()
            preferencesRepository.clearAllData()
            _currentScreen.value = Screen.Home
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioOverviewManager.release()
    }
}
