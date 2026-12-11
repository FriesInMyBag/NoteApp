package com.example.noteapp

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column as ColumnLayout
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun EditorScreen(
    noteId: String,
    notes: SnapshotStateList<Note>,
    onBack: () -> Unit
) {
    val note = notes.firstOrNull { it.id == noteId }
    if (note == null) {
        LaunchedEffect(noteId) { onBack() }
        return
    }
    EditorContent(note = note, notes = notes, onBack = onBack)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun EditorContent(
    note: Note,
    notes: SnapshotStateList<Note>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pages = remember(note.id) {
        mutableStateListOf<String>().apply { addAll(note.pages) }
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    var showDelete by rememberSaveable { mutableStateOf(false) }

    // Writes the given pages into the shared list and into storage.
    // If the note was deleted, it is no longer in the list, so nothing is saved.
    fun persist(list: List<String>) {
        val index = notes.indexOfFirst { it.id == note.id }
        if (index >= 0) {
            val updated = notes[index].copy(pages = list)
            notes[index] = updated
            NoteRepository.save(context, updated)
        }
    }

    // Auto-save 600 ms after the last change.
    val snapshot = pages.toList()
    LaunchedEffect(snapshot) {
        delay(600)
        persist(snapshot)
    }

    // Save any pending edits when leaving the editor.
    DisposableEffect(note.id) {
        onDispose { persist(pages.toList()) }
    }

    Scaffold(
        containerColor = White,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Page ${pagerState.currentPage + 1} of ${pages.size}",
                        color = Black
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Orange)
                    }
                },
                actions = {
                    IconButton(
                        enabled = pages.size < MAX_PAGES,
                        onClick = {
                            pages.add("")
                            scope.launch { pagerState.animateScrollToPage(pages.size - 1) }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add page", tint = Orange)
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete note", tint = Orange)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = White,
                    titleContentColor = Black
                )
            )
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) { pageIndex ->
            ColumnLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                OutlinedTextField(
                    value = pages[pageIndex],
                    onValueChange = { pages[pageIndex] = it.take(MAX_CHARS) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        lineHeight = 28.sp,
                        color = Black
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = White,
                        unfocusedContainerColor = White,
                        focusedBorderColor = Orange,
                        unfocusedBorderColor = Orange,
                        cursorColor = Orange
                    )
                )
                Text(
                    text = "${pages[pageIndex].length} / $MAX_CHARS characters",
                    color = Black,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete note?") },
            text = { Text("This permanently deletes this note and all of its pages.") },
            confirmButton = {
                TextButton(onClick = {
                    NoteRepository.delete(context, note.id)
                    notes.removeAll { it.id == note.id }
                    showDelete = false
                    onBack()
                }) {
                    Text("Delete", color = Orange)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) {
                    Text("Cancel", color = Orange)
                }
            }
        )
    }
}
