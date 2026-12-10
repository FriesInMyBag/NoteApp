package com.example.noteapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = NoteRepository(applicationContext)
        setContent {
            NoteAppTheme {
                NoteApp(repo)
            }
        }
    }
}

@Composable
fun NoteApp(repo: NoteRepository) {
    val notes = remember {
        mutableStateListOf<StickyNote>().apply { addAll(repo.loadAll()) }
    }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val open = notes.firstOrNull { it.id == openId }

    if (open == null) {
        BoardScreen(
            notes = notes,
            onAdd = {
                val offset = 120f + (notes.size % 8) * 30f
                val note = StickyNote(x = offset, y = offset)
                notes.add(note)
                repo.save(note)
                openId = note.id
            },
            onOpen = { id -> openId = id },
            onMove = { id, dx, dy ->
                val i = notes.indexOfFirst { it.id == id }
                if (i >= 0) {
                    val n = notes[i]
                    notes[i] = n.copy(
                        x = (n.x + dx).coerceIn(0f, BOARD_W - n.width),
                        y = (n.y + dy).coerceIn(0f, BOARD_H - n.height)
                    )
                }
            },
            onResize = { id, dw, dh ->
                val i = notes.indexOfFirst { it.id == id }
                if (i >= 0) {
                    val n = notes[i]
                    notes[i] = n.copy(
                        width = (n.width + dw).coerceIn(140f, BOARD_W - n.x),
                        height = (n.height + dh).coerceIn(120f, BOARD_H - n.y)
                    )
                }
            },
            onCommit = { id ->
                notes.firstOrNull { it.id == id }?.let { repo.save(it) }
            }
        )
    } else {
        EditorScreen(
            note = open,
            onUpdate = { updated ->
                val i = notes.indexOfFirst { it.id == updated.id }
                // Ignored if the note was already deleted
                if (i >= 0) {
                    notes[i] = updated
                    repo.save(updated)
                }
            },
            onDelete = {
                notes.removeAll { it.id == open.id }
                repo.delete(open.id)
                openId = null
            },
            onBack = { openId = null }
        )
    }
}

