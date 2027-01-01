package com.codexo.notes.markdown

enum class SyntaxKind { HEADING, BOLD, ITALIC, STRIKETHROUGH, CODE, QUOTE, LINK, MARKER }

data class SyntaxSpan(val start: Int, val end: Int, val kind: SyntaxKind)

/**
 * Finds what to style in the Markdown source while it is being edited. It works line by line with
 * regular expressions because it runs on every keystroke; the preview uses the real parser.
 */
object MarkdownHighlighter {

    private const val MAX_INLINE_LINE = 2_000

    private val fence = Regex("""^\s{0,3}(```|~~~).*$""")
    private val heading = Regex("""^ {0,3}(#{1,6}) +\S.*$""")
    private val quote = Regex("""^ {0,3}>.*$""")
    private val list = Regex("""^\s*(?:[-*+]|\d{1,9}[.)]) (?:\[[ xX]] )?""")
    private val divider = Regex("""^ {0,3}(?:(?:- *){3,}|(?:\* *){3,}|(?:_ *){3,})$""")
    private val code = Regex("""(`+)(?!`)(.+?)(?<!`)\1(?!`)""")
    private val link = Regex("""!?\[([^\[\]]*)]\([^()\s]*\)""")
    private val bold = Regex("""(\*\*|__)(?=\S)(.+?)(?<=\S)\1""")
    private val italic =
        Regex("""(?<![*\\])\*(?![*\s])([^*]+?)(?<!\s)\*(?!\*)|(?<![\w\\])_(?![_\s])([^_]+?)(?<!\s)_(?!\w)""")
    private val strikethrough = Regex("""~~(?=\S)(.+?)(?<=\S)~~""")

    fun highlight(text: CharSequence): List<SyntaxSpan> = buildList {
        var offset = 0
        var fenceMarker: String? = null
        for (line in text.lineSequence()) {
            val end = offset + line.length
            val marker = fence.find(line)?.groupValues?.get(1)
            when {
                marker != null && (fenceMarker == null || fenceMarker == marker) -> {
                    fenceMarker = if (fenceMarker == null) marker else null
                    add(SyntaxSpan(offset, end, SyntaxKind.CODE))
                    add(SyntaxSpan(offset, end, SyntaxKind.MARKER))
                }
                fenceMarker != null -> if (end > offset) add(SyntaxSpan(offset, end, SyntaxKind.CODE))
                divider.matches(line) -> add(SyntaxSpan(offset, end, SyntaxKind.MARKER))
                else -> highlightLine(line, offset)
            }
            offset = end + 1
        }
    }

    private fun MutableList<SyntaxSpan>.highlightLine(line: String, offset: Int) {
        fun span(range: IntRange, kind: SyntaxKind) {
            add(SyntaxSpan(offset + range.first, offset + range.last + 1, kind))
        }

        heading.find(line)?.let {
            span(it.range, SyntaxKind.HEADING)
            span(it.groups[1]!!.range, SyntaxKind.MARKER)
        }
        if (quote.matches(line)) {
            span(line.indices, SyntaxKind.QUOTE)
            val at = line.indexOf('>')
            span(at..at, SyntaxKind.MARKER)
        }
        list.find(line)?.let { span(it.range, SyntaxKind.MARKER) }
        if (line.length > MAX_INLINE_LINE) return

        // Code is blanked out once found, so nothing inside it is styled again.
        val rest = StringBuilder(line)
        for (match in code.findAll(line)) {
            span(match.range, SyntaxKind.CODE)
            for (i in match.range) rest.setCharAt(i, ' ')
        }
        for (match in link.findAll(rest)) {
            span(match.range, SyntaxKind.LINK)
            val label = match.groups[1]!!.range
            span(match.range.first until label.first, SyntaxKind.MARKER)
            span(label.last + 1..match.range.last, SyntaxKind.MARKER)
            // A URL may contain * or _.
            for (i in label.last + 1..match.range.last) rest.setCharAt(i, ' ')
        }
        fun wrapped(pattern: Regex, kind: SyntaxKind, size: Int) {
            for (match in pattern.findAll(rest)) {
                val range = match.range
                span(range, kind)
                span(range.first until range.first + size, SyntaxKind.MARKER)
                span(range.last - size + 1..range.last, SyntaxKind.MARKER)
            }
        }
        wrapped(bold, SyntaxKind.BOLD, 2)
        wrapped(strikethrough, SyntaxKind.STRIKETHROUGH, 2)
        wrapped(italic, SyntaxKind.ITALIC, 1)
    }
}
