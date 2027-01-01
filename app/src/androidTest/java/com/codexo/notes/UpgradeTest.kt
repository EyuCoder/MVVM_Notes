package com.codexo.notes

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.codexo.notes.data.Note
import com.codexo.notes.data.NoteDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpgradeTest {

    /** The statements and schema hash are copied from the published 1.0.1 release. */
    @Test
    fun notesFromVersionOneSurvive() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "upgrade_test"
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
            old.execSQL("CREATE TABLE IF NOT EXISTS `note_table` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `created_at` INTEGER NOT NULL, `title` TEXT NOT NULL, `note` TEXT NOT NULL, `favorite` INTEGER NOT NULL, `last_updated_at` INTEGER NOT NULL, `bg_color` INTEGER NOT NULL, `archived` INTEGER NOT NULL)")
            old.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
            old.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'afd2b0d2fcabc418d2cf78d7517abfb9')")
            old.execSQL("INSERT INTO note_table VALUES (5, 1, 'Tasks', 'a\nb', 1, 2, -197922, 0)")
            old.version = 1
        }
        val database = Room.databaseBuilder(context, NoteDatabase::class.java, name).build()
        try {
            val notes = runBlocking { database.noteDao().getAll() }
            assertEquals(listOf(Note(5, 1, "Tasks", "a\nb", true, 2, -197922, false)), notes)
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }
}
