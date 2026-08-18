package com.example.data.repository

import com.example.data.local.dao.*
import com.example.data.local.entity.*
import com.example.data.model.ProcessingStatus
import com.example.data.model.SourceType
import com.example.data.model.StudioToolType
import com.example.data.retrieval.SourceRetrievalEngine
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class NotebookRepository(
    private val notebookDao: NotebookDao,
    private val sourceDao: SourceDao,
    private val noteDao: NoteDao,
    private val chatDao: ChatDao,
    private val studioDao: StudioDao
) {
    val allNotebooks: Flow<List<NotebookEntity>> = notebookDao.getAllNotebooks()

    fun getNotebook(id: Long): Flow<NotebookEntity?> = notebookDao.getNotebookById(id)

    suspend fun getNotebookOnce(id: Long): NotebookEntity? = notebookDao.getNotebookByIdOnce(id)

    suspend fun createNotebook(title: String, description: String = "", emoji: String = "📓", colorHex: String = "#1E88E5"): Long {
        val notebook = NotebookEntity(
            title = title.trim().ifEmpty { "Untitled Notebook" },
            description = description.trim(),
            emoji = emoji,
            colorHex = colorHex
        )
        val id = notebookDao.insertNotebook(notebook)

        // Seed an initial conversation
        chatDao.insertConversation(
            ConversationEntity(
                notebookId = id,
                title = "Research Chat"
            )
        )
        return id
    }

    suspend fun updateNotebook(id: Long, title: String, description: String, emoji: String, colorHex: String) {
        val existing = notebookDao.getNotebookByIdOnce(id) ?: return
        notebookDao.updateNotebook(
            existing.copy(
                title = title.trim().ifEmpty { existing.title },
                description = description.trim(),
                emoji = emoji,
                colorHex = colorHex,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun duplicateNotebook(id: Long): Long {
        val original = notebookDao.getNotebookByIdOnce(id) ?: return 0L
        val newId = notebookDao.insertNotebook(
            original.copy(
                id = 0,
                title = "${original.title} (Copy)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
        )
        // Copy sources
        val sources = sourceDao.getSourcesForNotebookOnce(id)
        for (source in sources) {
            val newSourceId = sourceDao.insertSource(
                source.copy(id = 0, notebookId = newId)
            )
            val chunks = sourceDao.getChunksForSources(listOf(source.id))
            val newChunks = chunks.map { it.copy(id = 0, sourceId = newSourceId, notebookId = newId) }
            sourceDao.insertChunks(newChunks)
        }
        return newId
    }

    suspend fun deleteNotebook(id: Long) {
        notebookDao.deleteNotebook(id)
    }
}

class SourceRepository(
    private val sourceDao: SourceDao,
    private val notebookDao: NotebookDao,
    private val retrievalEngine: SourceRetrievalEngine
) {
    fun getSourcesForNotebook(notebookId: Long): Flow<List<SourceEntity>> =
        sourceDao.getSourcesForNotebook(notebookId)

    suspend fun getSourcesForNotebookOnce(notebookId: Long): List<SourceEntity> =
        sourceDao.getSourcesForNotebookOnce(notebookId)

    fun getSource(id: Long): Flow<SourceEntity?> = sourceDao.getSourceById(id)

    suspend fun getSourceOnce(id: Long): SourceEntity? = sourceDao.getSourceByIdOnce(id)

    fun getSourceCount(notebookId: Long): Flow<Int> = sourceDao.getSourceCount(notebookId)

    suspend fun addSource(
        notebookId: Long,
        title: String,
        type: SourceType,
        uriOrUrl: String = "",
        fileSize: Long = 0L,
        rawContent: String = "",
        processedContent: String = "",
        status: ProcessingStatus = ProcessingStatus.READY,
        errorMessage: String? = null,
        metadataJson: String = ""
    ): Long {
        val source = SourceEntity(
            notebookId = notebookId,
            title = title.trim().ifEmpty { "Source ${System.currentTimeMillis() % 1000}" },
            type = type,
            uriOrUrl = uriOrUrl,
            fileSize = fileSize,
            rawContent = rawContent,
            processedContent = processedContent,
            processingStatus = status,
            errorMessage = errorMessage,
            metadataJson = metadataJson
        )
        val sourceId = sourceDao.insertSource(source)

        if (status == ProcessingStatus.READY && processedContent.isNotBlank()) {
            val chunks = retrievalEngine.chunkSourceText(sourceId, notebookId, processedContent)
            sourceDao.insertChunks(chunks)
        }

        notebookDao.touchNotebook(notebookId)
        return sourceId
    }

    suspend fun updateSourceContent(
        sourceId: Long,
        processedContent: String,
        status: ProcessingStatus,
        errorMessage: String? = null
    ) {
        val existing = sourceDao.getSourceByIdOnce(sourceId) ?: return
        val updated = existing.copy(
            processedContent = processedContent,
            processingStatus = status,
            errorMessage = errorMessage
        )
        sourceDao.updateSource(updated)

        if (status == ProcessingStatus.READY && processedContent.isNotBlank()) {
            sourceDao.deleteChunksForSource(sourceId)
            val chunks = retrievalEngine.chunkSourceText(sourceId, existing.notebookId, processedContent)
            sourceDao.insertChunks(chunks)
        }
        notebookDao.touchNotebook(existing.notebookId)
    }

    suspend fun renameSource(id: Long, newTitle: String) {
        val existing = sourceDao.getSourceByIdOnce(id) ?: return
        sourceDao.updateSource(existing.copy(title = newTitle.trim().ifEmpty { existing.title }))
    }

    suspend fun deleteSource(id: Long) {
        val source = sourceDao.getSourceByIdOnce(id)
        sourceDao.deleteSource(id)
        sourceDao.deleteChunksForSource(id)
        if (source != null) {
            notebookDao.touchNotebook(source.notebookId)
        }
    }

    suspend fun getChunksForSources(sourceIds: List<Long>): List<SourceChunkEntity> {
        return if (sourceIds.isEmpty()) emptyList() else sourceDao.getChunksForSources(sourceIds)
    }

    suspend fun getAllChunksForNotebook(notebookId: Long): List<SourceChunkEntity> {
        return sourceDao.getChunksForNotebook(notebookId)
    }
}

class ChatRepository(
    private val chatDao: ChatDao,
    private val notebookDao: NotebookDao
) {
    fun getConversations(notebookId: Long): Flow<List<ConversationEntity>> =
        chatDao.getConversationsForNotebook(notebookId)

    fun getMessages(conversationId: Long): Flow<List<ChatMessageEntity>> =
        chatDao.getMessagesForConversation(conversationId)

    suspend fun createConversation(notebookId: Long, title: String = "New Chat"): Long {
        return chatDao.insertConversation(
            ConversationEntity(
                notebookId = notebookId,
                title = title
            )
        )
    }

    suspend fun saveMessage(
        notebookId: Long,
        conversationId: Long,
        role: String,
        content: String,
        citationsJson: String = "[]",
        isError: Boolean = false
    ): Long {
        val message = ChatMessageEntity(
            notebookId = notebookId,
            conversationId = conversationId,
            role = role,
            content = content,
            citationsJson = citationsJson,
            isError = isError,
            timestamp = System.currentTimeMillis()
        )
        val id = chatDao.insertMessage(message)
        notebookDao.touchNotebook(notebookId)
        return id
    }

    suspend fun clearMessages(conversationId: Long) {
        chatDao.clearMessagesForConversation(conversationId)
    }

    suspend fun deleteConversation(id: Long) {
        chatDao.deleteConversation(id)
    }
}

class NoteRepository(
    private val noteDao: NoteDao,
    private val notebookDao: NotebookDao
) {
    fun getNotes(notebookId: Long): Flow<List<NoteEntity>> = noteDao.getNotesForNotebook(notebookId)

    fun getNote(id: Long): Flow<NoteEntity?> = noteDao.getNoteById(id)

    suspend fun getNoteOnce(id: Long): NoteEntity? = noteDao.getNoteByIdOnce(id)

    suspend fun createNote(notebookId: Long, title: String, content: String, tags: String = ""): Long {
        val note = NoteEntity(
            notebookId = notebookId,
            title = title.trim().ifEmpty { "Quick Note" },
            content = content.trim(),
            tags = tags
        )
        val id = noteDao.insertNote(note)
        notebookDao.touchNotebook(notebookId)
        return id
    }

    suspend fun updateNote(id: Long, title: String, content: String, isPinned: Boolean, tags: String = "") {
        val existing = noteDao.getNoteByIdOnce(id) ?: return
        noteDao.updateNote(
            existing.copy(
                title = title.trim().ifEmpty { existing.title },
                content = content.trim(),
                isPinned = isPinned,
                tags = tags,
                updatedAt = System.currentTimeMillis()
            )
        )
        notebookDao.touchNotebook(existing.notebookId)
    }

    suspend fun togglePin(id: Long) {
        val existing = noteDao.getNoteByIdOnce(id) ?: return
        noteDao.updateNote(existing.copy(isPinned = !existing.isPinned, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNote(id: Long) {
        val note = noteDao.getNoteByIdOnce(id)
        noteDao.deleteNote(id)
        if (note != null) {
            notebookDao.touchNotebook(note.notebookId)
        }
    }
}

class StudioRepository(
    private val studioDao: StudioDao,
    private val notebookDao: NotebookDao
) {
    fun getArtifacts(notebookId: Long): Flow<List<StudioArtifactEntity>> =
        studioDao.getArtifactsForNotebook(notebookId)

    suspend fun saveArtifact(
        notebookId: Long,
        toolType: StudioToolType,
        title: String,
        content: String,
        audioPath: String? = null
    ): Long {
        val artifact = StudioArtifactEntity(
            notebookId = notebookId,
            toolType = toolType,
            title = title,
            content = content,
            audioPath = audioPath
        )
        val id = studioDao.insertArtifact(artifact)
        notebookDao.touchNotebook(notebookId)
        return id
    }

    suspend fun deleteArtifact(id: Long) = studioDao.deleteArtifact(id)

    // Quizzes
    fun getQuizzes(notebookId: Long): Flow<List<QuizEntity>> = studioDao.getQuizzesForNotebook(notebookId)

    suspend fun getQuiz(id: Long): QuizEntity? = studioDao.getQuizById(id)

    suspend fun saveQuiz(notebookId: Long, title: String, difficulty: String, questionsJson: String, totalQuestions: Int): Long {
        val quiz = QuizEntity(
            notebookId = notebookId,
            title = title,
            difficulty = difficulty,
            questionsJson = questionsJson,
            totalQuestions = totalQuestions
        )
        val id = studioDao.insertQuiz(quiz)
        notebookDao.touchNotebook(notebookId)
        return id
    }

    suspend fun updateQuizScore(id: Long, score: Int) {
        val existing = studioDao.getQuizById(id) ?: return
        val best = maxOf(existing.bestScore, score)
        studioDao.updateQuiz(existing.copy(bestScore = best, isCompleted = true))
    }

    suspend fun deleteQuiz(id: Long) = studioDao.deleteQuiz(id)

    // Flashcards
    fun getFlashcards(notebookId: Long): Flow<List<FlashcardSetEntity>> =
        studioDao.getFlashcardsForNotebook(notebookId)

    suspend fun getFlashcardSet(id: Long): FlashcardSetEntity? = studioDao.getFlashcardSetById(id)

    suspend fun saveFlashcardSet(notebookId: Long, title: String, cardsJson: String, totalCards: Int): Long {
        val set = FlashcardSetEntity(
            notebookId = notebookId,
            title = title,
            cardsJson = cardsJson,
            totalCards = totalCards,
            knownCards = 0
        )
        val id = studioDao.insertFlashcardSet(set)
        notebookDao.touchNotebook(notebookId)
        return id
    }

    suspend fun updateFlashcardProgress(id: Long, knownCount: Int) {
        val existing = studioDao.getFlashcardSetById(id) ?: return
        studioDao.updateFlashcardSet(existing.copy(knownCards = knownCount))
    }

    suspend fun deleteFlashcardSet(id: Long) = studioDao.deleteFlashcardSet(id)
}

data class SearchResults(
    val notebooks: List<NotebookEntity>,
    val sources: List<SourceEntity>,
    val notes: List<NoteEntity>,
    val messages: List<ChatMessageEntity>
)

class SearchRepository(private val searchDao: SearchDao) {
    suspend fun search(query: String): SearchResults {
        val q = query.trim()
        if (q.isEmpty()) {
            return SearchResults(emptyList(), emptyList(), emptyList(), emptyList())
        }
        return SearchResults(
            notebooks = searchDao.searchNotebooks(q),
            sources = searchDao.searchSources(q),
            notes = searchDao.searchNotes(q),
            messages = searchDao.searchMessages(q)
        )
    }
}
