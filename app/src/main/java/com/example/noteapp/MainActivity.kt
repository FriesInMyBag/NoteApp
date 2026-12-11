package com.example.noteapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = Orange,
                    onPrimary = White,
                    background = White,
                    surface = White,
                    onSurface = Black
                )
            ) {
                App()
            }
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
 
