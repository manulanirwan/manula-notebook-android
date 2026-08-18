package com.example.data.local.dao

import androidx.room.*
import com.example.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NotebookDao {
    @Query("SELECT * FROM notebooks ORDER BY updatedAt DESC")
    fun getAllNotebooks(): Flow<List<NotebookEntity>>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    fun getNotebookById(id: Long): Flow<NotebookEntity?>

    @Query("SELECT * FROM notebooks WHERE id = :id")
    suspend fun getNotebookByIdOnce(id: Long): NotebookEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotebook(notebook: NotebookEntity): Long

    @Update
    suspend fun updateNotebook(notebook: NotebookEntity)

    @Query("DELETE FROM notebooks WHERE id = :id")
    suspend fun deleteNotebook(id: Long)

    @Query("UPDATE notebooks SET updatedAt = :timestamp WHERE id = :id")
    suspend fun touchNotebook(id: Long, timestamp: Long = System.currentTimeMillis())
}

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources WHERE notebookId = :notebookId ORDER BY createdAt DESC")
    fun getSourcesForNotebook(notebookId: Long): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE notebookId = :notebookId")
    suspend fun getSourcesForNotebookOnce(notebookId: Long): List<SourceEntity>

    @Query("SELECT * FROM sources WHERE id = :id")
    fun getSourceById(id: Long): Flow<SourceEntity?>

    @Query("SELECT * FROM sources WHERE id = :id")
    suspend fun getSourceByIdOnce(id: Long): SourceEntity?

    @Query("SELECT COUNT(*) FROM sources WHERE notebookId = :notebookId")
    fun getSourceCount(notebookId: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: SourceEntity): Long

    @Update
    suspend fun updateSource(source: SourceEntity)

    @Query("DELETE FROM sources WHERE id = :id")
    suspend fun deleteSource(id: Long)

    // Chunks
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunks(chunks: List<SourceChunkEntity>)

    @Query("DELETE FROM source_chunks WHERE sourceId = :sourceId")
    suspend fun deleteChunksForSource(sourceId: Long)

    @Query("SELECT * FROM source_chunks WHERE notebookId = :notebookId")
    suspend fun getChunksForNotebook(notebookId: Long): List<SourceChunkEntity>

    @Query("SELECT * FROM source_chunks WHERE sourceId IN (:sourceIds)")
    suspend fun getChunksForSources(sourceIds: List<Long>): List<SourceChunkEntity>
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM conversations WHERE notebookId = :notebookId ORDER BY updatedAt DESC")
    fun getConversationsForNotebook(notebookId: Long): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getConversationById(id: Long): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Update
    suspend fun updateConversation(conversation: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessagesForConversation(conversationId: Long): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun clearMessagesForConversation(conversationId: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE notebookId = :notebookId ORDER BY isPinned DESC, updatedAt DESC")
    fun getNotesForNotebook(notebookId: Long): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun getNoteById(id: Long): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteByIdOnce(id: Long): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)
}

@Dao
interface StudioDao {
    @Query("SELECT * FROM studio_artifacts WHERE notebookId = :notebookId ORDER BY createdAt DESC")
    fun getArtifactsForNotebook(notebookId: Long): Flow<List<StudioArtifactEntity>>

    @Query("SELECT * FROM studio_artifacts WHERE id = :id")
    suspend fun getArtifactById(id: Long): StudioArtifactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtifact(artifact: StudioArtifactEntity): Long

    @Query("DELETE FROM studio_artifacts WHERE id = :id")
    suspend fun deleteArtifact(id: Long)

    // Quizzes
    @Query("SELECT * FROM quizzes WHERE notebookId = :notebookId ORDER BY createdAt DESC")
    fun getQuizzesForNotebook(notebookId: Long): Flow<List<QuizEntity>>

    @Query("SELECT * FROM quizzes WHERE id = :id")
    suspend fun getQuizById(id: Long): QuizEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuiz(quiz: QuizEntity): Long

    @Update
    suspend fun updateQuiz(quiz: QuizEntity)

    @Query("DELETE FROM quizzes WHERE id = :id")
    suspend fun deleteQuiz(id: Long)

    // Flashcards
    @Query("SELECT * FROM flashcard_sets WHERE notebookId = :notebookId ORDER BY createdAt DESC")
    fun getFlashcardsForNotebook(notebookId: Long): Flow<List<FlashcardSetEntity>>

    @Query("SELECT * FROM flashcard_sets WHERE id = :id")
    suspend fun getFlashcardSetById(id: Long): FlashcardSetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcardSet(set: FlashcardSetEntity): Long

    @Update
    suspend fun updateFlashcardSet(set: FlashcardSetEntity)

    @Query("DELETE FROM flashcard_sets WHERE id = :id")
    suspend fun deleteFlashcardSet(id: Long)
}

@Dao
interface SearchDao {
    @Query("SELECT * FROM notebooks WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    suspend fun searchNotebooks(query: String): List<NotebookEntity>

    @Query("SELECT * FROM sources WHERE title LIKE '%' || :query || '%' OR processedContent LIKE '%' || :query || '%'")
    suspend fun searchSources(query: String): List<SourceEntity>

    @Query("SELECT * FROM notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%'")
    suspend fun searchNotes(query: String): List<NoteEntity>

    @Query("SELECT * FROM chat_messages WHERE content LIKE '%' || :query || '%'")
    suspend fun searchMessages(query: String): List<ChatMessageEntity>
}
