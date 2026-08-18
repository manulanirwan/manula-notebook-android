package com.example.data.local

import android.content.Context
import androidx.room.*
import com.example.data.local.dao.*
import com.example.data.local.entity.*
import com.example.data.model.ProcessingStatus
import com.example.data.model.SourceType
import com.example.data.model.StudioToolType

class DatabaseConverters {
    @TypeConverter
    fun fromSourceType(value: SourceType): String = value.name

    @TypeConverter
    fun toSourceType(value: String): SourceType = try {
        SourceType.valueOf(value)
    } catch (e: Exception) {
        SourceType.TXT
    }

    @TypeConverter
    fun fromProcessingStatus(value: ProcessingStatus): String = value.name

    @TypeConverter
    fun toProcessingStatus(value: String): ProcessingStatus = try {
        ProcessingStatus.valueOf(value)
    } catch (e: Exception) {
        ProcessingStatus.READY
    }

    @TypeConverter
    fun fromStudioToolType(value: StudioToolType): String = value.name

    @TypeConverter
    fun toStudioToolType(value: String): StudioToolType = try {
        StudioToolType.valueOf(value)
    } catch (e: Exception) {
        StudioToolType.SUMMARY
    }
}

@Database(
    entities = [
        NotebookEntity::class,
        SourceEntity::class,
        SourceChunkEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        NoteEntity::class,
        StudioArtifactEntity::class,
        QuizEntity::class,
        FlashcardSetEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DatabaseConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun notebookDao(): NotebookDao
    abstract fun sourceDao(): SourceDao
    abstract fun chatDao(): ChatDao
    abstract fun noteDao(): NoteDao
    abstract fun studioDao(): StudioDao
    abstract fun searchDao(): SearchDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "manula_notebook.db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
