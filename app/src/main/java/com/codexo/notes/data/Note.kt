package com.codexo.notes.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** The columns match version 1.x of the app, so an update keeps everyone's notes. */
@Entity(tableName = "note_table")
data class Note(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "title")
    val title: String = "",
    /** Markdown source. */
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "favorite")
    val favorite: Boolean = false,
    @ColumnInfo(name = "last_updated_at")
    val lastUpdatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "bg_color")
    val bgColor: Int = DEFAULT_COLOR,
    @ColumnInfo(name = "archived")
    val archived: Boolean = false,
) {
    companion object {
        /** Opaque white as an ARGB int. */
        const val DEFAULT_COLOR = -1
    }
}
