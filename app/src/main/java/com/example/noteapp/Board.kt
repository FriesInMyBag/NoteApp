package com.example.noteapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val BOARD_W = 3000f
const val BOARD_H = 4000f

private const val DOT_SPACING_DP = 40f
private const val DOT_RADIUS_DP = 3f
private const val MIN_NOTE_W = 160f
private const val MAX_NOTE_W = 900f
private const val MIN_NOTE_H = 160f
private const val MAX_NOTE_H = 1200f

@OptIn(ExperimentalMaterial3Api::class)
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
                        modifier = Modifier.size(width = 120.dp, height = 36.dp)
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
                                    width = (it.width + dw).coerceIn(MIN_NOTE_W, MAX_NOTE_W),
                                    height = (it.height + dh).coerceIn(MIN_NOTE_H, MAX_NOTE_H)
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

@Composable
private fun DotBackground() {
    Canvas(Modifier.fillMaxSize()) {
        val spacing = DOT_SPACING_DP.dp.toPx()
        val radius = DOT_RADIUS_DP.dp.toPx()
        var x = spacing / 2f
        while (x < size.width) {
            var y = spacing / 2f
            while (y < size.height) {
                drawCircle(color = Orange, radius = radius, center = Offset(x, y))
                y += spacing
            }
            x += spacing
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
    val shape = RoundedCornerShape(20.dp)

    Box(
        Modifier
            .offset(x = note.x.dp, y = note.y.dp)
            .size(width = note.width.dp, height = note.height.dp)
            .shadow(4.dp, shape)
            .clip(shape)
            .background(White)
            .border(1.dp, Orange, shape)
            .clickable(onClick = onOpen)
            .pointerInput(note.id) {
                detectDragGestures(
                    onDragEnd = onDragEnd,
                    onDrag = { change, drag ->
                        change.consume()
                        onMove(drag.x / density, drag.y / density)
                    }
                )
            }
    ) {
        Text(
            text = note.pages.firstOrNull().orEmpty(),
            color = Black,
            fontFamily = FontFamily.Serif,
            fontSize = 16.sp,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(14.dp)
        )

        // Resize handle in the bottom-right corner
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(28.dp)
                .pointerInput(note.id) {
                    detectDragGestures(
                        onDragEnd = onDragEnd,
                        onDrag = { change, drag ->
                            change.consume()
                            onResize(drag.x / density, drag.y / density)
                        }
                    )
                }
        )
    }
}

private fun updateNote(
    notes: SnapshotStateList<Note>,
    id: String,
    transform: (Note) -> Note
) {
    val index = notes.indexOfFirst { it.id == id }
    if (index >= 0) {
        notes[index] = transform(notes[index])
    }
}
 
