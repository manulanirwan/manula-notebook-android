package com.example.ui.navigation

sealed class Screen {
    object Home : Screen()
    data class NotebookDetail(val notebookId: Long, val initialTab: Int = 0) : Screen()
    data class SourcePreview(val sourceId: Long) : Screen()
    data class QuizPlay(val quizId: Long) : Screen()
    data class FlashcardsPlay(val setId: Long) : Screen()
    object GlobalSearch : Screen()
    object Settings : Screen()
}
