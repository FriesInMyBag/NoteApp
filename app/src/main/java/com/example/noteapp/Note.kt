package com.example.noteapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

const val MAX_PAGES = 300
const val MAX_CHARS = 10_000
const val BOARD_W = 3000f
const val BOARD_H = 4000f

// x, y, width, height are in dp on the board
data class Note(
    val id: String = UUID.randomUUID().toString(),
    val pages: List<String> = listOf(""),
    val x: Float = 200f,
    val y: Float = 200f,
    val width: Float = 260f,
    val height: Float = 260f
)

object NoteRepository {

    private fun dir(context: Context): File =
        File(context.filesDir, "notes").apply { mkdirs() }

    fun loadAll(context: Context): List<Note> =
        dir(context).listFiles { f -> f.extension == "json" }
            ?.mapNotNull { runCatching { fromJson(it.readText()) }.getOrNull() }
            ?: emptyList()

    fun save(context: Context, note: Note) {
        File(dir(context), "${note.id}.json").writeText(toJson(note))
    }

    // Removes the file completely from storage
    fun delete(context: Context, id: String) {
        File(dir(context), "$id.json").delete()
    }

    private fun toJson(n: Note): String = JSONObject().apply {
        put("id", n.id)
        put("x", n.x.toDouble())
        put("y", n.y.toDouble())
        put("width", n.width.toDouble())
        put("height", n.height.toDouble())
        put("pages", JSONArray(n.pages))
    }.toString()

    private fun fromJson(s: String): Note {
        val o = JSONObject(s)
        val arr = o.getJSONArray("pages")
        return Note(
            id = o.getString("id"),
            pages = List(arr.length()) { arr.getString(it) },
            x = o.getDouble("x").toFloat(),
            y = o.getDouble("y").toFloat(),
            width = o.getDouble("width").toFloat(),
            height = o.getDouble("height").toFloat()
        )
    }
}
