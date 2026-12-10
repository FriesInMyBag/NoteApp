package com.example.noteapp

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.noteapp.R


@Composable
fun BoardScreen(
    notes: SnapshotStateList<Note>,
    onOpen: (String) -> Unit,
    onCreate: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

        Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Image(
                        painter = painterResource(id = R.drawable.logo),
                        contentDescription = "NoteApp logo",
                        modifier = Modifier.height(36.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = White)
            )
        },
        containerColor = White,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreate,
                containerColor = Orange,
                contentColor = White,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("+", fontSize = 26.sp)
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .horizontalScroll(hScroll)
                .verticalScroll(vScroll)
        ) {
            Box(Modifier.size(BOARD_W.dp, BOARD_H.dp)) {
                DotBackground()

                notes.forEach { note ->
                    StickyNoteCard(
                        note = note,
                        density = density,
                        onMove = { dx, dy ->
                            updateNote(notes, note.id) {
                                it.copy(
                                    x = (it.x + dx).coerceIn(0f, BOARD_W - it.width),
                                    y = (it.y + dy).coerceIn(0f, BOARD_H - it.height)
                                )
                            }
                        },
                        onResize = { dw, dh ->
                            updateNote(notes, note.id) {
                                it.copy(
                                    width = (it.width + dw).coerceIn(160f, 900f),
                                    height = (it.height + dh).coerceIn(160f, 1200f)
                                )
                            }
                        },
                        onDragEnd = {
                            notes.find { it.id == note.id }?.let { NoteRepository.save(context, it) }
                        },
                        onOpen = { onOpen(note.id) }
                    )
                }
            }
        }
    }
}

private fun updateNote(notes: SnapshotStateList<Note>, id: String, transform: (Note) -> Note) {
    val i = notes.indexOfFirst { it.id == id }
    if (i >= 0) notes[i] = transform(notes[i])
}

@Composable
private fun DotBackground() {
    Canvas(Modifier.matchParentSize()) {
        val step = 60.dp.toPx()
        val radius = 3.dp.toPx()
        var y = step / 2
        while (y < size.height) {
            var x = step / 2
            while (x < size.width) {
                drawCircle(Orange, radius = radius, center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
private fun StickyNoteCard(
    note: Note,
    density: Float,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onOpen: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    val firstPage = note.pages.firstOrNull().orEmpty()
    val title = firstPage.lineSequence().firstOrNull()?.take(30)?.ifBlank { "Untitled" } ?: "Untitled"

    Box(
        Modifier
            .offset(note.x.dp, note.y.dp)
            .size(note.width.dp, note.height.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(White)
            .border(2.dp, Orange, shape)
    ) {
        Column(Modifier.fillMaxSize()) {
            // Header: drag this bar to move the note
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Orange)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(onDragEnd = { onDragEnd() }) { change, drag ->
                            change.consume()
                            onMove(drag.x / density, drag.y / density)
                        }
                    }
            ) {
                Text(
                    text = title,
                    color = White,
                    fontSize = 16.sp,
                    fontFamily = FontFamily.Serif,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Body: tap to open the book editor
            Text(
                text = firstPage.take(200),
                color = Black,
                fontSize = 14.sp,
                fontFamily = FontFamily.Serif,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .padding(14.dp),
                overflow = TextOverflow.Ellipsis
            )
        }

        // Resize handle, bottom-right corner
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(30.dp)
                .pointerInput(Unit) {
                    detectDragGestures(onDragEnd = { onDragEnd() }) { change, drag ->
                        change.consume()
                        onResize(drag.x / density, drag.y / density)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(10.dp)
                    .background(Orange, CircleShape)
            )
        }
    }
}
 
