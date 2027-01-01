package com.codexo.notes.data

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

@Singleton
class NoteRepository @Inject constructor(private val dao: NoteDao) {

    val notes: Flow<List<Note>> = dao.observeAll()

    private val _deletions = Channel<List<Note>>(Channel.CONFLATED)

    /** The latest deletion, held until the notes list is on screen to offer an undo. */
    val deletions: Flow<List<Note>> = _deletions.receiveAsFlow()

    suspend fun get(id: Long): Note? = dao.get(id)

    /** Stores [note] and returns it with its final id. */
    suspend fun save(note: Note): Note {
        if (note.id == 0L) return note.copy(id = dao.insert(note))
        dao.update(note)
        return note
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)

    suspend fun delete(note: Note) {
        dao.delete(note)
        _deletions.send(listOf(note))
    }

    suspend fun deleteAll() {
        val removed = dao.takeAll()
        if (removed.isNotEmpty()) _deletions.send(removed)
    }

    suspend fun restore(notes: List<Note>) = dao.insertAll(notes)
}
