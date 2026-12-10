package com.example.noteapp

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(noteId: String, notes: SnapshotStateList<Note>, onBack: () -> Unit) {
    val context = LocalContext.current
    val index = notes.indexOfFirst { it.id == noteId }
    if (index < 0) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val note = notes[index]
    val pagerState = rememberPagerState(pageCount = { note.pages.size })
    var showDelete by remember { mutableStateOf(false) }
    var jumpTo by remember { mutableStateOf<Int?>(null) }

    fun setPages(newPages: List<String>) {
        val i = notes.indexOfFirst { it.id == noteId }
        if (i >= 0) notes[i] = notes[i].copy(pages = newPages)
    }

    // Debounced auto-save: restarts on every change and writes 600 ms after the last one
    LaunchedEffect(note.pages) {
        delay(600)
        NoteRepository.save(context, note)
    }

    // Turns to a newly added page once the pager knows about it
    LaunchedEffect(jumpTo) {
        jumpTo?.let {
            pagerState.animateScrollToPage(it)
            jumpTo = null
        }
    }

    // Save when leaving the editor (skipped if the note was deleted)
    DisposableEffect(noteId) {
        onDispose {
            notes.find { it.id == noteId }?.let { NoteRepository.save(context, it) }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Delete note?") },
            text = { Text("This permanently deletes the note and all of its pages.") },
            confirmButton = {
                TextButton(onClick = {
                    val i = notes.indexOfFirst { it.id == noteId }
                    if (i >= 0) notes.removeAt(i)
                    NoteRepository.delete(context, noteId)
                    onBack()
                }) { Text("Delete", color = Orange) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = OrangeLight,
        topBar = {
            TopAppBar(
                title = { Text("Page ${pagerState.currentPage + 1} of ${note.pages.size}") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Back", color = Orange) }
                },
                actions = {
                    TextButton(onClick = { showDelete = true }) { Text("Delete", color = Orange) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = White)
            )
        },
        bottomBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        setPages(note.pages + "")
                        jumpTo = note.pages.size
                    },
                    enabled = note.pages.size < MAX_PAGES,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = White)
                ) { Text("Add page") }

                Text("${note.pages.size} / $MAX_PAGES pages")
            }
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            pageSpacing = 16.dp
        ) { page ->
            OutlinedTextField(
                value = note.pages[page],
                onValueChange = { text ->
                    if (text.length <= MAX_CHARS) {
                        val latest = notes.find { it.id == noteId }?.pages ?: return@OutlinedTextField
                        val updated = latest.toMutableList().also { it[page] = text }
                        setPages(updated)
                    }
                },
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(28.dp),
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
                ),
                supportingText = {
                    Text("${note.pages[page].length} / $MAX_CHARS characters")
                }
            )
        }
    }
}
 
