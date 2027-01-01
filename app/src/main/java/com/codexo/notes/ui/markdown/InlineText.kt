package com.codexo.notes.ui.markdown

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import com.codexo.notes.markdown.MarkdownParser
import com.codexo.notes.markdown.children
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.task.list.items.TaskListItemMarker
import org.commonmark.node.BlockQuote
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text

@Immutable
data class InlineStyle(
    val link: Color,
    val codeBackground: Color,
    /** Null leaves links as plain styled text. */
    val onLink: ((String) -> Unit)?,
)

private val bold = SpanStyle(fontWeight = FontWeight.Bold)
private val italic = SpanStyle(fontStyle = FontStyle.Italic)
private val struck = SpanStyle(textDecoration = TextDecoration.LineThrough)

/** The inline content of a paragraph, heading or table cell. */
fun Node.inlineText(style: InlineStyle): AnnotatedString =
    buildAnnotatedString { children().forEach { appendInline(it, style) } }

private fun AnnotatedString.Builder.appendInline(node: Node, style: InlineStyle) {
    fun inner() = node.children().forEach { appendInline(it, style) }
    when (node) {
        is Text -> append(node.literal)
        // Notes from version 1.x are plain text, so a single line break stays a line break.
        is SoftLineBreak, is HardLineBreak -> append('\n')
        is StrongEmphasis -> withStyle(bold) { inner() }
        is Emphasis -> withStyle(italic) { inner() }
        is Strikethrough -> withStyle(struck) { inner() }
        is Code -> withStyle(
            SpanStyle(fontFamily = FontFamily.Monospace, background = style.codeBackground),
        ) { append(node.literal) }
        is Link -> appendLink(node.destination, style) { inner() }
        is Image -> appendLink(node.destination, style) {
            append(node.inlineText(style.copy(onLink = null)).text.ifEmpty { node.destination })
        }
        is HtmlInline -> append(node.literal)
        else -> inner()
    }
}

private fun AnnotatedString.Builder.appendLink(url: String, style: InlineStyle, content: () -> Unit) {
    val look = SpanStyle(color = style.link, textDecoration = TextDecoration.Underline)
    val onLink = style.onLink
    if (onLink == null) {
        withStyle(look) { content() }
    } else {
        withLink(LinkAnnotation.Url(url, TextLinkStyles(look)) { onLink(url) }) { content() }
    }
}

private const val EXCERPT_SOURCE = 700
private const val EXCERPT_LINES = 9

/** The first lines of a note with their formatting, for a card in the notes list. */
fun markdownExcerpt(source: String, style: InlineStyle): AnnotatedString {
    val lines = mutableListOf<AnnotatedString>()

    fun visit(node: Node, prefix: String) {
        if (lines.size >= EXCERPT_LINES) return
        fun line(content: AnnotatedString, look: SpanStyle = SpanStyle()) {
            if (content.isBlank() && prefix.isBlank()) return
            lines += buildAnnotatedString {
                append(prefix)
                withStyle(look) { append(content) }
            }
        }
        when (node) {
            is Heading -> line(node.inlineText(style), bold)
            is Paragraph -> line(node.inlineText(style))
            is FencedCodeBlock -> line(AnnotatedString(node.literal.trimEnd()), SpanStyle(fontFamily = FontFamily.Monospace))
            is IndentedCodeBlock -> line(AnnotatedString(node.literal.trimEnd()), SpanStyle(fontFamily = FontFamily.Monospace))
            is HtmlBlock -> line(AnnotatedString(node.literal))
            is BlockQuote -> node.children().forEach { visit(it, prefix) }
            is ListItem -> {
                val task = node.firstChild as? TaskListItemMarker
                val list = node.parent
                val marker = when {
                    task != null -> if (task.isChecked) "☑ " else "☐ "
                    list is OrderedList -> {
                        val index = list.children().indexOf(node)
                        "${(list.markerStartNumber ?: 1) + index}. "
                    }
                    else -> "• "
                }
                val indent = " ".repeat(prefix.takeWhile { it == ' ' }.length)
                val blocks = node.children().filter { it !is TaskListItemMarker }.toList()
                if (blocks.isEmpty()) lines += AnnotatedString(indent + marker)
                blocks.forEachIndexed { i, block -> visit(block, if (i == 0) indent + marker else "$indent    ") }
            }
            is TableBlock -> node.children().flatMap { it.children() }.filterIsInstance<TableRow>().forEach { row ->
                line(
                    buildAnnotatedString {
                        row.children().forEachIndexed { i, cell ->
                            if (i > 0) append("  |  ")
                            append(cell.inlineText(style))
                        }
                    },
                )
            }
            else -> node.children().forEach { visit(it, prefix) }
        }
    }

    visit(MarkdownParser.parse(source.take(EXCERPT_SOURCE)), "")
    return buildAnnotatedString {
        lines.take(EXCERPT_LINES).forEachIndexed { i, line ->
            if (i > 0) append('\n')
            append(line)
        }
    }
}
