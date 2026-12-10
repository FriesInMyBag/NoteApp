package com.example.noteapp

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BoardScreen(
    notes: List<StickyNote>,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onMove: (String, Float, Float) -> Unit,
    onResize: (String, Float, Float) -> Unit,
    onCommit: (String) -> Unit
) {
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .horizontalScroll(hScroll)
                .verticalScroll(vScroll)
        ) {
            // The dotted board. Notes are children, so they scroll with it.
            Box(
                Modifier
                    .size(BOARD_W.dp, BOARD_H.dp)
                    .background(Color.White)
                    .drawBehind {
                        val step = 28.dp.toPx()
                        val radius = 2.dp.toPx()
                        var x = step / 2
                        while (x < size.width) {
                            var y = step / 2
                            while (y < size.height) {
                                drawCircle(Orange, radius, Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                    }
            ) {
                notes.forEach { note ->
                    StickyNoteCard(
                        note = note,
                        onOpen = { onOpen(note.id) },
                        onMove = { dx, dy -> onMove(note.id, dx, dy) },
                        onResize = { dw, dh -> onResize(note.id, dw, dh) },
                        onCommit = { onCommit(note.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = onAdd,
            containerColor = Orange,
            contentColor = Color.Black,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Text("+", fontSize = 28.sp)
        }
    }
}

@Composable
fun StickyNoteCard(
    note: StickyNote,
    onOpen: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onCommit: () -> Unit
) {
    val density = LocalDensity.current.density

    Box(
        Modifier
            .offset(note.x.dp, note.y.dp)
            .size(note.width.dp, note.height.dp)
            .shadow(4.dp)
            .background(Color.White)
            .border(2.dp, Orange)
    ) {
        Column(Modifier.fillMaxSize()) {
            // Header: drag to move, tap to open
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Orange)
                    .pointerInput(note.id) {
                        detectDragGestures(
                            onDragEnd = { onCommit() },
                            onDragCancel = { onCommit() }
                        ) { change, drag ->
                            change.consume()
                            onMove(drag.x / density, drag.y / density)
                        }
                    }
                    .clickable { onOpen() },
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = note.title,
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }

            // Body: preview of the first page, black serif text
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable { onOpen() }
                    .padding(8.dp)
            ) {
                Text(
                    text = note.pages.firstOrNull().orEmpty().ifBlank { "Empty note" },
                    color = Color.Black,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Resize handle in the bottom-right corner
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(24.dp)
                .pointerInput(note.id) {
                    detectDragGestures(
                        onDragEnd = { onCommit() },
                        onDragCancel = { onCommit() }
                    ) { change, drag ->
                        change.consume()
                        onResize(drag.x / density, drag.y / density)
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawLine(
                    color = Orange,
                    start = Offset(size.width, size.height * 0.4f),
                    end = Offset(size.width * 0.4f, size.height),
                    strokeWidth = 3f
                )
                drawLine(
                    color = Orange,
                    start = Offset(size.width, size.height * 0.7f),
                    end = Offset(size.width * 0.7f, size.height),
                    strokeWidth = 3f
                )
            }
        }
    }
}

