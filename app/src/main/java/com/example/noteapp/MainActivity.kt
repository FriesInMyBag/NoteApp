package com.example.noteapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

val Orange = Color(0xFFFF8A00)
val DotColor = Color(0xFFFFD9B0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = AppDatabase.get(this).noteDao()
        setContent {
            NoteAppTheme { NoteApp(dao) }
        }
    }
}

@Composable
fun NoteAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Orange,
            background = Color.White,
            surface = Color.White
        ),
        content = content
    )
}

@Composable
fun NoteApp(dao: NoteDao) {
    var editingId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()

    val id = editingId
    if (id != null) {
        EditorScreen(dao = dao, noteId = id, onClose = { editingId = null })
    } else {
        NoteListScreen(
            dao = dao,
            onOpen = { editingId = it },
            onNew = { scope.launch { editingId = dao.insert(NoteEntity()) } }
        )
    }
}

@Composable
fun DottedBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .drawBehind {
                val step = 22.dp.toPx()
                var y = step / 2f
                while (y < size.height) {
                    var x = step / 2f
                    while (x < size.width) {
                        drawCircle(color = DotColor, radius = 2.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
    ) {
        content()
    }
}

@Composable
fun NoteListScreen(dao: NoteDao, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val notes by dao.observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var pendingDelete by remember { mutableStateOf<NoteEntity?>(null) }

    DottedBackground {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text(
                "My Notes",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Orange
            )
            Spacer(Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(notes) { note ->
                    Card(
                        onClick = { onOpen(note.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Orange)
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Text(
                                note.title.ifBlank { "Untitled" },
                                fontWeight = FontWeight.Bold,
                                color = Orange,
                                fontSize = 18.sp,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                note.body.ifBlank { "No text yet" },
                                color = Color.DarkGray,
                                maxLines = 2
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Delete",
                                color = Orange,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .clickable { pendingDelete = note }
                                    .padding(4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Orange "+" button in the bottom-right corner
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .size(64.dp)
                .clip(CircleShape)
                .background(Orange)
                .clickable(onClick = onNew),
            contentAlignment = Alignment.Center
        ) {
            Text("+", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        }
    }

    // Confirmation before a note is permanently deleted
    pendingDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color.White,
            title = {
                Text("Delete note?", fontWeight = FontWeight.Bold, color = Orange)
            },
            text = {
                Text("\"${note.title.ifBlank { "Untitled" }}\" and all its boxes will be permanently deleted.")
            },
            confirmButton = {
                TextButton(onClick = {
                    val id = note.id
                    pendingDelete = null
                    scope.launch {
                        dao.deleteBoxesForNote(id)
                        dao.deleteNoteById(id)
                    }
                }) {
                    Text("Delete", color = Orange, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = Color.DarkGray)
                }
            }
        )
    }
}

@Composable
fun EditorScreen(dao: NoteDao, noteId: Long, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    val boxes by dao.observeBoxes(noteId).collectAsState(initial = emptyList())

    BackHandler(onBack = onClose)

    LaunchedEffect(noteId) {
        dao.getById(noteId)?.let {
            title = it.title
            body = it.body
        }
        loaded = true
    }

    LaunchedEffect(title, body) {
        if (loaded) {
            dao.update(
                NoteEntity(id = noteId, title = title, body = body, updatedAt = System.currentTimeMillis())
            )
        }
    }

    val pageShape = RoundedCornerShape(28.dp)

    DottedBackground {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            // "X" button in the top-left corner
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Orange.copy(alpha = 0.15f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Text("X", color = Orange, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            Spacer(Modifier.height(16.dp))

            BasicTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Orange
                ),
                cursorBrush = SolidColor(Orange),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Text(
                "${body.length} / $MAX_CHARS",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.End)
            )

            Spacer(Modifier.height(8.dp))

            // The white, rounded page. Boxes sit on top of the text.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(pageShape)
                    .background(Color.White)
                    .border(BorderStroke(1.dp, Orange), pageShape)
            ) {
                BasicTextField(
                    value = body,
                    onValueChange = { if (it.length <= MAX_CHARS) body = it },
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        lineHeight = 27.sp,
                        color = Color.Black
                    ),
                    cursorBrush = SolidColor(Orange),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                )

                boxes.forEach { box ->
                    BoxItem(
                        box = box,
                        onSave = { updated -> scope.launch { dao.updateBox(updated) } },
                        onDelete = { scope.launch { dao.deleteBox(box) } }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // "+ Box" button adds a new box to the page
            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .clip(RoundedCornerShape(50))
                    .background(Orange)
                    .clickable {
                        scope.launch {
                            dao.insertBox(
                                BoxEntity(
                                    noteId = noteId,
                                    x = 30f + boxes.size * 16f,
                                    y = 60f + boxes.size * 16f
                                )
                            )
                        }
                    }
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            ) {
                Text("+ Box", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BoxItem(
    box: BoxEntity,
    onSave: (BoxEntity) -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current.density

    var x by remember(box.id) { mutableFloatStateOf(box.x) }
    var y by remember(box.id) { mutableFloatStateOf(box.y) }
    var w by remember(box.id) { mutableFloatStateOf(box.width) }
    var h by remember(box.id) { mutableFloatStateOf(box.height) }
    var text by remember(box.id) { mutableStateOf(box.text) }

    fun save() {
        onSave(box.copy(x = x, y = y, width = w, height = h, text = text))
    }

    // Save the box text whenever it changes
    LaunchedEffect(text) {
        if (text != box.text) save()
    }

    val boxShape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .offset(x.dp, y.dp)
            .size(w.dp, h.dp)
            .clip(boxShape)
            .background(Color.White)
            .border(BorderStroke(1.5.dp, Orange), boxShape)
    ) {
        Column(Modifier.fillMaxSize()) {
            // Top strip: drag it to move the box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .background(Orange.copy(alpha = 0.12f))
                    .pointerInput(box.id) {
                        detectDragGestures(
                            onDragEnd = { save() }
                        ) { _, drag ->
                            x = (x + drag.x / density).coerceAtLeast(0f)
                            y = (y + drag.y / density).coerceAtLeast(0f)
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "  Move",
                    color = Orange,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 6.dp)
                )
                Text(
                    "Delete  ",
                    color = Orange,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clickable(onClick = onDelete)
                )
            }

            // Text area inside the box
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Color.Black
                ),
                cursorBrush = SolidColor(Orange),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(12.dp)
            )
        }

        // Orange corner dot: drag it to resize the box
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Orange)
                .pointerInput(box.id) {
                    detectDragGestures(
                        onDragEnd = { save() }
                    ) { _, drag ->
                        w = (w + drag.x / density).coerceAtLeast(120f)
                        h = (h + drag.y / density).coerceAtLeast(90f)
                    }
                }
        )
    }
}
