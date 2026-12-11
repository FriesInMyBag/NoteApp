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

data class Note(
    val id: String = UUID.randomUUID().toString(),
    val pages: List<String> = listOf(""),
    val x: Float = 200f,
    val y: Float = 200f,
    val width: Float = 320f,
    val height: Float = 320f
)

object NoteRepository {

    private fun dir(context: Context): File =
        File(context.filesDir, "notes").apply { if (!exists()) mkdirs() }

    fun loadAll(context: Context): List<Note> =
        dir(context).listFiles { f -> f.extension == "json" }
            ?.mapNotNull { file ->
                runCatching { fromJson(JSONObject(file.readText())) }.getOrNull()
            }
            ?: emptyList()

    fun save(context: Context, note: Note) {
        File(dir(context), "${note.id}.json").writeText(toJson(note).toString())
    }

    fun delete(context: Context, id: String) {
        File(dir(context), "$id.json").delete()
    }

    private fun toJson(note: Note): JSONObject = JSONObject().apply {
        put("id", note.id)
        put("pages", JSONArray(note.pages))
        put("x", note.x.toDouble())
        put("y", note.y.toDouble())
        put("width", note.width.toDouble())
        put("height", note.height.toDouble())
    }

    private fun fromJson(o: JSONObject): Note {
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
