package com.example.noteapp

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

const val MAX_PAGES = 300
const val MAX_CHARS = 10_000
const val BOARD_W = 3000f   // board size in dp
const val BOARD_H = 4000f

data class StickyNote(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled",
    val x: Float = 120f,
    val y: Float = 120f,
    val width: Float = 200f,
    val height: Float = 220f,
    val pages: List<String> = listOf("")
)

class NoteRepository(context: Context) {

    private val dir = File(context.filesDir, "notes").apply { mkdirs() }

    // One thread, so writes and deletes run in order and never race
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))

    fun loadAll(): MutableList<StickyNote> {
        return dir.listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file -> runCatching { fromJson(file.readText()) }.getOrNull() }
            ?.toMutableList()
            ?: mutableListOf()
    }

    fun save(note: StickyNote) {
        val json = toJson(note).toString()
        io.launch {
            File(dir, "${note.id}.json").writeText(json)
        }
    }

    fun delete(id: String) {
        io.launch {
            File(dir, "$id.json").delete()
        }
    }

    private fun toJson(n: StickyNote): JSONObject = JSONObject().apply {
        put("id", n.id)
        put("title", n.title)
        put("x", n.x.toDouble())
        put("y", n.y.toDouble())
        put("width", n.width.toDouble())
        put("height", n.height.toDouble())
        put("pages", JSONArray(n.pages))
    }

    private fun fromJson(text: String): StickyNote {
        val o = JSONObject(text)
        val arr = o.getJSONArray("pages")
        return StickyNote(
            id = o.getString("id"),
            title = o.getString("title"),
            x = o.getDouble("x").toFloat(),
            y = o.getDouble("y").toFloat(),
            width = o.getDouble("width").toFloat(),
            height = o.getDouble("height").toFloat(),
            pages = List(arr.length()) { arr.getString(it) }
        )
    }
}
 
