package com.example.data.repository

import com.example.data.dao.NoteDao
import com.example.data.dao.TaskDao
import com.example.data.model.Note
import com.example.data.model.Task
import kotlinx.coroutines.flow.Flow

class NoteFlowRepository(
    private val noteDao: NoteDao,
    private val taskDao: TaskDao
) {
    val allNotesFlow: Flow<List<Note>> = noteDao.getAllNotesFlow()
    val archivedNotesFlow: Flow<List<Note>> = noteDao.getArchivedNotesFlow()
    val notesWithRemindersFlow: Flow<List<Note>> = noteDao.getNotesWithRemindersFlow()

    suspend fun getNoteById(id: Int): Note? {
        return noteDao.getNoteById(id)
    }

    suspend fun insertNote(note: Note): Long {
        return noteDao.insertNote(note)
    }

    suspend fun deleteNote(note: Note) {
        noteDao.deleteNote(note)
    }

    suspend fun deleteNoteById(id: Int) {
        noteDao.deleteNoteById(id)
    }

    // Task queries
    val allTasksFlow: Flow<List<Task>> = taskDao.getAllTasksFlow()

    suspend fun insertTask(task: Task): Long {
        return taskDao.insertTask(task)
    }

    suspend fun deleteTask(task: Task) {
        taskDao.deleteTask(task)
    }

    suspend fun updateTaskStatus(id: Int, isCompleted: Boolean) {
        taskDao.updateTaskStatus(id, isCompleted)
    }
}
