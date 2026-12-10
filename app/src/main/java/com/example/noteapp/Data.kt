package com.example.noteapp

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

const val MAX_CHARS = 10_000

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val body: String = "",
    val updatedAt: Long = System.currentTimeMillis()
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

@Dao
interface NoteDao {
    // Notes
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    // Boxes
    @Query("SELECT * FROM boxes WHERE noteId = :noteId")
    fun observeBoxes(noteId: Long): Flow<List<BoxEntity>>

    @Insert
    suspend fun insertBox(box: BoxEntity): Long

    @Update
    suspend fun updateBox(box: BoxEntity)

    @Delete
    suspend fun deleteBox(box: BoxEntity)

    @Query("DELETE FROM boxes WHERE noteId = :noteId")
    suspend fun deleteBoxesForNote(noteId: Long)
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

@Database(entities = [NoteEntity::class, BoxEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao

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
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
 
