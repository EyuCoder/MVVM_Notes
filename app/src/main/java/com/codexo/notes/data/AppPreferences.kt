package com.codexo.notes.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemeMode(val key: String) { SYSTEM("default"), LIGHT("light"), DARK("dark") }

enum class LayoutStyle(val key: String) { GRID("grid"), LIST("list") }

enum class SortBy(val key: String) {
    MODIFIED("last_updated_at"),
    CREATED("created_at"),
    TITLE("title"),
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val layout: LayoutStyle = LayoutStyle.GRID,
    val sortBy: SortBy = SortBy.MODIFIED,
    val pinFavorites: Boolean = false,
)

/** Uses the same files, keys and values as version 1.x, so choices survive the update. */
@Singleton
class AppPreferences @Inject constructor(@ApplicationContext context: Context) {

    private val general =
        context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)
    private val list = context.getSharedPreferences("JottyNotes", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        AppSettings(
            theme = general.getString(THEME, null)
                .let { key -> ThemeMode.entries.find { it.key == key } } ?: ThemeMode.SYSTEM,
            layout = general.getString(LAYOUT, null)
                .let { key -> LayoutStyle.entries.find { it.key == key } } ?: LayoutStyle.GRID,
            sortBy = list.getString(SORT_BY, null)
                .let { key -> SortBy.entries.find { it.key == key } } ?: SortBy.MODIFIED,
            pinFavorites = list.getBoolean(PIN_FAVORITES, false),
        ),
    )
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setTheme(theme: ThemeMode) {
        general.edit { putString(THEME, theme.key) }
        _settings.update { it.copy(theme = theme) }
    }

    fun setLayout(layout: LayoutStyle) {
        general.edit { putString(LAYOUT, layout.key) }
        _settings.update { it.copy(layout = layout) }
    }

    fun setSortBy(sortBy: SortBy) {
        list.edit { putString(SORT_BY, sortBy.key) }
        _settings.update { it.copy(sortBy = sortBy) }
    }

    fun setPinFavorites(pinned: Boolean) {
        list.edit { putBoolean(PIN_FAVORITES, pinned) }
        _settings.update { it.copy(pinFavorites = pinned) }
    }

    private companion object {
        const val THEME = "themePref"
        const val LAYOUT = "viewPref"
        const val SORT_BY = "SortBy"
        const val PIN_FAVORITES = "FavoritePinned"
    }
}
