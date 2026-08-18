package com.example.ui.notebook.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlayerState
import com.example.data.local.entity.FlashcardSetEntity
import com.example.data.local.entity.QuizEntity
import com.example.data.local.entity.StudioArtifactEntity
import com.example.data.model.StudioToolType
import com.example.ui.components.AudioPlayerCard
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.VioletSecondary
import java.util.*

@Composable
fun StudioTab(
    hasSources: Boolean,
    artifacts: List<StudioArtifactEntity>,
    quizzes: List<QuizEntity>,
    flashcardSets: List<FlashcardSetEntity>,
    audioPlayerState: AudioPlayerState,
    isGenerating: Boolean,
    onRunStudioTool: (StudioToolType) -> Unit,
    onGenerateQuiz: (difficulty: String, count: Int) -> Unit,
    onGenerateFlashcards: (count: Int) -> Unit,
    onPlayAudio: () -> Unit,
    onPauseAudio: () -> Unit,
    onStopAudio: () -> Unit,
    onAudioSpeedChange: (Float) -> Unit,
    onCloseAudioPlayer: () -> Unit,
    onOpenQuiz: (Long) -> Unit,
    onOpenFlashcards: (Long) -> Unit,
    onDeleteArtifact: (Long) -> Unit,
    onDeleteQuiz: (Long) -> Unit,
    onDeleteFlashcardSet: (Long) -> Unit,
    onSaveToNotes: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showQuizDialog by remember { mutableStateOf(false) }
    var showFlashcardDialog by remember { mutableStateOf(false) }
    var selectedArtifactForDetail by remember { mutableStateOf<StudioArtifactEntity?>(null) }
    val clipboardManager = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Audio Player Card if script prepared
        if (audioPlayerState.scriptText.isNotBlank()) {
            AudioPlayerCard(
                playerState = audioPlayerState,
                onPlay = onPlayAudio,
                onPause = onPauseAudio,
                onStop = onStopAudio,
                onSpeedChange = onAudioSpeedChange,
                onClose = onCloseAudioPlayer,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        // Generating progress indicator
        if (isGenerating) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "AI Studio is synthesizing your sources...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            item {
                Text(
                    text = "AI RESEARCH STUDIO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Studio Tool Buttons Grid
            item {
                data class ToolCardInfo(
                    val type: StudioToolType,
                    val icon: ImageVector,
                    val label: String,
                    val description: String,
                    val tint: Color
                )

                val tools = listOf(
                    ToolCardInfo(StudioToolType.SUMMARY, Icons.Outlined.AutoAwesome, "Summary", "Comprehensive synthesis", IndigoPrimary),
                    ToolCardInfo(StudioToolType.AUDIO_OVERVIEW, Icons.Outlined.GraphicEq, "Audio Overview", "Deep dive podcast script", CyanAccent),
                    ToolCardInfo(StudioToolType.STUDY_GUIDE, Icons.Outlined.MenuBook, "Study Guide", "Review questions & exercises", VioletSecondary),
                    ToolCardInfo(StudioToolType.KEY_POINTS, Icons.Outlined.FormatListBulleted, "Key Points", "Crucial insights & takeaways", Color(0xFF10B981)),
                    ToolCardInfo(StudioToolType.FAQ, Icons.Outlined.Quiz, "FAQ", "Frequently asked questions", Color(0xFFF59E0B)),
                    ToolCardInfo(StudioToolType.BRIEFING, Icons.Outlined.Article, "Briefing Doc", "Executive research brief", Color(0xFF3B82F6)),
                    ToolCardInfo(StudioToolType.TIMELINE, Icons.Outlined.Timeline, "Timeline", "Chronological milestone map", Color(0xFFEC4899)),
                    ToolCardInfo(StudioToolType.GLOSSARY, Icons.Outlined.Translate, "Glossary", "Key terms & definitions", Color(0xFF8B5CF6))
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in tools.indices step 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val item1 = tools[i]
                            StudioToolCard(
                                icon = item1.icon,
                                title = item1.label,
                                subtitle = item1.description,
                                tint = item1.tint,
                                enabled = hasSources && !isGenerating,
                                modifier = Modifier.weight(1f),
                                onClick = { onRunStudioTool(item1.type) }
                            )

                            if (i + 1 < tools.size) {
                                val item2 = tools[i + 1]
                                StudioToolCard(
                                    icon = item2.icon,
                                    title = item2.label,
                                    subtitle = item2.description,
                                    tint = item2.tint,
                                    enabled = hasSources && !isGenerating,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onRunStudioTool(item2.type) }
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Study Generators
            item {
                Text(
                    text = "INTERACTIVE STUDY WORKSPACE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InteractiveToolCard(
                        icon = Icons.Outlined.AssignmentTurnedIn,
                        title = "Practice Quiz",
                        subtitle = "Multi-choice self test",
                        tint = IndigoPrimary,
                        enabled = hasSources && !isGenerating,
                        modifier = Modifier.weight(1f),
                        onClick = { showQuizDialog = true }
                    )

                    InteractiveToolCard(
                        icon = Icons.Outlined.Style,
                        title = "Flashcard Deck",
                        subtitle = "Spaced repetition recall",
                        tint = VioletSecondary,
                        enabled = hasSources && !isGenerating,
                        modifier = Modifier.weight(1f),
                        onClick = { showFlashcardDialog = true }
                    )
                }
            }

            // Interactive Quizzes Section
            if (quizzes.isNotEmpty()) {
                item {
                    Text(
                        text = "SAVED QUIZZES (${quizzes.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(quizzes, key = { "quiz_${it.id}" }) { quiz ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenQuiz(quiz.id) }
                            .testTag("quiz_card_${quiz.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Quiz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = quiz.title,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${quiz.totalQuestions} Questions • ${quiz.difficulty} • Score: ${quiz.bestScore}/${quiz.totalQuestions}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteQuiz(quiz.id) },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Flashcards Section
            if (flashcardSets.isNotEmpty()) {
                item {
                    Text(
                        text = "SAVED FLASHCARD SETS (${flashcardSets.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(flashcardSets, key = { "fc_${it.id}" }) { set ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenFlashcards(set.id) }
                            .testTag("flashcard_set_card_${set.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VioletSecondary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Style,
                                    contentDescription = null,
                                    tint = VioletSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = set.title,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${set.totalCards} Cards • Mastered: ${set.knownCards}/${set.totalCards}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDeleteFlashcardSet(set.id) },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Saved Studio Artifacts Section
            if (artifacts.isNotEmpty()) {
                item {
                    Text(
                        text = "SYNTHESIS ARTIFACTS (${artifacts.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                items(artifacts, key = { "art_${it.id}" }) { artifact ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedArtifactForDetail = artifact }
                            .testTag("artifact_card_${artifact.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = when (artifact.toolType) {
                                            StudioToolType.SUMMARY -> Icons.Outlined.AutoAwesome
                                            StudioToolType.AUDIO_OVERVIEW -> Icons.Outlined.GraphicEq
                                            StudioToolType.STUDY_GUIDE -> Icons.Outlined.MenuBook
                                            StudioToolType.FAQ -> Icons.Outlined.Quiz
                                            StudioToolType.BRIEFING -> Icons.Outlined.Article
                                            StudioToolType.KEY_POINTS -> Icons.Outlined.FormatListBulleted
                                            StudioToolType.TIMELINE -> Icons.Outlined.Timeline
                                            StudioToolType.GLOSSARY -> Icons.Outlined.Translate
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = artifact.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteArtifact(artifact.id) },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Text(
                                text = artifact.content,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString("${artifact.title}\n\n${artifact.content}"))
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", fontSize = 11.sp)
                                }
                                TextButton(
                                    onClick = {
                                        onSaveToNotes(artifact.title, artifact.content)
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save Note", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Quiz Dialog
    if (showQuizDialog) {
        var difficulty by remember { mutableStateOf("Medium") }
        var questionCount by remember { mutableStateOf(5) }

        AlertDialog(
            onDismissRequest = { showQuizDialog = false },
            title = { Text("Generate Practice Quiz", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Difficulty level:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Easy", "Medium", "Hard").forEach { diff ->
                            FilterChip(
                                selected = difficulty == diff,
                                onClick = { difficulty = diff },
                                label = { Text(diff, fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                    Text("Question count: $questionCount", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = questionCount.toFloat(),
                        onValueChange = { questionCount = it.toInt() },
                        valueRange = 3f..10f,
                        steps = 6
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showQuizDialog = false
                        onGenerateQuiz(difficulty, questionCount)
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("generate_quiz_confirm_button")
                ) {
                    Text("Generate Quiz")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuizDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Flashcard Dialog
    if (showFlashcardDialog) {
        var cardCount by remember { mutableStateOf(8) }

        AlertDialog(
            onDismissRequest = { showFlashcardDialog = false },
            title = { Text("Generate Flashcard Deck", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Card count: $cardCount", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Slider(
                        value = cardCount.toFloat(),
                        onValueChange = { cardCount = it.toInt() },
                        valueRange = 4f..16f,
                        steps = 11
                    )
                    Text(
                        text = "Generates front/back concept flashcards grounded in your active sources.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFlashcardDialog = false
                        onGenerateFlashcards(cardCount)
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("generate_flashcards_confirm_button")
                ) {
                    Text("Generate Deck")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFlashcardDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Artifact Detail Modal
    if (selectedArtifactForDetail != null) {
        val artifact = selectedArtifactForDetail!!
        AlertDialog(
            onDismissRequest = { selectedArtifactForDetail = null },
            title = { Text(artifact.title, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = artifact.content,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveToNotes(artifact.title, artifact.content)
                        selectedArtifactForDetail = null
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Save to Notes")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedArtifactForDetail = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun StudioToolCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag("studio_tool_${title.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) MaterialTheme.colorScheme.surface
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
        ),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (enabled) tint.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun InteractiveToolCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) MaterialTheme.colorScheme.surface
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
        border = BorderStroke(
            1.dp,
            if (enabled) tint.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        ),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (enabled) tint.copy(alpha = 0.12f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) tint else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
