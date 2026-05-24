package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiClient
import com.example.data.model.Note
import com.example.data.model.Task
import com.example.data.repository.NoteFlowRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Stack

enum class SortOption {
    NEWEST, OLDEST, ALPHABETICAL, COLOR
}

class NoteViewModel(private val repository: NoteFlowRepository) : ViewModel() {

    // Filtering & Sorting State
    val searchQuery = MutableStateFlow("")
    val selectedCategory = MutableStateFlow("All") // "All", "Personal", "Work", "Study", "Ideas", "Other"
    val selectedTag = MutableStateFlow("All") // "All" or a specific custom tag
    val currentSort = MutableStateFlow(SortOption.NEWEST)

    // Notes Flows from Database
    private val _dbNotes = repository.allNotesFlow
    val archivedNotes: StateFlow<List<Note>> = repository.archivedNotesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminderNotes: StateFlow<List<Note>> = repository.notesWithRemindersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered Notes in Memory
    val filteredNotes: StateFlow<List<Note>> = combine(
        _dbNotes,
        searchQuery,
        selectedCategory,
        selectedTag,
        currentSort
    ) { notes, query, category, tag, sort ->
        var filtered = notes

        // Category filter
        if (category != "All") {
            filtered = filtered.filter { it.category.equals(category, ignoreCase = true) }
        }

        // Tag filter
        if (tag != "All") {
            filtered = filtered.filter { 
                it.tags.split(",").map { t -> t.trim().lowercase() }.contains(tag.lowercase()) 
            }
        }

        // Search query filter (title, content, or tags)
        if (query.isNotEmpty()) {
            filtered = filtered.filter {
                it.title.contains(query, ignoreCase = true) ||
                it.content.contains(query, ignoreCase = true) ||
                it.tags.contains(query, ignoreCase = true)
            }
        }

        // Sort execution
        when (sort) {
            SortOption.NEWEST -> filtered.sortedByDescending { it.updatedAt }
            SortOption.OLDEST -> filtered.sortedBy { it.updatedAt }
            SortOption.ALPHABETICAL -> filtered.sortedBy { it.title.lowercase() }
            SortOption.COLOR -> filtered.sortedByDescending { it.color }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // List of all custom tags dynamically compiled from existing notes
    val allTags: StateFlow<Set<String>> = _dbNotes.map { notes ->
        notes.flatMap { note ->
            note.tags.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }.toSet()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Active Edit Note State (for auto-save & edit screen)
    val activeNoteId = MutableStateFlow<Int?>(null)
    val activeTitle = MutableStateFlow("")
    val activeContent = MutableStateFlow("")
    val activeCategory = MutableStateFlow("Personal")
    val activeColor = MutableStateFlow(0xFFF6F5FA.toInt())
    val activeTags = MutableStateFlow("")
    val activeIsPinned = MutableStateFlow(false)
    val activeIsLocked = MutableStateFlow(false)
    val activeReminderTime = MutableStateFlow<Long?>(null)

    // Undo/Redo Stacks
    private val undoStack = Stack<Pair<String, String>>() // Pair of (title, content)
    private val redoStack = Stack<Pair<String, String>>()
    private var isUndoRedoAction = false

    // Tasks Flows
    val allTasks: StateFlow<List<Task>> = repository.allTasksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Security Settings (App Lock status)
    val appPinCode = MutableStateFlow("") // Empty means no PIN is set
    val isAppLocked = MutableStateFlow(false)
    val isBiometricsMockEnabled = MutableStateFlow(false)

    // AI Auxiliary state
    val isGeneratingAI = MutableStateFlow(false)
    val aiGeneratedResult = MutableStateFlow<String?>(null)
    val aiError = MutableStateFlow<String?>(null)

    // --- Database Operations ---

    fun loadActiveNote(noteId: Int) {
        viewModelScope.launch {
            val note = repository.getNoteById(noteId)
            if (note != null) {
                activeNoteId.value = note.id
                activeTitle.value = note.title
                activeContent.value = note.content
                activeCategory.value = note.category
                activeColor.value = note.color
                activeTags.value = note.tags
                activeIsPinned.value = note.isPinned
                activeIsLocked.value = note.isLocked
                activeReminderTime.value = note.reminderTime

                undoStack.clear()
                redoStack.clear()
                isUndoRedoAction = false
            }
        }
    }

    fun prepareNewNote() {
        activeNoteId.value = null
        activeTitle.value = ""
        activeContent.value = ""
        activeCategory.value = "Personal"
        activeColor.value = 0xFFF6F5FA.toInt()
        activeTags.value = ""
        activeIsPinned.value = false
        activeIsLocked.value = false
        activeReminderTime.value = null

        undoStack.clear()
        redoStack.clear()
        isUndoRedoAction = false
    }

    fun updateEditorState(title: String, content: String) {
        if (isUndoRedoAction) {
            isUndoRedoAction = false
            return
        }
        val currentPair = Pair(activeTitle.value, activeContent.value)
        if (currentPair.first != title || currentPair.second != content) {
            undoStack.push(currentPair)
            redoStack.clear()
        }
        activeTitle.value = title
        activeContent.value = content
    }

    fun executeUndo() {
        if (undoStack.isNotEmpty()) {
            val previous = undoStack.pop()
            redoStack.push(Pair(activeTitle.value, activeContent.value))
            isUndoRedoAction = true
            activeTitle.value = previous.first
            activeContent.value = previous.second
        }
    }

    fun executeRedo() {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.pop()
            undoStack.push(Pair(activeTitle.value, activeContent.value))
            isUndoRedoAction = true
            activeTitle.value = next.first
            activeContent.value = next.second
        }
    }

    fun saveActiveNote(onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            if (activeTitle.value.isBlank() && activeContent.value.isBlank()) {
                onDone?.invoke()
                return@launch
            }

            val note = Note(
                id = activeNoteId.value ?: 0,
                title = activeTitle.value.ifBlank { "Untitled Note" },
                content = activeContent.value,
                color = activeColor.value,
                isPinned = activeIsPinned.value,
                isArchived = false,
                category = activeCategory.value,
                tags = activeTags.value,
                reminderTime = activeReminderTime.value,
                isLocked = activeIsLocked.value,
                updatedAt = System.currentTimeMillis()
            )

            val insertedId = repository.insertNote(note)
            if (activeNoteId.value == null) {
                activeNoteId.value = insertedId.toInt()
            }
            onDone?.invoke()
        }
    }

    fun togglePinNote(note: Note) {
        viewModelScope.launch {
            repository.insertNote(note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis()))
        }
    }

    fun toggleArchiveNote(note: Note) {
        viewModelScope.launch {
            repository.insertNote(note.copy(isArchived = !note.isArchived, updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteNotePermanently(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun deleteNoteById(id: Int) {
        viewModelScope.launch {
            repository.deleteNoteById(id)
        }
    }

    fun updateNoteColor(note: Note, colorHex: Int) {
        viewModelScope.launch {
            repository.insertNote(note.copy(color = colorHex, updatedAt = System.currentTimeMillis()))
        }
    }

    fun setNoteReminder(note: Note, reminderTime: Long?) {
        viewModelScope.launch {
            repository.insertNote(note.copy(reminderTime = reminderTime, updatedAt = System.currentTimeMillis()))
        }
    }

    // --- Task Operations ---

    fun addTask(text: String, category: String = "Personal") {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.insertTask(Task(text = text, category = category))
        }
    }

    fun toggleTask(task: Task) {
        viewModelScope.launch {
            repository.updateTaskStatus(task.id, !task.isCompleted)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    // --- AI Premium Services ---

    fun triggerAISummarization() {
        val contentText = activeContent.value
        if (contentText.isBlank()) {
            aiError.value = "Cannot summarize an empty note!"
            return
        }

        viewModelScope.launch {
            isGeneratingAI.value = true
            aiError.value = null
            aiGeneratedResult.value = null

            val systemPrompt = "You are NoteFlow's clever AI Assistant. Be precise, summarize the provided text in bullet points with high informational density. Keep your summary to 3-5 concise bullets."
            val response = GeminiClient.generateAIResponse(contentText, systemPrompt)
            
            isGeneratingAI.value = false
            if (response.startsWith("Error:") || response.startsWith("Failed to")) {
                aiError.value = response
            } else {
                aiGeneratedResult.value = response
            }
        }
    }

    fun triggerAITitleGeneration() {
        val contentText = activeContent.value
        if (contentText.isBlank()) {
            aiError.value = "Cannot generate a title from an empty note!"
            return
        }

        viewModelScope.launch {
            isGeneratingAI.value = true
            aiError.value = null
            aiGeneratedResult.value = null

            val systemPrompt = "You are NoteFlow's creative title generator. Respond ONLY with a single premium quality headline or title that summarizes the note content. No quotes, no explanations, no details. Max 5 words."
            val response = GeminiClient.generateAIResponse(contentText, systemPrompt)

            isGeneratingAI.value = false
            if (response.startsWith("Error:") || response.startsWith("Failed to")) {
                aiError.value = response
            } else {
                activeTitle.value = response.trim().removeSurrounding("\"")
            }
        }
    }

    fun triggerAIGrammarPolish() {
        val contentText = activeContent.value
        if (contentText.isBlank()) {
            aiError.value = "Cannot polish an empty note!"
            return
        }

        viewModelScope.launch {
            isGeneratingAI.value = true
            aiError.value = null
            aiGeneratedResult.value = null

            val systemPrompt = "You are NoteFlow's professional copywriter. Polish and correct any spelling, grammar, and style errors in the text provided. Maintain its original meaning, format, and voice, but make it extremely fluent and beautiful. Respond ONLY with the polished text."
            val response = GeminiClient.generateAIResponse(contentText, systemPrompt)

            isGeneratingAI.value = false
            if (response.startsWith("Error:") || response.startsWith("Failed to")) {
                aiError.value = response
            } else {
                activeContent.value = response
            }
        }
    }

    fun clearAIState() {
        aiGeneratedResult.value = null
        aiError.value = null
    }
}

// Custom factory to pass the repository to the ViewModel
class NoteViewModelFactory(private val repository: NoteFlowRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NoteViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return NoteViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
