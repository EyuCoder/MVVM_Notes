package com.codexo.notes.ui.notes

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.codexo.notes.R
import com.codexo.notes.data.AppPreferences
import com.codexo.notes.data.AppSettings
import com.codexo.notes.data.Note
import com.codexo.notes.data.NoteRepository
import com.codexo.notes.data.SortBy
import com.codexo.notes.data.arrange
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NotesUiState(
    val loading: Boolean = true,
    /** Matching notes in display order. */
    val notes: List<Note> = emptyList(),
    val total: Int = 0,
    val query: String = "",
    val settings: AppSettings = AppSettings(),
)

@HiltViewModel
class NotesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: NoteRepository,
    private val preferences: AppPreferences,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val state: StateFlow<NotesUiState> =
        combine(repository.notes, query, preferences.settings) { notes, query, settings ->
            NotesUiState(
                loading = false,
                notes = notes.arrange(query, settings.sortBy, settings.pinFavorites),
                total = notes.size,
                query = query,
                settings = settings,
            )
        }
            .flowOn(Dispatchers.Default)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                NotesUiState(settings = preferences.settings.value),
            )

    val deletions: Flow<List<Note>> = repository.deletions

    fun search(text: String) {
        query.value = text
    }

    fun setSortBy(sortBy: SortBy) = preferences.setSortBy(sortBy)

    fun setPinFavorites(pinned: Boolean) = preferences.setPinFavorites(pinned)

    fun setFavorite(note: Note, favorite: Boolean) {
        viewModelScope.launch { repository.setFavorite(note.id, favorite) }
    }

    fun deleteAll() {
        viewModelScope.launch { repository.deleteAll() }
    }

    fun restore(notes: List<Note>) {
        viewModelScope.launch { repository.restore(notes) }
    }

    /** Adds the file as a note, then calls [onDone] with its id, or [onError] with a message. */
    fun import(uri: Uri, onDone: (Long) -> Unit, onError: (Int) -> Unit) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)!!.use { it.readAtMost(MAX_IMPORT_BYTES + 1) }
                }.getOrNull()
            }
            when {
                bytes == null || 0.toByte() in bytes -> onError(R.string.import_failed)
                bytes.size > MAX_IMPORT_BYTES -> onError(R.string.import_too_large)
                else -> {
                    val text = bytes.decodeToString().removePrefix("\uFEFF").replace("\r\n", "\n")
                    val name = withContext(Dispatchers.IO) { displayName(uri) }
                    onDone(repository.save(Note(title = name.substringBeforeLast('.'), note = text)).id)
                }
            }
        }
    }

    private fun displayName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull().orEmpty()

    private companion object {
        /** SQLite rows over about 2 MB cannot be read back on Android. */
        const val MAX_IMPORT_BYTES = 500_000
    }
}

private fun InputStream.readAtMost(limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8_192)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
