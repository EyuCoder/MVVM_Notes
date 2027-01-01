package com.codexo.notes.ui.notes

import android.content.ActivityNotFoundException
import android.content.Context
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.codexo.notes.R
import com.codexo.notes.data.LayoutStyle
import com.codexo.notes.data.Note
import com.codexo.notes.data.SortBy
import com.codexo.notes.ui.markdown.InlineStyle
import com.codexo.notes.ui.markdown.markdownExcerpt
import com.codexo.notes.ui.theme.noteContainerColor
import com.codexo.notes.ui.theme.noteContentColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(
    onOpenNote: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: NotesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    var searching by rememberSaveable { mutableStateOf(false) }
    var confirmDeleteAll by rememberSaveable { mutableStateOf(false) }

    fun closeSearch() {
        searching = false
        viewModel.search("")
    }
    BackHandler(searching) { closeSearch() }

    LaunchedEffect(viewModel) {
        viewModel.deletions.collect { notes ->
            val message = notes.singleOrNull()
                ?.let { resources.getString(R.string.note_deleted, it.title.ifBlank { resources.getString(R.string.untitled) }) }
                ?: resources.getQuantityString(R.plurals.notes_deleted, notes.size, notes.size)
            val result = snackbar.showSnackbar(
                message,
                actionLabel = resources.getString(R.string.undo),
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restore(notes)
        }
    }

    fun showMessage(message: Int) {
        scope.launch { snackbar.showSnackbar(resources.getString(message)) }
    }
    val import = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) viewModel.import(uri, onOpenNote, ::showMessage)
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    if (searching) {
                        IconButton(::closeSearch) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.close_search))
                        }
                    }
                },
                title = {
                    if (searching) SearchField(state.query, viewModel::search) else Text(stringResource(R.string.notes))
                },
                actions = {
                    if (searching) {
                        if (state.query.isNotEmpty()) {
                            IconButton({ viewModel.search("") }) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.clear_search))
                            }
                        }
                    } else {
                        IconButton({ searching = true }) {
                            Icon(Icons.Rounded.Search, stringResource(R.string.search))
                        }
                        SortMenu(
                            sortBy = state.settings.sortBy,
                            pinFavorites = state.settings.pinFavorites,
                            onSortBy = viewModel::setSortBy,
                            onPinFavorites = viewModel::setPinFavorites,
                        )
                        OverflowMenu(
                            canDelete = state.total > 0,
                            onImport = {
                                try {
                                    // Many file apps do not know the Markdown type and report .md as binary.
                                    import.launch(arrayOf("text/*", "application/octet-stream"))
                                } catch (_: ActivityNotFoundException) {
                                    showMessage(R.string.import_failed)
                                }
                            },
                            onDeleteAll = { confirmDeleteAll = true },
                            onSettings = onOpenSettings,
                            onAbout = onOpenAbout,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onOpenNote(0) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Rounded.Edit, stringResource(R.string.new_note))
            }
        },
    ) { padding ->
        when {
            state.loading -> Unit
            state.total == 0 -> EmptyNotes(Modifier.padding(padding))
            state.notes.isEmpty() -> Text(
                stringResource(R.string.no_matches, state.query.trim()),
                Modifier
                    .padding(padding)
                    .padding(32.dp)
                    .fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
            else -> NotesGrid(state, padding, onOpenNote, viewModel::setFavorite)
        }
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text(stringResource(R.string.delete_all_title)) },
            text = { Text(stringResource(R.string.delete_all_message)) },
            confirmButton = {
                TextButton({
                    confirmDeleteAll = false
                    viewModel.deleteAll()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton({ confirmDeleteAll = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun NotesGrid(
    state: NotesUiState,
    padding: PaddingValues,
    onOpenNote: (Long) -> Unit,
    onFavorite: (Note, Boolean) -> Unit,
) {
    val direction = LocalLayoutDirection.current
    LazyVerticalStaggeredGrid(
        columns = when (state.settings.layout) {
            LayoutStyle.LIST -> StaggeredGridCells.Fixed(1)
            LayoutStyle.GRID -> StaggeredGridCells.Adaptive(156.dp)
        },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = padding.calculateStartPadding(direction) + 12.dp,
            end = padding.calculateEndPadding(direction) + 12.dp,
            top = padding.calculateTopPadding() + 4.dp,
            // Room for the last card to scroll clear of the button.
            bottom = padding.calculateBottomPadding() + 88.dp,
        ),
        verticalItemSpacing = 8.dp,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(state.notes, key = { it.id }) { note ->
            NoteCard(note, { onOpenNote(note.id) }, { onFavorite(note, !note.favorite) }, Modifier.animateItem())
        }
    }
}

@Composable
private fun NoteCard(note: Note, onClick: () -> Unit, onFavorite: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = noteContainerColor(note.bgColor)
    val content = noteContentColor(container)
    val link = MaterialTheme.colorScheme.primary
    val excerpt = remember(note.note, link) {
        markdownExcerpt(note.note, InlineStyle(link, link.copy(alpha = 0.12f), onLink = null))
    }
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
        border = BorderStroke(1.dp, content.copy(alpha = 0.08f)),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                note.title.ifBlank { stringResource(R.string.untitled) },
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp, top = 13.dp, bottom = 6.dp),
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onFavorite) {
                if (note.favorite) {
                    Icon(
                        Icons.Rounded.Star,
                        stringResource(R.string.remove_from_favorites),
                        Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Icon(
                        Icons.Rounded.StarBorder,
                        stringResource(R.string.add_to_favorites),
                        Modifier.size(22.dp),
                        tint = content.copy(alpha = 0.6f),
                    )
                }
            }
        }
        Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
            if (excerpt.isNotEmpty()) {
                Text(
                    excerpt,
                    Modifier.padding(bottom = 10.dp),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    maxLines = 9,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                remember(note.lastUpdatedAt) { formatWhen(context, note.lastUpdatedAt) },
                style = MaterialTheme.typography.bodySmall,
                color = LocalContentColor.current.copy(alpha = 0.7f),
            )
        }
    }
}

/** A time for today, otherwise a date. */
private fun formatWhen(context: Context, time: Long): String = DateUtils.formatDateTime(
    context,
    time,
    if (DateUtils.isToday(time)) {
        DateUtils.FORMAT_SHOW_TIME
    } else {
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH
    },
)

@Composable
private fun EmptyNotes(modifier: Modifier = Modifier) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.ic_no_data))
    Column(
        modifier
            .fillMaxSize()
            .imePadding()
            .padding(32.dp),
        Arrangement.Center,
        Alignment.CenterHorizontally,
    ) {
        LottieAnimation(composition, Modifier.size(200.dp))
        Text(stringResource(R.string.no_notes), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(R.string.no_notes_hint),
            Modifier.padding(top = 6.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Kept here because the view model's copy arrives late and would drop fast keystrokes.
    var text by rememberSaveable { mutableStateOf(query) }
    LaunchedEffect(query) { if (query.isEmpty()) text = "" }
    LaunchedEffect(Unit) { if (text.isEmpty()) focus.requestFocus() }
    val style = MaterialTheme.typography.titleMedium.copy(
        color = LocalContentColor.current,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
    )
    BasicTextField(
        value = text,
        onValueChange = {
            text = it
            onQuery(it)
        },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus),
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions { focusManager.clearFocus() },
        decorationBox = { field ->
            Box {
                if (text.isEmpty()) {
                    Text(
                        stringResource(R.string.search_hint),
                        style = style,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                field()
            }
        },
    )
}

@Composable
private fun SortMenu(
    sortBy: SortBy,
    pinFavorites: Boolean,
    onSortBy: (SortBy) -> Unit,
    onPinFavorites: (Boolean) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) {
            Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(R.string.sort))
        }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.pin_favorites)) },
                trailingIcon = { Checkbox(pinFavorites, onCheckedChange = null) },
                onClick = { onPinFavorites(!pinFavorites) },
            )
            HorizontalDivider()
            listOf(
                SortBy.MODIFIED to R.string.sort_modified,
                SortBy.CREATED to R.string.sort_created,
                SortBy.TITLE to R.string.sort_title,
            ).forEach { (option, label) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    trailingIcon = { RadioButton(option == sortBy, onClick = null) },
                    onClick = {
                        open = false
                        onSortBy(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun OverflowMenu(
    canDelete: Boolean,
    onImport: () -> Unit,
    onDeleteAll: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more_options)) }
        DropdownMenu(open, { open = false }) {
            @Composable
            fun item(label: Int, enabled: Boolean = true, action: () -> Unit) = DropdownMenuItem(
                text = { Text(stringResource(label)) },
                enabled = enabled,
                onClick = {
                    open = false
                    action()
                },
            )
            item(R.string.import_markdown, action = onImport)
            item(R.string.delete_all_notes, canDelete, onDeleteAll)
            item(R.string.settings, action = onSettings)
            item(R.string.about, action = onAbout)
        }
    }
}
