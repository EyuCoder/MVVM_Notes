package com.codexo.notes

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.codexo.notes.data.Note
import com.codexo.notes.data.NoteDao
import com.codexo.notes.data.NoteRepository
import com.codexo.notes.data.SortBy
import com.codexo.notes.data.arrange
import com.codexo.notes.markdown.MarkdownParser
import com.codexo.notes.markdown.children
import com.codexo.notes.ui.editor.EditorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.commonmark.node.ListItem
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeDao(vararg notes: Note) : NoteDao {
    val rows = MutableStateFlow(notes.associateBy { it.id })
    val all get() = rows.value.values.toList()

    override fun observeAll() = rows.map { it.values.toList() }
    override suspend fun getAll() = all
    override suspend fun get(id: Long) = rows.value[id]
    override suspend fun insert(note: Note): Long {
        val id = if (note.id == 0L) (rows.value.keys.maxOrNull() ?: 0) + 1 else note.id
        rows.value += id to note.copy(id = id)
        return id
    }
    override suspend fun insertAll(notes: List<Note>) = notes.forEach { insert(it) }
    override suspend fun update(note: Note) { if (note.id in rows.value) rows.value += note.id to note }
    override suspend fun delete(note: Note) { rows.value -= note.id }
    override suspend fun clear() { rows.value = emptyMap() }
    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        rows.value += id to rows.value.getValue(id).copy(favorite = favorite)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class NotesTest {

    private val dispatcher = StandardTestDispatcher()
    private val existing = Note(id = 7, createdAt = 1, title = "Shop", note = "- [ ] milk", lastUpdatedAt = 2)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.editor(dao: FakeDao, id: Long, repository: NoteRepository = NoteRepository(dao)) =
        EditorViewModel(SavedStateHandle(mapOf("noteId" to id)), repository, this).also { advanceUntilIdle() }

    private fun TestScope.settle() {
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
    }

    @Test
    fun `typing saves a new note once`() = runTest(dispatcher) {
        val dao = FakeDao()
        val editor = editor(dao, 0)
        editor.saveNow()
        settle()
        assertTrue("an empty note is not stored", dao.all.isEmpty())

        editor.title.setTextAndPlaceCursorAtEnd("Idea")
        settle()
        editor.body.setTextAndPlaceCursorAtEnd("text")
        editor.saveNow()
        settle()
        assertEquals(listOf("Idea" to "text"), dao.all.map { it.title to it.note })
    }

    @Test
    fun `opening a note does not change it`() = runTest(dispatcher) {
        val dao = FakeDao(existing)
        editor(dao, 7).saveNow()
        settle()
        assertEquals(listOf(existing), dao.all)
    }

    @Test
    fun `a favorite keeps the edit date`() = runTest(dispatcher) {
        val dao = FakeDao(existing)
        editor(dao, 7).toggleFavorite()
        settle()
        assertEquals(listOf(existing.copy(favorite = true)), dao.all)
    }

    @Test
    fun `a favorite set before the first save is kept`() = runTest(dispatcher) {
        val dao = FakeDao()
        val editor = editor(dao, 0)
        editor.toggleFavorite()
        editor.title.setTextAndPlaceCursorAtEnd("Idea")
        settle()
        assertTrue(dao.all.single().favorite)
    }

    @Test
    fun `a task ticked in the preview changes the text`() = runTest(dispatcher) {
        val dao = FakeDao(existing)
        val editor = editor(dao, 7)
        val item = MarkdownParser.parse(existing.note).firstChild.children().first() as ListItem
        editor.toggleTask(existing.note, item)
        settle()
        assertEquals("- [x] milk", dao.all.single().note)
        editor.toggleTask(existing.note, item)
        settle()
        assertEquals("a tap on an outdated preview is ignored", "- [x] milk", dao.all.single().note)
    }

    @Test
    fun `undo brings back the last edits and nothing resurrects a deleted note`() = runTest(dispatcher) {
        val dao = FakeDao(existing)
        val repository = NoteRepository(dao)
        val editor = editor(dao, 7, repository)
        editor.body.setTextAndPlaceCursorAtEnd("unsaved")
        editor.delete()
        editor.saveNow()
        settle()
        assertTrue(dao.all.isEmpty())
        repository.restore(repository.deletions.first())
        assertEquals("unsaved", dao.all.single().note)
        assertEquals(7L, dao.all.single().id)
    }

    @Test
    fun `search looks in titles and text, and favorites can be pinned`() {
        val a = Note(id = 1, title = "banana", note = "yellow fruit", lastUpdatedAt = 3, createdAt = 1)
        val b = Note(id = 2, title = "Apple", note = "red fruit", lastUpdatedAt = 2, createdAt = 2, favorite = true)
        val c = Note(id = 3, title = "carrot", note = "100% root", lastUpdatedAt = 1, createdAt = 3)
        val notes = listOf(c, a, b)
        assertEquals(listOf(a, b, c), notes.arrange("", SortBy.MODIFIED, false))
        assertEquals(listOf(b, a, c), notes.arrange("", SortBy.MODIFIED, true))
        assertEquals(listOf(b, a, c), notes.arrange("", SortBy.TITLE, false))
        assertEquals(listOf(a, b, c), notes.arrange("", SortBy.CREATED, false))
        assertEquals(listOf(a), notes.arrange(" FRUIT yell ", SortBy.TITLE, false))
        assertEquals(listOf(c), notes.arrange("%", SortBy.TITLE, false))
    }
}
