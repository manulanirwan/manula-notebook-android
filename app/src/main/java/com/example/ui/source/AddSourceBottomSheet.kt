package com.example.ui.source

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SourceType
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.VioletSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSourceBottomSheet(
    onDismiss: () -> Unit,
    onFileSelected: (Uri, SourceType) -> Unit,
    onUrlSubmit: (String, isYouTube: Boolean) -> Unit,
    onPasteSubmit: (title: String, content: String) -> Unit,
    onRecordAudio: () -> Unit
) {
    var showUrlDialog by remember { mutableStateOf(false) }
    var isYouTubeMode by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onFileSelected(uri, SourceType.TXT)
            onDismiss()
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onFileSelected(uri, SourceType.PDF)
            onDismiss()
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onFileSelected(uri, SourceType.IMAGE)
            onDismiss()
        }
    }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onFileSelected(uri, SourceType.AUDIO)
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Add a source",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Import research material to ground AI responses",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }

            // Documents & Files
            Text(
                text = "FILES & MEDIA",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SourceOptionCard(
                    icon = Icons.Filled.PictureAsPdf,
                    iconTint = Color(0xFFEF4444),
                    title = "PDF Document",
                    subtitle = "Research papers, books",
                    modifier = Modifier.weight(1f),
                    onClick = { pdfLauncher.launch("application/pdf") }
                )
                SourceOptionCard(
                    icon = Icons.Filled.Description,
                    iconTint = IndigoPrimary,
                    title = "Document / Text",
                    subtitle = ".txt, .md, doc files",
                    modifier = Modifier.weight(1f),
                    onClick = { fileLauncher.launch("*/*") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SourceOptionCard(
                    icon = Icons.Filled.Image,
                    iconTint = Color(0xFF10B981),
                    title = "Image / Diagram",
                    subtitle = "Handwritten notes & OCR",
                    modifier = Modifier.weight(1f),
                    onClick = { imageLauncher.launch("image/*") }
                )
                SourceOptionCard(
                    icon = Icons.Filled.Audiotrack,
                    iconTint = VioletSecondary,
                    title = "Audio Recording",
                    subtitle = "Lectures & podcast clips",
                    modifier = Modifier.weight(1f),
                    onClick = { audioLauncher.launch("audio/*") }
                )
            }

            // Online & Direct Sources
            Text(
                text = "WEB & ONLINE SOURCES",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SourceOptionCard(
                    icon = Icons.Filled.Language,
                    iconTint = CyanAccent,
                    title = "Website URL",
                    subtitle = "Import web articles",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        isYouTubeMode = false
                        showUrlDialog = true
                    }
                )
                SourceOptionCard(
                    icon = Icons.Filled.SmartDisplay,
                    iconTint = Color(0xFFE11D48),
                    title = "YouTube Video",
                    subtitle = "Transcripts & chapters",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        isYouTubeMode = true
                        showUrlDialog = true
                    }
                )
            }

            // Direct input
            Text(
                text = "MANUAL INPUT",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = MaterialTheme.colorScheme.primary
            )

            SourceOptionCard(
                icon = Icons.Filled.ContentPaste,
                iconTint = Color(0xFF64748B),
                title = "Paste Text / Excerpt",
                subtitle = "Paste raw research excerpts, lectures, or study notes directly",
                modifier = Modifier.fillMaxWidth(),
                onClick = { showPasteDialog = true }
            )
        }
    }

    if (showUrlDialog) {
        var urlInput by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            icon = {
                Icon(
                    if (isYouTubeMode) Icons.Filled.SmartDisplay else Icons.Filled.Language,
                    contentDescription = null,
                    tint = if (isYouTubeMode) Color(0xFFE11D48) else CyanAccent
                )
            },
            title = {
                Text(
                    text = if (isYouTubeMode) "Import YouTube Source" else "Import Website Source",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isYouTubeMode)
                            "Enter the YouTube URL. We will extract the video transcript and metadata for research:"
                        else
                            "Enter the public webpage URL. We will extract the article text for research:",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = {
                            urlInput = it
                            errorMsg = null
                        },
                        label = { Text(if (isYouTubeMode) "https://youtube.com/watch?v=..." else "https://example.com/article") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("url_source_input")
                    )
                    if (errorMsg != null) {
                        Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = urlInput.trim()
                        if (trimmed.isEmpty()) {
                            errorMsg = "Please enter a valid URL."
                        } else {
                            showUrlDialog = false
                            onUrlSubmit(trimmed, isYouTubeMode)
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("import_url_button")
                ) {
                    Text("Import Source")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPasteDialog) {
        var titleInput by remember { mutableStateOf("") }
        var contentInput by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            icon = {
                Icon(Icons.Filled.ContentPaste, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            title = {
                Text("Paste Research Text", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Title") },
                        singleLine = true,
                        placeholder = { Text("e.g. Quantum Computing Lecture Excerpt") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("paste_title_input")
                    )
                    OutlinedTextField(
                        value = contentInput,
                        onValueChange = {
                            contentInput = it
                            errorMsg = null
                        },
                        label = { Text("Content") },
                        placeholder = { Text("Paste article text, lecture notes, textbook excerpt...") },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .testTag("paste_content_input"),
                        maxLines = 6
                    )
                    if (errorMsg != null) {
                        Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (contentInput.trim().isEmpty()) {
                            errorMsg = "Please paste some content."
                        } else {
                            showPasteDialog = false
                            val title = titleInput.trim().ifEmpty { "Pasted Excerpt (${contentInput.take(20).trim()}...)" }
                            onPasteSubmit(title, contentInput.trim())
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("submit_pasted_source_button")
                ) {
                    Text("Save Source")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SourceOptionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag("source_option_${title.lowercase().replace(" ", "_")}"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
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
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = iconTint
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
