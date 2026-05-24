package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Note
import com.example.data.model.Task
import com.example.ui.components.getNoteColor
import com.example.ui.viewmodel.NoteViewModel
import com.example.ui.viewmodel.SortOption
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: NoteViewModel,
    onNavigateToEdit: (Int) -> Unit,
    onNavigateToCreate: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Notes, 1: Tasks, 2: Reminders, 3: Archive

    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedTag by viewModel.selectedTag.collectAsState()
    val currentSort by viewModel.currentSort.collectAsState()
    val allTags by viewModel.allTags.collectAsState()

    // Query Lists
    val activeNotes by viewModel.filteredNotes.collectAsState()
    val tasks by viewModel.allTasks.collectAsState()
    val archivedNotes by viewModel.archivedNotes.collectAsState()
    val reminderNotes by viewModel.reminderNotes.collectAsState()

    // View Options
    var isGridView by remember { mutableStateOf(true) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showTagFilterMenu by remember { mutableStateOf(false) }

    // Security Dialog States
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showUnlockDialog by remember { mutableStateOf(false) }
    var targetNoteForUnlock by remember { mutableStateOf<Note?>(null) }

    // Quick Task Insertion Sheet/Dialog
    var showAddTaskDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column {
                // Header Search and view toggle layout
                Row(
                    modifier = Modifier
                        .statusBarsPadding()
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Styled Unified Keep-Style Search Bar
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            TextField(
                                value = searchQuery,
                                onValueChange = { viewModel.searchQuery.value = it },
                                placeholder = { Text("Search your notes flow...") },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("search_note_input")
                            )
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                                    Icon(Icons.Default.Clear, "Clear Search")
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Grid / List Toggle
                    if (selectedTab == 0) {
                        IconButton(onClick = { isGridView = !isGridView }) {
                            Icon(
                                imageVector = if (isGridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                                contentDescription = "Toggle Grid/List",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Sort menu
                    if (selectedTab == 0) {
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(Icons.Filled.Sort, "Sort Options")
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Newest first") },
                                    leadingIcon = { Icon(Icons.Filled.ArrowDownward, null) },
                                    onClick = {
                                        viewModel.currentSort.value = SortOption.NEWEST
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Oldest first") },
                                    leadingIcon = { Icon(Icons.Filled.ArrowUpward, null) },
                                    onClick = {
                                        viewModel.currentSort.value = SortOption.OLDEST
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Alphabetical (A-Z)") },
                                    leadingIcon = { Icon(Icons.Filled.SortByAlpha, null) },
                                    onClick = {
                                        viewModel.currentSort.value = SortOption.ALPHABETICAL
                                        showSortMenu = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Color tones") },
                                    leadingIcon = { Icon(Icons.Filled.Palette, null) },
                                    onClick = {
                                        viewModel.currentSort.value = SortOption.COLOR
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Security Setup Indicator
                    IconButton(onClick = { showPinSetupDialog = true }) {
                        Icon(
                            imageVector = if (viewModel.appPinCode.value.isEmpty()) Icons.Default.Security else Icons.Filled.Lock,
                            contentDescription = "Security PIN Code Settings",
                            tint = if (viewModel.appPinCode.value.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Header filter elements exclusively for Active Notes Tab
                if (selectedTab == 0) {
                    // Category row chips
                    val categories = listOf("All", "Personal", "Work", "Study", "Ideas", "Other")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { viewModel.selectedCategory.value = cat },
                                label = { Text(cat) },
                                leadingIcon = {
                                    val icon = when(cat) {
                                        "Personal" -> Icons.Default.Person
                                        "Work" -> Icons.Default.Business
                                        "Study" -> Icons.Default.Book
                                        "Ideas" -> Icons.Default.Lightbulb
                                        "Other" -> Icons.Default.FolderOpen
                                        else -> Icons.Default.Category
                                    }
                                    Icon(icon, null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }

                    // Tags filter options if they exist
                    if (allTags.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InputChip(
                                selected = selectedTag == "All",
                                onClick = { viewModel.selectedTag.value = "All" },
                                label = { Text("All Tag Labels") }
                            )
                            allTags.forEach { tag ->
                                InputChip(
                                    selected = selectedTag == tag,
                                    onClick = { viewModel.selectedTag.value = tag },
                                    label = { Text("#$tag") }
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.NoteAlt, null) },
                    label = { Text("Notes") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Checklist, null) },
                    label = { Text("Tasks") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.Notifications, null) },
                    label = { Text("Reminders") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Filled.Archive, null) },
                    label = { Text("Archive") }
                )
            }
        },
        floatingActionButton = {
            // Context aware FAB actions
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 0) {
                        viewModel.prepareNewNote()
                        onNavigateToCreate()
                    } else if (selectedTab == 1) {
                        showAddTaskDialog = true
                    }
                },
                modifier = Modifier.testTag("floating_action_btn")
            ) {
                Icon(
                    imageVector = if (selectedTab == 1) Icons.Filled.PlaylistAdd else Icons.Filled.Add,
                    contentDescription = if (selectedTab == 1) "Add checklist task item" else "Draft new Note Flow"
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> NotesTabContent(
                    notes = activeNotes,
                    isGridView = isGridView,
                    onNoteSelect = { note ->
                        if (note.isLocked && viewModel.appPinCode.value.isNotEmpty()) {
                            targetNoteForUnlock = note
                            showUnlockDialog = true
                        } else {
                            viewModel.loadActiveNote(note.id)
                            onNavigateToEdit(note.id)
                        }
                    },
                    onTogglePin = { viewModel.togglePinNote(it) },
                    onToggleArchive = { viewModel.toggleArchiveNote(it) }
                )
                1 -> TasksTabContent(
                    tasks = tasks,
                    onToggleTask = { viewModel.toggleTask(it) },
                    onDeleteTask = { viewModel.deleteTask(it) }
                )
                2 -> RemindersTabContent(
                    notes = reminderNotes,
                    onNoteSelect = { note ->
                        viewModel.loadActiveNote(note.id)
                        onNavigateToEdit(note.id)
                    },
                    onClearReminder = { viewModel.setNoteReminder(it, null) }
                )
                3 -> ArchiveTabContent(
                    notes = archivedNotes,
                    onUnarchive = { viewModel.toggleArchiveNote(it) },
                    onDeletePermanently = { viewModel.deleteNotePermanently(it) }
                )
            }
        }
    }

    // --- HELPER SECURITY & QUICK ACTION DIALOGS ---

    // Security Setup numeric PIN Code dialog
    if (showPinSetupDialog) {
        var enteredPin by remember { mutableStateOf(viewModel.appPinCode.value) }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("Configure Security PIN") },
            text = {
                Column {
                    Text("Secure your confidential locked notes with a private PIN. Enter an empty code to disable locking safeguards entirely.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = enteredPin,
                        onValueChange = { if(it.length <= 8) enteredPin = it },
                        label = { Text("Numeric PIN Code") },
                        placeholder = { Text("e.g. 1234") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.appPinCode.value = enteredPin
                    showPinSetupDialog = false
                }) { Text("Confirm Settings") }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Note Lock Unlock numeric authenticator validation Dialog
    if (showUnlockDialog && targetNoteForUnlock != null) {
        var inputPin by remember { mutableStateOf("") }
        var isPinError by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                showUnlockDialog = false
                targetNoteForUnlock = null
            },
            title = { Text("🔒 Locked Note Authentication") },
            text = {
                Column {
                    Text("Please input your security credentials PIN code to reveal note contents:")
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputPin,
                        onValueChange = { inputPin = it; isPinError = false },
                        label = { Text("PIN Code") },
                        singleLine = true,
                        isError = isPinError,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isPinError) {
                        Text("Incorrect Pin Code! Plase check and retry.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (inputPin == viewModel.appPinCode.value) {
                        val id = targetNoteForUnlock!!.id
                        showUnlockDialog = false
                        viewModel.loadActiveNote(id)
                        onNavigateToEdit(id)
                        targetNoteForUnlock = null
                    } else {
                        isPinError = true
                    }
                }) { Text("Verify Entry") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUnlockDialog = false
                    targetNoteForUnlock = null
                }) { Text("Abort") }
            }
        )
    }

    // Quick Task Insertion Sheet component
    if (showAddTaskDialog) {
        var taskContentText by remember { mutableStateOf("") }
        var taskCategoryText by remember { mutableStateOf("Personal") }
        val categoriesList = listOf("Personal", "Work", "Study", "Ideas")

        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("New Quick Task Checklist Item") },
            text = {
                Column {
                    OutlinedTextField(
                        value = taskContentText,
                        onValueChange = { taskContentText = it },
                        placeholder = { Text("What needs to be done?") },
                        label = { Text("Checklist Item Text") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Select Task category context:", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categoriesList.forEach { category ->
                            FilterChip(
                                selected = taskCategoryText == category,
                                onClick = { taskCategoryText = category },
                                label = { Text(category) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (taskContentText.isNotBlank()) {
                        viewModel.addTask(taskContentText, taskCategoryText)
                        showAddTaskDialog = false
                    }
                }) { Text("Add Checklist task") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// --- TAB CONTENT LAYOUT SUBCOMPONENTS ---

@Composable
fun NotesTabContent(
    notes: List<Note>,
    isGridView: Boolean,
    onNoteSelect: (Note) -> Unit,
    onTogglePin: (Note) -> Unit,
    onToggleArchive: (Note) -> Unit
) {
    if (notes.isEmpty()) {
        EmptyStateUI(
            icon = Icons.Default.Lightbulb,
            title = "Your mind is a clean slate",
            tip = "Write beautiful thoughts, draft work, sketch notes, and structure lists. AI assistant can summarize, proofread, or create titles automatically."
        )
        return
    }

    if (isGridView) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = notes,
                key = { it.id },
                span = { note ->
                    GridItemSpan(if (note.isPinned) 2 else 1)
                }
            ) { note ->
                NoteGridCard(
                    note = note,
                    onClick = { onNoteSelect(note) },
                    onTogglePin = { onTogglePin(note) },
                    onToggleArchive = { onToggleArchive(note) }
                )
            }
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(notes, key = { it.id }) { note ->
                NoteListCard(
                    note = note,
                    onClick = { onNoteSelect(note) },
                    onTogglePin = { onTogglePin(note) },
                    onToggleArchive = { onToggleArchive(note) }
                )
            }
        }
    }
}

@Composable
fun TasksTabContent(
    tasks: List<Task>,
    onToggleTask: (Task) -> Unit,
    onDeleteTask: (Task) -> Unit
) {
    if (tasks.isEmpty()) {
        EmptyStateUI(
            icon = Icons.Default.Checklist,
            title = "Zero tasks outstanding",
            tip = "Click the '+' Floating Button on the bottom-right of your workspace to insert persistent todo lists, items, groceries, or study targets!"
        )
        return
    }

    val totalTaskQuantity = tasks.size
    val completedTaskQuantity = tasks.count { it.isCompleted }
    val completionRatio = if (totalTaskQuantity > 0) completedTaskQuantity.toFloat() / totalTaskQuantity else 0.0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Linear Progress bar to represent tasks metrics beautifully
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Workspace Tasks", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("$completedTaskQuantity/$totalTaskQuantity", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { completionRatio },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(tasks, key = { it.id }) { task ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (task.isCompleted) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.isCompleted,
                            onCheckedChange = { onToggleTask(task) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = task.text,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
                            )
                            SuggestionChip(
                                onClick = {},
                                label = { Text(task.category) },
                                modifier = Modifier.scale(0.85f).offset(x = (-8).dp)
                            )
                        }
                        IconButton(onClick = { onDeleteTask(task) }) {
                            Icon(Icons.Default.Delete, "Delete checklist task", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RemindersTabContent(
    notes: List<Note>,
    onNoteSelect: (Note) -> Unit,
    onClearReminder: (Note) -> Unit
) {
    if (notes.isEmpty()) {
        EmptyStateUI(
            icon = Icons.Default.Notifications,
            title = "No scheduled reminders",
            tip = "Add specific day notifications or calendared schedules inside Note writing workspaces to easily track and view essential reminders here!"
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(notes, key = { it.id }) { note ->
            val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy 'at' HH:mm", Locale.getDefault())
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNoteSelect(note) },
                colors = CardDefaults.cardColors(containerColor = getNoteColor(note.color, isSystemInDarkTheme()))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "⏰ Reminder Alert Scheduled",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { onClearReminder(note) }) {
                            Icon(Icons.Filled.NotificationsOff, "Turn off Alert")
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = note.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    note.reminderTime?.let {
                        Text(
                            text = "Alarm set: ${sdf.format(Date(it))}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ArchiveTabContent(
    notes: List<Note>,
    onUnarchive: (Note) -> Unit,
    onDeletePermanently: (Note) -> Unit
) {
    if (notes.isEmpty()) {
        EmptyStateUI(
            icon = Icons.Default.Archive,
            title = "Archive is empty",
            tip = "Archive notes from your workspace grid when finalized to declutter without losing access. Restore archived details anytime."
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(notes, key = { it.id }) { note ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = getNoteColor(note.color, isSystemInDarkTheme()))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row {
                            IconButton(onClick = { onUnarchive(note) }) {
                                Icon(Icons.Default.Unarchive, "Restore to workspace")
                            }
                            IconButton(onClick = { onDeletePermanently(note) }) {
                                Icon(Icons.Default.DeleteForever, "Delete Permanently", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = note.content,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

// --- DETAILED COMPOSE NOTE CARDS (GRID & LIST COMPONENT DESIGNS) ---

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteGridCard(
    note: Note,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val noteColor = getNoteColor(note.color, isDark)
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    val textColor = if (isDark) Color(0xFFF6F5FA) else Color(0xFF1D1B20)
    val subTextColor = if (isDark) Color(0xFFF6F5FA).copy(alpha = 0.75f) else Color(0xFF49454F)
    val metadataColor = if (isDark) Color(0xFFF6F5FA).copy(alpha = 0.6f) else Color(0xFF79747E)
    val chipBgColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp)
            .combinedClickable(
                onClick = onClick
            ),
        colors = CardDefaults.cardColors(containerColor = noteColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = if (note.isLocked) "Locked Note 🔒" else note.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin Note toggle",
                            modifier = Modifier.size(14.dp),
                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else metadataColor
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onToggleArchive,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = "Archive Note",
                            modifier = Modifier.size(14.dp),
                            tint = metadataColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (note.isLocked) "Revealing this note requires biometric or security passcode authentication." else note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = subTextColor,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // Category Chip / Tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(chipBgColor)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = note.category,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = subTextColor
                    )
                }

                Text(
                    text = sdf.format(Date(note.updatedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = metadataColor
                )
            }
        }
    }
}

@Composable
fun NoteListCard(
    note: Note,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val noteColor = getNoteColor(note.color, isDark)
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    val textColor = if (isDark) Color(0xFFF6F5FA) else Color(0xFF1D1B20)
    val subTextColor = if (isDark) Color(0xFFF6F5FA).copy(alpha = 0.75f) else Color(0xFF49454F)
    val metadataColor = if (isDark) Color(0xFFF6F5FA).copy(alpha = 0.6f) else Color(0xFF79747E)
    val chipBgColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = noteColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (note.isLocked) "Locked Note 🔒" else note.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin note toggle",
                            modifier = Modifier.size(16.dp),
                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else metadataColor
                        )
                    }
                    IconButton(onClick = onToggleArchive) {
                        Icon(
                            imageVector = Icons.Default.Archive,
                            contentDescription = "Archive note",
                            modifier = Modifier.size(16.dp),
                            tint = metadataColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = if (note.isLocked) "Revealing this note requires biometric or security passcode authentication." else note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = subTextColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(chipBgColor)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = note.category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = subTextColor
                        )
                    }

                    if (note.tags.isNotEmpty()) {
                        note.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.04f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = metadataColor
                                )
                            }
                        }
                    }
                }

                Text(
                    text = sdf.format(Date(note.updatedAt)),
                    style = MaterialTheme.typography.labelSmall,
                    color = metadataColor
                )
            }
        }
    }
}

@Composable
fun EmptyStateUI(
    icon: ImageVector,
    title: String,
    tip: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = tip,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.fillMaxWidth(0.85f),
            lineHeight = 22.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
