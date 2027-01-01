package com.codexo.notes.ui.editor

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.em
import com.codexo.notes.markdown.EditorText
import com.codexo.notes.markdown.MarkdownFormatter
import com.codexo.notes.markdown.MarkdownHighlighter
import com.codexo.notes.markdown.SyntaxKind

/** Runs a formatting [command] on the text and selection. */
fun TextFieldState.format(command: (EditorText) -> EditorText) {
    val result = command(EditorText(text.toString(), selection.min, selection.max))
    edit { apply(result) }
}

/** Replaces only the part that differs, which keeps undo steps small. */
private fun TextFieldBuffer.apply(result: EditorText) {
    val old = asCharSequence()
    val new = result.text
    val shorter = minOf(old.length, new.length)
    var prefix = 0
    while (prefix < shorter && old[prefix] == new[prefix]) prefix++
    var suffix = 0
    while (suffix < shorter - prefix && old[old.length - 1 - suffix] == new[new.length - 1 - suffix]) suffix++
    if (prefix + suffix < maxOf(old.length, new.length)) {
        replace(prefix, old.length - suffix, new.substring(prefix, new.length - suffix))
    }
    selection = TextRange(result.start, result.end)
}

/** Keeps pasted line breaks out of the title. */
object SingleParagraph : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        for (i in 0 until length) if (charAt(i) == '\n') replace(i, i + 1, " ")
    }
}

/** Pressing Enter in a list starts the next item. */
object ContinueLists : InputTransformation {
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        if (changes.changeCount != 1) return
        val typed = changes.getRange(0)
        if (typed.length != 1 || changes.getOriginalRange(0).length != 0) return
        if (selection != TextRange(typed.end) || charAt(typed.start) != '\n') return
        MarkdownFormatter.continueBlock(asCharSequence().toString(), typed.end)?.let { apply(it) }
    }
}

/** Styles Markdown while it is typed. The characters themselves never change. */
class SyntaxColors(private val accent: Color, private val marker: Color, private val codeBackground: Color) :
    OutputTransformation {

    override fun TextFieldBuffer.transformOutput() {
        for (span in MarkdownHighlighter.highlight(asCharSequence())) {
            addStyle(styleOf(span.kind), span.start, span.end)
        }
    }

    private fun styleOf(kind: SyntaxKind): SpanStyle = when (kind) {
        SyntaxKind.HEADING -> SpanStyle(fontWeight = FontWeight.Bold, fontSize = 1.2.em)
        SyntaxKind.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
        SyntaxKind.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
        SyntaxKind.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
        SyntaxKind.CODE -> SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
        SyntaxKind.QUOTE -> SpanStyle(fontStyle = FontStyle.Italic)
        SyntaxKind.LINK -> SpanStyle(color = accent)
        SyntaxKind.MARKER -> SpanStyle(color = marker)
    }
}
