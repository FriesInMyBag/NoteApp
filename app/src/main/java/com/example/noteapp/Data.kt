package com.example.noteapp

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

const val MAX_CHARS = 10_000

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun
