package com.codexo.notes.ui.editor

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.rounded.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.codexo.notes.R
import com.codexo.notes.markdown.EditorText
import com.codexo.notes.markdown.LineStyle
import com.codexo.notes.markdown.MarkdownFormatter
import com.codexo.notes.ui.theme.NoteColors
import com.codexo.notes.ui.theme.noteContainerColor

private class FormatAction(
    @StringRes val label: Int,
    val icon: ImageVector,
    val command: (EditorText) -> EditorText,
)

private val formatActions = listOf(
    FormatAction(R.string.format_heading, Icons.Rounded.Title, MarkdownFormatter::cycleHeading),
    FormatAction(R.string.format_bold, Icons.Rounded.FormatBold) { MarkdownFormatter.toggleInline(it, "**") },
    FormatAction(R.string.format_italic, Icons.Rounded.FormatItalic) { MarkdownFormatter.toggleInline(it, "*") },
    FormatAction(R.string.format_tasks, Icons.Rounded.Checklist) { MarkdownFormatter.toggleLines(it, LineStyle.TASK) },
    FormatAction(R.string.format_bullets, Icons.AutoMirrored.Rounded.FormatListBulleted) {
        MarkdownFormatter.toggleLines(it, LineStyle.BULLET)
    },
    FormatAction(R.string.format_numbers, Icons.Rounded.FormatListNumbered) {
        MarkdownFormatter.toggleLines(it, LineStyle.NUMBER)
    },
    FormatAction(R.string.format_outdent, Icons.AutoMirrored.Rounded.FormatIndentDecrease, MarkdownFormatter::outdent),
    FormatAction(R.string.format_indent, Icons.AutoMirrored.Rounded.FormatIndentIncrease, MarkdownFormatter::indent),
    FormatAction(R.string.format_link, Icons.Rounded.Link, MarkdownFormatter::insertLink),
    FormatAction(R.string.format_quote, Icons.Rounded.FormatQuote) {
        MarkdownFormatter.toggleLines(it, LineStyle.QUOTE)
    },
    FormatAction(R.string.format_strikethrough, Icons.Rounded.FormatStrikethrough) {
        MarkdownFormatter.toggleInline(it, "~~")
    },
    FormatAction(R.string.format_code, Icons.Rounded.Code) { MarkdownFormatter.toggleInline(it, "`") },
    FormatAction(R.string.format_code_block, Icons.Rounded.DataObject, MarkdownFormatter::insertCodeBlock),
    FormatAction(R.string.format_table, Icons.Rounded.TableChart, MarkdownFormatter::insertTable),
    FormatAction(R.string.format_divider, Icons.Rounded.HorizontalRule, MarkdownFormatter::insertDivider),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FormattingBar(
    body: TextFieldState,
    color: Int,
    onPickColor: (Int) -> Unit,
    onDictate: () -> Unit,
    /** Called after a button changed [body]. */
    onEdited: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showColors by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(color = LocalContentColor.current.copy(alpha = 0.15f))
        AnimatedVisibility(showColors) { ColorRow(color, onPickColor) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Voice and color are Jotty's own tools, so they stay put while the rest scrolls.
            IconButton(onDictate) { Icon(Icons.Rounded.Mic, stringResource(R.string.dictate)) }
            IconToggleButton(showColors, { showColors = it }) {
                Icon(Icons.Rounded.Palette, stringResource(R.string.note_color))
            }
            VerticalDivider(Modifier.height(24.dp), color = LocalContentColor.current.copy(alpha = 0.2f))
            Row(
                Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
            ) {
                IconButton({ body.undoState.undo(); onEdited() }, enabled = body.undoState.canUndo) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.format_undo))
                }
                IconButton({ body.undoState.redo(); onEdited() }, enabled = body.undoState.canRedo) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, stringResource(R.string.format_redo))
                }
                formatActions.forEach { action ->
                    IconButton({ body.format(action.command); onEdited() }) {
                        Icon(action.icon, stringResource(action.label))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorRow(selected: Int, onPick: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .selectableGroup(),
    ) {
        NoteColors.forEach { option ->
            val label = stringResource(option.label)
            val isSelected = option.stored == selected
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .selectable(isSelected, role = Role.RadioButton) { onPick(option.stored) }
                    .semantics { contentDescription = label }
                    .padding(7.dp)
                    .background(noteContainerColor(option.stored), CircleShape)
                    .border(
                        if (isSelected) 2.dp else 1.dp,
                        LocalContentColor.current.copy(alpha = if (isSelected) 0.9f else 0.3f),
                        CircleShape,
                    ),
                Alignment.Center,
            ) {
                if (isSelected) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp))
            }
        }
    }
}
