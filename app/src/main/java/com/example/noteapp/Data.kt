package com.example.noteapp
 
import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
 
const val MAX_CHARS = 10_000          // characters per page
const val MAX_PAGES_PER_NOTE = 300    // pages allowed per note
 
// Splits text into pages of at most MAX_CHARS characters.
// Avoids cutting an emoji (surrogate pair) across two pages.
fun splitIntoPages(text: String): List<String> {
    if (text.length <= MAX_CHARS) return listOf(text)
    val pages = mutableListOf<String>()
    var start = 0
    while (start < text.length) {
        var end = minOf(start + MAX_CHARS, text.length)
        if (end < text.length && text[end - 1].isHighSurrogate()) end--
        pages += text.substring(start, end)
        start = end
    }
    return pages
}
 
// Stroke points are stored as "x,y x,y x,y" relative to the box, in dp.
fun encodePoints(points: List<Pair<Float, Float>>): String =
    points.joinToString(" ") { "${it.first},${it.second}" }
 
fun decodePoints(encoded: String): List<Pair<Float, Float>> =
    encoded.split(" ").filter { it.isNotBlank() }.map {
        val (x, y) = it.split(",")
        x.toFloat() to y.toFloat()
    }
 
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val body: String = "",          // legacy column, no longer written; content lives in PageEntity
    val updatedAt: Long = System.currentTimeMillis()
)
 
@Entity(
    tableName = "pages",
    indices = [Index(value = ["noteId", "pageIndex"], unique = true)]
)
data class PageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val pageIndex: Int,
    val body: String = ""
)
 
// A box sits on a note's page. x, y, width and height are in dp.
@Entity(tableName = "boxes")
data class BoxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val x: Float = 40f,
    val y: Float = 40f,
    val width: Float = 220f,
    val height: Float = 140f,
    val text: String = ""
)
 
// One freehand stroke drawn inside a box.
@Entity(tableName = "strokes")
data class StrokeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val boxId: Long,
    val points: String = ""
)
 
@Dao
abstract class NoteDao {
    // Notes
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    abstract fun observeAll(): Flow<List<NoteEntity>>
 
    @Query("SELECT * FROM notes WHERE id = :id")
    abstract suspend fun getById(id: Long): NoteEntity?
 
    @Insert
    abstract suspend fun insert(note: NoteEntity): Long
 
    @Update
    abstract suspend fun update(note: NoteEntity)
 
    // Updates the title and the last-edited time of a note
    @Query("UPDATE notes SET title = :title, updatedAt = :updatedAt WHERE id = :noteId")
    abstract suspend fun touchNote(noteId: Long, title: String, updatedAt: Long)
 
    @Query("DELETE FROM notes WHERE id = :id")
    abstract suspend fun deleteNoteById(id: Long)
 
    // Pages
    @Query("SELECT * FROM pages WHERE noteId = :noteId ORDER BY pageIndex")
    abstract fun observePages(noteId: Long): Flow<List<PageEntity>>
 
    // Page 0 of every note, used for the note list preview
    @Query("SELECT * FROM pages WHERE pageIndex = 0")
    abstract fun observeFirstPages(): Flow<List<PageEntity>>
 
    @Query("SELECT COUNT(*) FROM pages WHERE noteId = :noteId")
    abstract suspend fun pageCount(noteId: Long): Int
 
    @Insert
    abstract suspend fun insertPage(page: PageEntity): Long
 
    // Saves the text of one page
    @Update
    abstract suspend fun updatePage(page: PageEntity)
 
    @Query("DELETE FROM pages WHERE noteId = :noteId")
    abstract suspend fun deletePagesForNote(noteId: Long)
 
    // Adds an empty page at the end of a note.
    // Returns the new page index, or null when the note already has MAX_PAGES_PER_NOTE pages.
    @Transaction
    open suspend fun addPage(noteId: Long): Int? {
        val count = pageCount(noteId)
        if (count >= MAX_PAGES_PER_NOTE) return null
        insertPage(PageEntity(noteId = noteId, pageIndex = count, body = ""))
        return count
    }
 
    // Boxes
    @Query("SELECT * FROM boxes WHERE noteId = :noteId")
    abstract fun observeBoxes(noteId: Long): Flow<List<BoxEntity>>
 
    @Insert
    abstract suspend fun insertBox(box: BoxEntity): Long
 
    @Update
    abstract suspend fun updateBox(box: BoxEntity)
 
    @Query("DELETE FROM boxes WHERE id = :boxId")
    abstract suspend fun deleteBoxById(boxId: Long)
 
    @Query("DELETE FROM boxes WHERE noteId = :noteId")
    abstract suspend fun deleteBoxesForNote(noteId: Long)
 
    // Strokes
    @Query("SELECT * FROM strokes WHERE boxId = :boxId")
    abstract fun observeStrokes(boxId: Long): Flow<List<StrokeEntity>>
 
    @Insert
    abstract suspend fun insertStroke(stroke: StrokeEntity): Long
 
    @Query("DELETE FROM strokes WHERE boxId = :boxId")
    abstract suspend fun deleteStrokesForBox(boxId: Long)
 
    @Query("DELETE FROM strokes WHERE boxId IN (SELECT id FROM boxes WHERE noteId = :noteId)")
    abstract suspend fun deleteStrokesForNote(noteId: Long)
 
    // Full deletion. Each runs in one transaction, so nothing is left half-deleted.
    @Transaction
    open suspend fun deleteBoxCompletely(boxId: Long) {
        deleteStrokesForBox(boxId)
        deleteBoxById(boxId)
    }
 
    // Strokes go first because they are found through the boxes.
    @Transaction
    open suspend fun deleteNoteCompletely(noteId: Long) {
        deleteStrokesForNote(noteId)
        deleteBoxesForNote(noteId)
        deletePagesForNote(noteId)
        deleteNoteById(noteId)
    }
}
 
// Adds the boxes table without deleting existing notes
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `boxes` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`noteId` INTEGER NOT NULL, " +
                "`x` REAL NOT NULL, " +
                "`y` REAL NOT NULL, " +
                "`width` REAL NOT NULL, " +
                "`height` REAL NOT NULL, " +
                "`text` TEXT NOT NULL)"
        )
    }
}
 
// Adds pages and strokes, and moves each existing note body into page 0
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `pages` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`noteId` INTEGER NOT NULL, " +
                "`pageIndex` INTEGER NOT NULL, " +
                "`body` TEXT NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_pages_noteId_pageIndex` " +
                "ON `pages` (`noteId`, `pageIndex`)"
        )
        db.execSQL("INSERT INTO pages (noteId, pageIndex, body) SELECT id, 0, body FROM notes")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `strokes` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`boxId` INTEGER NOT NULL, " +
                "`points` TEXT NOT NULL)"
        )
    }
}
 
@Database(
    entities = [NoteEntity::class, PageEntity::class, BoxEntity::class, StrokeEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
 
    // Deletes a note and all its content, then shrinks the database file
    // so the removed data is not left behind on disk.
    suspend fun deleteNote(noteId: Long) = withContext(Dispatchers.IO) {
        noteDao().deleteNoteCompletely(noteId)
        compactStorage()
    }
 
    // VACUUM can fail while other connections are busy. The rows are
    // already deleted at this point, so a failed shrink is logged and ignored.
    fun compactStorage() {
        try {
            val db = openHelper.writableDatabase
            db.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            db.execSQL("VACUUM")
        } catch (e: Exception) {
            android.util.Log.w("AppDatabase", "Storage compaction skipped", e)
        }
    }
 
    companion object {
        @Volatile
        private var instance: AppDatabase? = null
 
        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "notes.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            // Overwrites deleted rows instead of leaving them in free pages
                            db.execSQL("PRAGMA secure_delete = ON")
                        }
                    })
                    .build()
                    .also { instance = it }
            }
    }
}
