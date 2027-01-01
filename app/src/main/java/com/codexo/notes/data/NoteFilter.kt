package com.codexo.notes.data

/** The notes to show for a search [query] and the chosen order. */
fun List<Note>.arrange(query: String, sortBy: SortBy, pinFavorites: Boolean): List<Note> {
    val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val order: Comparator<Note> = when (sortBy) {
        SortBy.MODIFIED -> compareByDescending { it.lastUpdatedAt }
        SortBy.CREATED -> compareBy { it.createdAt }
        SortBy.TITLE -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.title }
    }
    return filter { note ->
        words.all { note.title.contains(it, ignoreCase = true) || note.note.contains(it, ignoreCase = true) }
    }.sortedWith(if (pinFavorites) compareByDescending<Note> { it.favorite }.then(order) else order)
}
