package com.codexo.notes.markdown

import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.task.list.items.TaskListItemsExtension
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.parser.IncludeSourceSpans
import org.commonmark.parser.Parser

object MarkdownParser {

    /** Deeper nesting than this is noise, and would overflow the renderer. */
    private const val MAX_NESTING = 24

    private val parser: Parser = Parser.builder()
        .extensions(
            listOf(
                AutolinkExtension.create(),
                StrikethroughExtension.create(),
                TablesExtension.create(),
                TaskListItemsExtension.create(),
            ),
        )
        // Source positions let a tap in the preview change the right checkbox in the text.
        .includeSourceSpans(IncludeSourceSpans.BLOCKS)
        .maxOpenBlockParsers(MAX_NESTING)
        .build()

    private val taskMarker = Regex("""(?:[-*+]|\d{1,9}[.)])\s+\[([ xX])]""")

    fun parse(source: String): Node = parser.parse(source)

    /** Where the `x` or space of a task sits in the source, or null if [source] has changed. */
    fun taskMarkOffset(source: String, item: ListItem): Int? {
        val start = item.sourceSpans.firstOrNull()?.inputIndex ?: return null
        if (start >= source.length) return null
        val lineEnd = source.indexOf('\n', start).let { if (it < 0) source.length else it }
        val match = taskMarker.find(source.substring(start, lineEnd)) ?: return null
        return start + match.groups[1]!!.range.first
    }
}

fun Node.children(): Sequence<Node> = generateSequence(firstChild) { it.next }
