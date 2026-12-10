package com.example.noteapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NoteAppTheme { App() }
        }
    }
}

@Composable
fun App() {
    val context = LocalContext.current
    val notes = remember {
        mutableStateListOf<Note>().apply { addAll(NoteRepository.loadAll(context)) }
    }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    val current = openId
    if (current == null) {
        BoardScreen(
            notes = notes,
            onOpen = { openId = it },
            onCreate = {
                val n = Note()
                notes.add(n)
                NoteRepository.save(context, n)
                openId = n.id
            }
        )
    } else {
        EditorScreen(noteId = current, notes = notes, onBack = { openId = null })
    }
}
 
