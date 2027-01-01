package com.codexo.notes.ui.theme

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.codexo.notes.R
import com.codexo.notes.data.Note

/** [stored] is the light color, as version 1.x saved it. [dark] is how it looks in dark theme. */
class NoteColor(val stored: Int, val dark: Color, @StringRes val label: Int)

val NoteColors = listOf(
    NoteColor(Note.DEFAULT_COLOR, Color(0xFF1C1C1E), R.string.color_white),
    NoteColor(0xFFE3E3FF.toInt(), Color(0xFF2B2A45), R.string.color_lavender),
    NoteColor(0xFFDFF2FD.toInt(), Color(0xFF1C3442), R.string.color_sky),
    NoteColor(0xFFE2FCE6.toInt(), Color(0xFF1E3626), R.string.color_mint),
    NoteColor(0xFFFCFADE.toInt(), Color(0xFF38351D), R.string.color_lemon),
    NoteColor(0xFFFFEEE2.toInt(), Color(0xFF40291B), R.string.color_peach),
    NoteColor(0xFFFFDBDB.toInt(), Color(0xFF442527), R.string.color_rose),
)

/** The background for a note saved with [stored]. */
@Composable
fun noteContainerColor(stored: Int): Color {
    // Version 1.x could save a transparent color when none was picked.
    val color = if (Color(stored).alpha == 0f) Note.DEFAULT_COLOR else stored
    val known = NoteColors.find { it.stored == color }
    return if (known != null && LocalDarkTheme.current) known.dark else Color(color)
}

@Composable
fun noteContentColor(container: Color): Color =
    if (container.luminance() > 0.4f) Color(0xFF1D1D1F) else MaterialTheme.colorScheme.onSurface
