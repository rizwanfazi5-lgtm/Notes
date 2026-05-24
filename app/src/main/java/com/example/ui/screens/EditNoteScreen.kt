package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.components.NOTE_COLOR_THEMES
import com.example.ui.components.getNoteColor
import com.example.ui.viewmodel.NoteViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditNoteScreen(
    viewModel: NoteViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val activeTitle by viewModel.activeTitle.collectAsState()
    val activeContent by viewModel.activeContent.collectAsState()
    val activeCategory by viewModel.activeCategory.collectAsState()
    val activeColorHex by viewModel.activeColor.collectAsState()
    val activeTags by viewModel.activeTags.collectAsState()
    val activeIsPinned by viewModel.activeIsPinned.collectAsState()
    val activeIsLocked by viewModel.activeIsLocked.collectAsState()
    val activeReminderTime by viewModel.activeReminderTime.collectAsState()

    val isGeneratingAI by viewModel.isGeneratingAI.collectAsState()
    val aiGeneratedResult by viewModel.aiGeneratedResult.collectAsState()
    val aiError by viewModel.aiError.collectAsState()

    // Dialog flags
    var showColorDialog by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showAIDialog by remember { mutableStateOf(false) }

    val noteColor = getNoteColor(activeColorHex, isSystemInDarkTheme())
    val isLightNote = !isSystemInDarkTheme() || activeColorHex == 0xFFF6F5FA.toInt()

    // Word and character counts
    val wordCount = remember(activeContent) {
        if (activeContent.isBlank()) 0 else activeContent.trim().split("\\s+".toRegex()).size
    }
    val charCount = activeContent.length

    // System back handler or edit back saves note
    LaunchedEffect(Unit) {
        // Safe check
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.saveActiveNote {
                                onBack()
                            }
                        },
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Save and go back",
                            tint = if (isLightNote) Color.Black else Color.White
                        )
                    }
                },
                actions = {
                    // Pin toggle
                    IconButton(onClick = { viewModel.activeIsPinned.value = !activeIsPinned }) {
                        Icon(
                            imageVector = if (activeIsPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin Note",
                            tint = if (activeIsPinned) MaterialTheme.colorScheme.primary else (if (isLightNote) Color.Black else Color.White)
                        )
                    }

                    // Schedule alarm reminder
                    IconButton(onClick = {
                        val calendar = Calendar.getInstance()
                        DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                calendar.set(Calendar.YEAR, year)
                                calendar.set(Calendar.MONTH, month)
                                calendar.set(Calendar.DAY_OF_MONTH, day)
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        calendar.set(Calendar.HOUR_OF_DAY, hour)
                                        calendar.set(Calendar.MINUTE, minute)
                                        calendar.set(Calendar.SECOND, 0)
                                        viewModel.activeReminderTime.value = calendar.timeInMillis
                                    },
                                    calendar.get(Calendar.HOUR_OF_DAY),
                                    calendar.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }) {
                        Icon(
                            imageVector = if (activeReminderTime != null) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsActive,
                            contentDescription = "Set Reminder",
                            tint = if (activeReminderTime != null) MaterialTheme.colorScheme.primary else (if (isLightNote) Color.Black else Color.White)
                        )
                    }

                    // Lock toggle
                    IconButton(onClick = { viewModel.activeIsLocked.value = !activeIsLocked }) {
                        Icon(
                            imageVector = if (activeIsLocked) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                            contentDescription = "Lock Note",
                            tint = if (activeIsLocked) MaterialTheme.colorScheme.error else (if (isLightNote) Color.Black else Color.White)
                        )
                    }

                    // Formatting Helper Category
                    IconButton(onClick = { showCategoryDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = "Select Category",
                            tint = if (isLightNote) Color.Black else Color.White
                        )
                    }

                    // Background color
                    IconButton(onClick = { showColorDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = "Select Color",
                            tint = if (isLightNote) Color.Black else Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = noteColor
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp
            ) {
                Column {
                    // Formatting & AI Shortcut Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // AI Button Trigger
                        Button(
                            onClick = { showAIDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "AI Assistant",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Flow", style = MaterialTheme.typography.labelMedium)
                        }

                        // Tags Shortcut
                        IconButton(onClick = { showTagDialog = true }) {
                            Icon(Icons.Outlined.LocalOffer, contentDescription = "Manage Tags")
                        }

                        VerticalDivider(modifier = Modifier.height(24.dp).padding(horizontal = 4.dp))

                        // Formatting inserts
                        IconButton(onClick = {
                            viewModel.updateEditorState(activeTitle, "$activeContent**Bold**")
                        }) {
                            Icon(Icons.Filled.FormatBold, contentDescription = "Insert Bold")
                        }
                        IconButton(onClick = {
                            viewModel.updateEditorState(activeTitle, "$activeContent*Italic*")
                        }) {
                            Icon(Icons.Filled.FormatItalic, contentDescription = "Insert Italic")
                        }
                        IconButton(onClick = {
                            viewModel.updateEditorState(activeTitle, "$activeContent\n- ")
                        }) {
                            Icon(Icons.Filled.FormatListBulleted, contentDescription = "Insert Bullet")
                        }
                        IconButton(onClick = {
                            viewModel.updateEditorState(activeTitle, "$activeContent\n[ ] ")
                        }) {
                            Icon(Icons.Filled.CheckBoxOutlineBlank, contentDescription = "Insert Checklist")
                        }

                        VerticalDivider(modifier = Modifier.height(24.dp).padding(horizontal = 4.dp))

                        // Undo / Redo
                        IconButton(onClick = { viewModel.executeUndo() }) {
                            Icon(Icons.Filled.Undo, contentDescription = "Undo")
                        }
                        IconButton(onClick = { viewModel.executeRedo() }) {
                            Icon(Icons.Filled.Redo, contentDescription = "Redo")
                        }
                    }

                    // Word Count Indicator Row
                    Row(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Category: $activeCategory",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$wordCount words  |  $charCount chars",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        containerColor = noteColor
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Category tag and Reminder Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeTags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        activeTags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                            SuggestionChip(
                                onClick = { },
                                label = { Text("#$tag") },
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (activeReminderTime != null) {
                    val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                    AssistChip(
                        onClick = { viewModel.activeReminderTime.value = null },
                        label = { Text(sdf.format(Date(activeReminderTime!!))) },
                        leadingIcon = { Icon(Icons.Filled.NotificationsActive, null, modifier = Modifier.size(14.dp)) },
                        trailingIcon = { Icon(Icons.Filled.Close, "Clear reminder", modifier = Modifier.size(14.dp)) }
                    )
                }
            }

            // Note Title Input
            TextField(
                value = activeTitle,
                onValueChange = {
                    viewModel.updateEditorState(it, activeContent)
                },
                placeholder = {
                    Text(
                        "Title",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Note Content Body Input
            TextField(
                value = activeContent,
                onValueChange = {
                    viewModel.updateEditorState(activeTitle, it)
                },
                placeholder = {
                    Text(
                        "Start writing your first idea...",
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                minLines = 15,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_content_input")
            )
        }
    }

    // --- DIALOGS COMPONENTS ---

    // Background Color Picker Dialog
    if (showColorDialog) {
        AlertDialog(
            onDismissRequest = { showColorDialog = false },
            title = { Text("Choose Note Theme") },
            text = {
                Column {
                    Text("Select a beautiful color tone for your workspace:", modifier = Modifier.padding(bottom = 12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NOTE_COLOR_THEMES.forEach { theme ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(theme.lightColor)
                                    .clickable {
                                        viewModel.activeColor.value = theme.colorHex
                                        showColorDialog = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (activeColorHex == theme.colorHex) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = if (theme.colorHex == 0xFFF6F5FA.toInt()) MaterialTheme.colorScheme.primary else Color.Black
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showColorDialog = false }) { Text("Close") }
            }
        )
    }

    // Category Selector Dialog
    if (showCategoryDialog) {
        val categories = listOf("Personal", "Work", "Study", "Ideas", "Other")
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Select Notebook Category") },
            text = {
                Column {
                    categories.forEach { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.activeCategory.value = cat
                                    showCategoryDialog = false
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val catIcon = when(cat) {
                                "Personal" -> Icons.Outlined.Person
                                "Work" -> Icons.Outlined.WorkOutline
                                "Study" -> Icons.Outlined.MenuBook
                                "Ideas" -> Icons.Outlined.Lightbulb
                                else -> Icons.Outlined.FolderOpen
                            }
                            Icon(catIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(cat, style = MaterialTheme.typography.bodyLarge)
                            Spacer(modifier = Modifier.weight(1f))
                            if (activeCategory == cat) {
                                Icon(Icons.Filled.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Tag Editor Dialog
    if (showTagDialog) {
        var newTagsText by remember { mutableStateOf(activeTags) }
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            title = { Text("Note Tags") },
            text = {
                Column {
                    Text("Separate tags with commas (e.g. key, ideas):", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newTagsText,
                        onValueChange = { newTagsText = it },
                        placeholder = { Text("work, important, quick") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.activeTags.value = newTagsText
                    showTagDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false }) { Text("Cancel") }
            }
        )
    }

    // AI Auxiliary Portal Dialog
    if (showAIDialog) {
        Dialog(onDismissRequest = {
            if (!isGeneratingAI) {
                showAIDialog = false
                viewModel.clearAIState()
            }
        }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "AI",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "AI Assist Studio",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Powered by Gemini 3.5 Flash",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (isGeneratingAI) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Flowing ideas with AI... Please wait.")
                    } else {
                        // Execution Options or Results
                        if (aiGeneratedResult != null) {
                            // Show compiled AI result option
                            Text(
                                "AI Generation Result:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .verticalScroll(rememberScrollState()),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(
                                    text = aiGeneratedResult!!,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(onClick = {
                                    viewModel.clearAIState()
                                }) {
                                    Text("Dismiss")
                                }
                                Button(onClick = {
                                    // Append summary description to content
                                    viewModel.updateEditorState(
                                        activeTitle,
                                        "$activeContent\n\n📝 **AI Summary:**\n" + aiGeneratedResult!!
                                    )
                                    showAIDialog = false
                                    viewModel.clearAIState()
                                }) {
                                    Text("Append to Note")
                                }
                            }
                        } else if (aiError != null) {
                            Text(
                                text = aiError!!,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            Button(onClick = { viewModel.clearAIState() }) {
                                Text("Retry")
                            }
                        } else {
                            // Buttons to activate features
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.triggerAISummarization() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Summarize, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Summarize Note content")
                                }
                                Button(
                                    onClick = { viewModel.triggerAITitleGeneration() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Title, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generate Smart Title")
                                }
                                Button(
                                    onClick = { viewModel.triggerAIGrammarPolish() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Spellcheck, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Proofread & Brand Polish")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
