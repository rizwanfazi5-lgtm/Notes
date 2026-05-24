package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val color: Int = 0xFFF6F5FA.toInt(), // Default M3 background-ish color
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val category: String = "Personal",
    val tags: String = "", // Comma-separated tags e.g. "ideas,work"
    val reminderTime: Long? = null, // Epoch ms for reminder alarm
    val isLocked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val isCompleted: Boolean = false,
    val category: String = "Personal",
    val createdAt: Long = System.currentTimeMillis()
)
