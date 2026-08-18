package com.example.ui.notebook

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioPlayerState
import com.example.data.local.entity.*
import com.example.data.model.SourceType
import com.example.data.model.StudioToolType
import com.example.ui.components.OfflineBanner
import com.example.ui.notebook.tabs.*
import com.example.ui.source.AddSourceBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotebookDetailScreen(
    notebook: NotebookEntity?,
    sources: List<SourceEntity>,
    selectedSourceIds: Set<Long>,
    messages: List<ChatMessageEntity>,
    notes: List<NoteEntity>,
    artifacts: List<StudioArtifactEntity>,
    quizzes: List<QuizEntity>,
    flashcardSets: List<FlashcardSetEntity>,
    audioPlayerState: AudioPlayerState,
    isGenerating: Boolean,
    isOffline: Boolean,
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    // Notebook Actions
    onRenameNotebook: (title: String, emoji: String) -> Unit,
    onDuplicateNotebook: () -> Unit,
    onDeleteNotebook: () -> Unit,
    // Source Actions
    onToggleSelectSource: (Long) -> Unit,
    onSelectAllSources: () -> Unit,
    onClearSourceSelection: () -> Unit,
    onOpenSource: (Long) -> Unit,
    onRenameSource: (Long, String) -> Unit,
    onDeleteSource: (Long) -> Unit,
    onAddFileSource: (Uri, SourceType) -> Unit,
    onAddUrlSource: (String, isYouTube: Boolean) -> Unit,
    onAddPasteSource: (title: String, content: String) -> Unit,
    // Chat Actions
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    // Note Actions
    onCreateNote: (title: String, content: String, tags: String) -> Unit,
    onUpdateNote: (id: Long, title: String, content: String, isPinned: Boolean, tags: String) -> Unit,
    onTogglePinNote: (id: Long) -> Unit,
    onDeleteNote: (id: Long) -> Unit,
    onAiGenerateNotes: (String) -> Unit,
    // Studio Actions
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
    modifier: Modifier = Modifier
) {
    var showAddSourceSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    data class TabInfo(val label: String, val icon: ImageVector, val badgeCount: Int?)

    val tabs = listOf(
        TabInfo("Sources", Icons.Outlined.LibraryBooks, if (sources.isNotEmpty()) sources.size else null),
        TabInfo("Chat", Icons.Outlined.Forum, if (messages.isNotEmpty()) messages.size else null),
        TabInfo("Notes", Icons.Outlined.EditNote, if (notes.isNotEmpty()) notes.size else null),
        TabInfo("Studio", Icons.Outlined.AutoAwesome, null)
    )

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(notebook?.emoji ?: "📓", fontSize = 16.sp)
                            }
                            Column {
                                Text(
                                    text = notebook?.title ?: "Notebook",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${sources.size} sources • ${notes.size} notes",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("notebook_back_button")) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Notebook options", modifier = Modifier.size(20.dp))
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Rename Workspace") },
                                leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    showRenameDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Duplicate Workspace") },
                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    onDuplicateNotebook()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Clear Chat History") },
                                leadingIcon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    onClearChat()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Workspace", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    showMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )

                OfflineBanner(isOffline = isOffline)

                PrimaryTabRow(
                    selectedTabIndex = currentTab,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), thickness = 1.dp)
                    }
                ) {
                    tabs.forEachIndexed { index, tab ->
                        Tab(
                            selected = currentTab == index,
                            onClick = { onTabSelected(index) },
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tab.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (currentTab == index) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (tab.badgeCount != null) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (currentTab == index) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = "${tab.badgeCount}",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (currentTab == index) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            icon = {
                                Icon(imageVector = tab.icon, contentDescription = tab.label, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("tab_${tab.label.lowercase()}")
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> SourcesTab(
                    sources = sources,
                    selectedSourceIds = selectedSourceIds,
                    onToggleSelectSource = onToggleSelectSource,
                    onSelectAllSources = onSelectAllSources,
                    onClearSourceSelection = onClearSourceSelection,
                    onOpenSource = onOpenSource,
                    onRenameSource = onRenameSource,
                    onDeleteSource = onDeleteSource,
                    onAddSourceClick = { showAddSourceSheet = true }
                )

                1 -> ChatTab(
                    messages = messages,
                    sources = sources,
                    selectedSourceIds = selectedSourceIds,
                    isGenerating = isGenerating,
                    onSendMessage = onSendMessage,
                    onOpenSource = onOpenSource,
                    onSaveToNotes = { title, content ->
                        onCreateNote(title, content, "from_chat")
                    },
                    onClearChat = onClearChat
                )

                2 -> NotesTab(
                    notes = notes,
                    hasSources = sources.isNotEmpty(),
                    onCreateNote = onCreateNote,
                    onUpdateNote = onUpdateNote,
                    onTogglePin = onTogglePinNote,
                    onDeleteNote = onDeleteNote,
                    onAiGenerateNotes = onAiGenerateNotes
                )

                3 -> StudioTab(
                    hasSources = sources.isNotEmpty(),
                    artifacts = artifacts,
                    quizzes = quizzes,
                    flashcardSets = flashcardSets,
                    audioPlayerState = audioPlayerState,
                    isGenerating = isGenerating,
                    onRunStudioTool = onRunStudioTool,
                    onGenerateQuiz = onGenerateQuiz,
                    onGenerateFlashcards = onGenerateFlashcards,
                    onPlayAudio = onPlayAudio,
                    onPauseAudio = onPauseAudio,
                    onStopAudio = onStopAudio,
                    onAudioSpeedChange = onAudioSpeedChange,
                    onCloseAudioPlayer = onCloseAudioPlayer,
                    onOpenQuiz = onOpenQuiz,
                    onOpenFlashcards = onOpenFlashcards,
                    onDeleteArtifact = onDeleteArtifact,
                    onDeleteQuiz = onDeleteQuiz,
                    onDeleteFlashcardSet = onDeleteFlashcardSet,
                    onSaveToNotes = { title, content ->
                        onCreateNote(title, content, "from_studio")
                    }
                )
            }
        }
    }

    // Add Source Sheet
    if (showAddSourceSheet) {
        AddSourceBottomSheet(
            onDismiss = { showAddSourceSheet = false },
            onFileSelected = { uri, type ->
                onAddFileSource(uri, type)
            },
            onUrlSubmit = { url, isYouTube ->
                onAddUrlSource(url, isYouTube)
            },
            onPasteSubmit = { title, content ->
                onAddPasteSource(title, content)
            },
            onRecordAudio = {}
        )
    }

    // Rename Notebook Dialog
    if (showRenameDialog && notebook != null) {
        var newTitle by remember { mutableStateOf(notebook.title) }
        var newEmoji by remember { mutableStateOf(notebook.emoji) }

        val emojiChoices = listOf("📓", "🔬", "📚", "💻", "🧠", "🧬", "📊", "💡", "🎯")

        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Workspace", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select an icon:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        emojiChoices.forEach { emoji ->
                            val isSelected = newEmoji == emoji
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { newEmoji = emoji },
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSelected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Text(emoji, fontSize = 18.sp, modifier = Modifier.padding(6.dp))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Workspace Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("rename_notebook_title_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val t = newTitle.trim().ifEmpty { notebook.title }
                        onRenameNotebook(t, newEmoji)
                        showRenameDialog = false
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Notebook Confirm
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Workspace?", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text("This will permanently delete this workspace along with all its sources, chat history, notes, and study artifacts.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteNotebook()
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_notebook_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
