package com.codexo.notes.ui.editor

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codexo.notes.data.Note
import com.codexo.notes.data.NoteRepository
import com.codexo.notes.di.ApplicationScope
import com.codexo.notes.markdown.MarkdownParser
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.commonmark.node.ListItem

/** Edits one note and saves it as it changes. There is no save button to forget. */
@OptIn(ExperimentalFoundationApi::class)
@HiltViewModel
class EditorViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    private val repository: NoteRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    val title = TextFieldState()
    val body = TextFieldState()

    var color by mutableStateOf(Note.DEFAULT_COLOR)
        private set
    var favorite by mutableStateOf(false)
        private set

    /** Null until the note is first stored. */
    var lastEdited by mutableStateOf<Long?>(null)
        private set
    var loaded by mutableStateOf(false)
        private set

    val startsEmpty: Boolean = noteId == 0L

    private var noteId: Long
        get() = savedState[NOTE_ID] ?: 0L
        set(value) = savedState.set(NOTE_ID, value)

    private val saving = Mutex()

    /** What the database holds. Guarded by [saving]. */
    private var stored = Note()
    private var deleted = false

    init {
        viewModelScope.launch {
            repository.get(noteId)?.let { note ->
                stored = note
                title.setTextAndPlaceCursorAtEnd(note.title)
                body.setTextAndPlaceCursorAtEnd(note.note)
                title.undoState.clearHistory()
                body.undoState.clearHistory()
                color = note.bgColor
                favorite = note.favorite
                lastEdited = note.lastUpdatedAt
            }
            loaded = true
            snapshotFlow { Triple(title.text.toString(), body.text.toString(), color) }
                .drop(1)
                .collectLatest {
                    delay(AUTOSAVE_DELAY)
                    save()
                }
        }
    }

    fun pickColor(value: Int) {
        color = value
    }

    fun toggleFavorite() {
        favorite = !favorite
        viewModelScope.launch {
            saving.withLock {
                stored = stored.copy(favorite = favorite)
                if (stored.id != 0L) repository.setFavorite(stored.id, stored.favorite)
            }
        }
    }

    /** Ticks or unticks a task tapped in a preview of [source]. */
    fun toggleTask(source: String, item: ListItem) {
        if (!body.text.contentEquals(source)) return
        val offset = MarkdownParser.taskMarkOffset(source, item) ?: return
        val mark = if (source[offset] == ' ') "x" else " "
        body.edit { replace(offset, offset + 1, mark) }
    }

    /** Saves now, even if the screen is closing. */
    fun saveNow() {
        applicationScope.launch { save() }
    }

    fun delete() {
        applicationScope.launch {
            save()
            saving.withLock {
                deleted = true
                if (stored.id != 0L) repository.delete(stored)
            }
        }
    }

    private suspend fun save() = saving.withLock {
        if (!loaded || deleted) return@withLock
        val next = stored.copy(title = title.text.toString(), note = body.text.toString(), bgColor = color)
        if (next == stored) return@withLock
        if (stored.id == 0L && next.title.isBlank() && next.note.isBlank()) return@withLock
        val now = System.currentTimeMillis()
        stored = repository.save(
            next.copy(createdAt = if (stored.id == 0L) now else stored.createdAt, lastUpdatedAt = now),
        )
        noteId = stored.id
        lastEdited = now
    }

    override fun onCleared() = saveNow()

    private companion object {
        /** The argument name in EditorRoute. */
        const val NOTE_ID = "noteId"
        const val AUTOSAVE_DELAY = 500L
    }
}
