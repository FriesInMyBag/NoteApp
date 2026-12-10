package com.example.noteapp

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun EditorScreen(
    note: StickyNote,
    onUpdate: (StickyNote) -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    var draft by remember { mutableStateOf(note) }
    val latest by rememberUpdatedState(draft)
    var confirmDelete by remember { mutableStateOf(false) }

    // Save 600 ms after the last change, so typing doesn't write on every key
    LaunchedEffect(draft) {
        if (draft == note) return@LaunchedEffect
        delay(600)
        onUpdate(draft)
    }

    // Save any unsaved changes when leaving the editor
    DisposableEffect(note.id) {
        onDispose { onUpdate(latest) }
    }

    BackHandler { onBack() }

    fun setPage(index: Int, text: String) {
        val pages = draft.pages.toMutableList()
        pages[index] = text
        draft = draft.copy(pages = pages)
    }

    Scaffold(
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Orange)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text("Back", color = Color.Black, fontFamily = FontFamily.Serif)
                }
                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { draft = draft.copy(title = it.take(60)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(
                        color = Color.Black,
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.sp
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Black,
                        unfocusedBorderColor = Color.Black,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        cursorColor = Color.Black
                    )
                )
                TextButton(onClick = { confirmDelete = true }) {
                    Text("Delete", color = Color.Black, fontFamily = FontFamily.Serif)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            itemsIndexed(draft.pages) { index, page ->
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        text = "Page ${index + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.Black
                    )
                    OutlinedTextField(
                        value = page,
                        onValueChange = { setPage(index, it.take(MAX_CHARS)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 6,
                        textStyle = TextStyle(
                            color = Color.Black,
                            fontFamily = FontFamily.Serif,
                            fontSize = 16.sp
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Orange,
                            unfocusedBorderColor = Orange,
                            cursorColor = Color.Black
                        )
                    )
                    Text(
                        text = "${page.length} / $MAX_CHARS",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }

            item {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${draft.pages.size} / $MAX_PAGES pages",
                        color = Color.Black,
                        fontFamily = FontFamily.Serif
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { draft = draft.copy(pages = draft.pages + "") },
                        enabled = draft.pages.size < MAX_PAGES,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Orange,
                            contentColor = Color.Black
                        )
                    ) {
                        Text("Add page", fontFamily = FontFamily.Serif)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete note?", fontFamily = FontFamily.Serif) },
            text = {
                Text(
                    "This permanently deletes this note and all of its pages from storage.",
                    fontFamily = FontFamily.Serif
                )
            },
            confirmButton = {
                TextButton(onClick = onDelete) {
                    Text("Delete", color = Color.Black, fontFamily = FontFamily.Serif)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel", color = Color.Black, fontFamily = FontFamily.Serif)
                }
            }
        )
    }
}

