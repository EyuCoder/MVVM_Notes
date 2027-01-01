package com.codexo.notes.ui.editor

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.codexo.notes.R
import com.codexo.notes.markdown.EditorText
import com.codexo.notes.markdown.MarkdownFormatter
import com.codexo.notes.ui.BackButton
import com.codexo.notes.ui.markdown.MarkdownPreview
import com.codexo.notes.ui.theme.noteContainerColor
import com.codexo.notes.ui.theme.noteContentColor
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class EditorMode(val label: Int) {
    EDIT(R.string.mode_edit),
    PREVIEW(R.string.mode_preview),
    SPLIT(R.string.mode_split),
}

private val SplitMinWidth = 720.dp
private val ReadingWidth = 760.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(onClose: () -> Unit, viewModel: EditorViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val titleFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    val editorScroll = rememberScrollState()
    val previewScroll = rememberLazyListState()

    val windowWidth = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val canSplit = windowWidth >= SplitMinWidth
    // An existing note opens to be read, a new one to be written.
    var chosenMode by rememberSaveable {
        mutableStateOf(if (viewModel.startsEmpty) EditorMode.EDIT else EditorMode.PREVIEW)
    }
    val mode = if (chosenMode == EditorMode.SPLIT && !canSplit) EditorMode.EDIT else chosenMode

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.saveNow() }

    var focusedOnce by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(viewModel.loaded) {
        if (viewModel.loaded && viewModel.startsEmpty && !focusedOnce) {
            focusedOnce = true
            titleFocus.requestFocus()
        }
    }

    val dictation = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        val words = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == Activity.RESULT_OK && !words.isNullOrBlank()) {
            viewModel.body.format { MarkdownFormatter.insertWords(it, words) }
        }
    }
    val speakNow = stringResource(R.string.speak_now)
    val speechUnavailable = stringResource(R.string.speech_unavailable)
    fun dictate() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            .putExtra(RecognizerIntent.EXTRA_PROMPT, speakNow)
        try {
            dictation.launch(intent)
        } catch (_: ActivityNotFoundException) {
            scope.launch { snackbar.showSnackbar(speechUnavailable) }
        }
    }

    val exported = stringResource(R.string.exported)
    val exportFailed = stringResource(R.string.export_failed)
    val export = rememberLauncherForActivityResult(CreateDocument("text/markdown")) { uri ->
        if (uri != null) {
            val text = viewModel.body.text.toString()
            scope.launch { snackbar.showSnackbar(if (context.writeText(uri, text)) exported else exportFailed) }
        }
    }
    val untitled = stringResource(R.string.untitled)

    val container = noteContainerColor(viewModel.color)
    val content = noteContentColor(container)
    CompositionLocalProvider(LocalContentColor provides content) {
        Scaffold(
            containerColor = container,
            contentColor = content,
            snackbarHost = { SnackbarHost(snackbar) },
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    navigationIcon = { BackButton(onClose) },
                    title = {
                        ModeSwitch(mode, canSplit) {
                            if (it == EditorMode.PREVIEW) focusManager.clearFocus()
                            chosenMode = it
                        }
                    },
                    actions = {
                        IconButton(viewModel::toggleFavorite) {
                            if (viewModel.favorite) {
                                Icon(
                                    Icons.Rounded.Star,
                                    stringResource(R.string.remove_from_favorites),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                Icon(Icons.Rounded.StarBorder, stringResource(R.string.add_to_favorites))
                            }
                        }
                        EditorMenu(
                            onShare = {
                                context.shareNote(viewModel.title.text.toString(), viewModel.body.text.toString())
                            },
                            onExport = {
                                val name = viewModel.title.text.toString().ifBlank { untitled }
                                try {
                                    export.launch("${safeFileName(name)}.md")
                                } catch (_: ActivityNotFoundException) {
                                    scope.launch { snackbar.showSnackbar(exportFailed) }
                                }
                            },
                            onDelete = {
                                viewModel.delete()
                                onClose()
                            },
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                        navigationIconContentColor = content,
                        titleContentColor = content,
                        actionIconContentColor = content,
                    ),
                )
            },
            bottomBar = {
                if (mode != EditorMode.PREVIEW) {
                    FormattingBar(
                        body = viewModel.body,
                        color = viewModel.color,
                        onPickColor = viewModel::pickColor,
                        onDictate = ::dictate,
                        onEdited = { bodyFocus.requestFocus() },
                        modifier = Modifier
                            .background(container)
                            .windowInsetsPadding(
                                WindowInsets.ime.union(WindowInsets.navigationBars)
                                    .union(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                            ),
                    )
                }
            },
        ) { padding ->
            if (!viewModel.loaded) return@Scaffold
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                if (mode != EditorMode.PREVIEW) {
                    EditPane(viewModel, titleFocus, bodyFocus, editorScroll, Modifier.weight(1f))
                }
                if (mode == EditorMode.SPLIT) {
                    VerticalDivider(color = content.copy(alpha = 0.15f))
                }
                if (mode != EditorMode.EDIT) {
                    Box(Modifier.weight(1f).fillMaxHeight(), Alignment.TopCenter) {
                        MarkdownPreview(
                            source = viewModel.body.text.toString(),
                            onToggleTask = viewModel::toggleTask,
                            modifier = Modifier.widthIn(max = ReadingWidth).fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
                            state = previewScroll,
                        ) {
                            if (mode == EditorMode.PREVIEW) PreviewHeader(viewModel)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeSwitch(mode: EditorMode, canSplit: Boolean, onSelect: (EditorMode) -> Unit) {
    val modes = if (canSplit) EditorMode.entries else listOf(EditorMode.EDIT, EditorMode.PREVIEW)
    SingleChoiceSegmentedButtonRow {
        modes.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == mode,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = LocalContentColor.current.copy(alpha = 0.12f),
                    activeContentColor = LocalContentColor.current,
                    activeBorderColor = LocalContentColor.current.copy(alpha = 0.3f),
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = LocalContentColor.current.copy(alpha = 0.75f),
                    inactiveBorderColor = LocalContentColor.current.copy(alpha = 0.3f),
                ),
            ) {
                Text(stringResource(option.label), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun EditorMenu(onShare: () -> Unit, onExport: () -> Unit, onDelete: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(Icons.Rounded.MoreVert, stringResource(R.string.more_options)) }
        DropdownMenu(open, { open = false }) {
            @Composable
            fun item(label: Int, action: () -> Unit) = DropdownMenuItem(
                text = { Text(stringResource(label)) },
                onClick = {
                    open = false
                    action()
                },
            )
            item(R.string.share, onShare)
            item(R.string.export_markdown, onExport)
            item(R.string.delete, onDelete)
        }
    }
}

@Composable
private fun EditPane(
    viewModel: EditorViewModel,
    titleFocus: FocusRequester,
    bodyFocus: FocusRequester,
    scroll: ScrollState,
    modifier: Modifier = Modifier,
) {
    val content = LocalContentColor.current
    val accent = MaterialTheme.colorScheme.primary
    val syntax = remember(accent, content) {
        SyntaxColors(accent = accent, marker = content.copy(alpha = 0.6f), codeBackground = content.copy(alpha = 0.07f))
    }
    val focusBody by rememberUpdatedState {
        viewModel.body.edit { selection = TextRange(length) }
        bodyFocus.requestFocus()
    }

    Box(
        modifier
            .fillMaxHeight()
            // Tapping the empty space under a short note continues it.
            .pointerInput(Unit) { detectTapGestures { focusBody() } },
        Alignment.TopCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = ReadingWidth)
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        ) {
            HintedTextField(
                state = viewModel.title,
                hint = stringResource(R.string.title_hint),
                style = titleStyle.copy(color = content),
                modifier = Modifier
                    .focusRequester(titleFocus)
                    .onPreviewKeyEvent { event ->
                        val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
                        if (isEnter && event.type == KeyEventType.KeyDown) bodyFocus.requestFocus()
                        isEnter
                    },
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 3),
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                onNext = { bodyFocus.requestFocus() },
                inputTransformation = SingleParagraph,
            )
            NoteInfo(viewModel, Modifier.padding(top = 4.dp, bottom = 16.dp))
            HintedTextField(
                state = viewModel.body,
                hint = stringResource(R.string.note_hint),
                style = TextStyle(color = content, fontSize = 17.sp, lineHeight = 26.sp),
                modifier = Modifier
                    .focusRequester(bodyFocus)
                    .onPreviewKeyEvent { event ->
                        val command = if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                            shortcuts[event.key]
                        } else {
                            null
                        }
                        command?.let { viewModel.body.format(it) }
                        command != null
                    }
                    .drawBehind {
                        val width = 3.dp.toPx()
                        val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                        drawRect(accent, Offset(x, 0f), Size(width, size.height))
                    }
                    .padding(start = 16.dp),
                keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences),
                inputTransformation = ContinueLists,
                outputTransformation = syntax,
            )
        }
    }
}

private val titleStyle = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Medium)

private val shortcuts = mapOf(
    Key.B to { text: EditorText -> MarkdownFormatter.toggleInline(text, "**") },
    Key.I to { text: EditorText -> MarkdownFormatter.toggleInline(text, "*") },
    Key.K to MarkdownFormatter::insertLink,
)

@Composable
private fun HintedTextField(
    state: TextFieldState,
    hint: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onNext: (() -> Unit)? = null,
    inputTransformation: InputTransformation? = null,
    outputTransformation: OutputTransformation? = null,
) {
    BasicTextField(
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = hint },
        textStyle = style,
        lineLimits = lineLimits,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onNext?.let { next -> KeyboardActionHandler { next() } },
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        inputTransformation = inputTransformation,
        outputTransformation = outputTransformation,
        decorator = { field ->
            Box {
                if (state.text.isEmpty()) Text(hint, style = style.copy(color = style.color.copy(alpha = 0.6f)))
                field()
            }
        },
    )
}

@Composable
private fun PreviewHeader(viewModel: EditorViewModel) {
    Column(Modifier.padding(bottom = 6.dp)) {
        val title = viewModel.title.text.toString()
        if (title.isNotBlank()) Text(title, style = titleStyle)
        NoteInfo(viewModel, Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun NoteInfo(viewModel: EditorViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val text = viewModel.body.text
    val words = remember(text) { countWords(text) }
    val count = pluralStringResource(R.plurals.word_count, words, words)
    val edited = viewModel.lastEdited?.let {
        val time = DateUtils.formatDateTime(
            context,
            it,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
        )
        stringResource(R.string.last_edited, time)
    }
    Text(
        listOfNotNull(edited, count).joinToString("  ·  "),
        modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalContentColor.current.copy(alpha = 0.7f),
    )
}

/** Counts runs of characters that hold a letter or digit, so `-` and `##` are not words. */
internal fun countWords(text: CharSequence): Int {
    var count = 0
    var counted = false
    for (char in text) {
        if (char.isWhitespace()) {
            counted = false
        } else if (!counted && char.isLetterOrDigit()) {
            counted = true
            count++
        }
    }
    return count
}

internal fun safeFileName(title: String): String =
    title.replace(Regex("""[\\/:*?"<>|\p{Cntrl}]+"""), " ").trim(' ', '.').take(80).ifEmpty { "note" }

private suspend fun Context.writeText(uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
    }.isSuccess
}

private fun Context.shareNote(title: String, body: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, title)
        .putExtra(Intent.EXTRA_TEXT, listOf(title, body).filter { it.isNotBlank() }.joinToString("\n\n"))
    startActivity(Intent.createChooser(send, null))
}
