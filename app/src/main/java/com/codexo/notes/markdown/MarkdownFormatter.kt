package com.codexo.notes.markdown

/** Text plus a selection, before or after a formatting command. */
data class EditorText(val text: String, val start: Int, val end: Int = start) {
    val selected: String get() = text.substring(start, end)
}

enum class LineStyle { BULLET, NUMBER, TASK, QUOTE }

/** The editing commands behind the toolbar. All of them are pure functions. */
object MarkdownFormatter {

    private const val INDENT = "    "
    private val listMarker = Regex("""^(\s*)(?:([-*+]) \[([ xX])] |([-*+]) |(\d{1,9})([.)]) )""")
    private val quoteMarker = Regex("""^\s*> ?""")
    private val headingMarker = Regex("""^(#{1,6}) +""")
    private val url = Regex("""^(https?://|mailto:)\S+$""")
    private val fence = Regex("""^\s{0,3}(```|~~~)""")

    /** Adds [marker] around the selection, or removes it when it is already there. */
    fun toggleInline(input: EditorText, marker: String): EditorText {
        val (text, start, end) = trimSelection(input)
        val size = marker.length

        val outside = minOf(runBefore(text, start, marker[0]), runAfter(text, end, marker[0]))
        if (isMarked(outside, marker)) {
            return EditorText(
                text.removeRange(end, end + size).removeRange(start - size, start),
                start - size,
                end - size,
            )
        }

        val inside = minOf(runAfter(text, start, marker[0]), runBefore(text, end, marker[0]))
        if (end - start > size * 2 && isMarked(inside, marker)) {
            return EditorText(
                text.removeRange(end - size, end).removeRange(start, start + size),
                start,
                end - size * 2,
            )
        }

        return EditorText(
            text.substring(0, start) + marker + text.substring(start, end) + marker + text.substring(end),
            start + size,
            end + size,
        )
    }

    /** Body → H1 → H2 → H3 → body, for every line in the selection. */
    fun cycleHeading(input: EditorText): EditorText {
        val firstLine = input.text.substring(lineStart(input.text, input.start))
        val level = headingMarker.find(firstLine)?.groupValues?.get(1)?.length ?: 0
        val prefix = if (level >= 3) "" else "#".repeat(level + 1) + " "
        return mapLines(input) { _, line -> prefix + line.replaceFirst(headingMarker, "") }
    }

    fun toggleLines(input: EditorText, style: LineStyle): EditorText {
        val lines = selectedLines(input).filter { it.isNotBlank() }
        val remove = lines.isNotEmpty() && lines.all { hasStyle(it, style) }
        var number = 0
        return mapLines(input) { single, line ->
            if (line.isBlank() && !single) return@mapLines line
            if (style == LineStyle.QUOTE) {
                return@mapLines if (remove) line.replaceFirst(quoteMarker, "") else "> $line"
            }
            val match = listMarker.find(line)
            val indent = match?.groupValues?.get(1) ?: line.takeWhile { it == ' ' }
            val content = line.substring(match?.value?.length ?: indent.length)
            when {
                remove -> indent + content
                style == LineStyle.BULLET -> "$indent- $content"
                style == LineStyle.TASK -> "$indent- [ ] $content"
                else -> "$indent${++number}. $content"
            }
        }
    }

    /** Only list items move: indenting plain text would turn it into a code block. */
    fun indent(input: EditorText): EditorText = mapLines(input) { _, line ->
        if (listMarker.containsMatchIn(line)) INDENT + line else line
    }

    fun outdent(input: EditorText): EditorText = mapLines(input) { _, line ->
        if (listMarker.containsMatchIn(line)) {
            line.drop(line.takeWhile { it == ' ' }.length.coerceAtMost(INDENT.length))
        } else {
            line
        }
    }

    /** Leaves the part that still has to be typed selected. */
    fun insertLink(input: EditorText): EditorText {
        val (text, start, end) = trimSelection(input)
        val selected = text.substring(start, end)
        val before = text.substring(0, start)
        val after = text.substring(end)
        if (url.matches(selected)) return EditorText("$before[]($selected)$after", start + 1)
        val target = start + selected.length + 3
        return EditorText("$before[$selected](url)$after", target, target + 3)
    }

    fun insertCodeBlock(input: EditorText): EditorText =
        insertBlock(input, "```\n${input.selected}\n```", 4, 4 + input.selected.length)

    fun insertDivider(input: EditorText): EditorText {
        val collapsed = EditorText(input.text, input.end)
        return insertBlock(collapsed, "---\n", 4, 4)
    }

    fun insertTable(input: EditorText): EditorText {
        val table = "| Column | Column |\n| --- | --- |\n|  |  |"
        return insertBlock(EditorText(input.text, input.end), table, 2, 8)
    }

    /** Inserts dictated text at the cursor, spaced from the words around it. */
    fun insertWords(input: EditorText, words: String): EditorText {
        val before = input.text.substring(0, input.start)
        val after = input.text.substring(input.end)
        val lead = if (before.isEmpty() || before.last().isWhitespace()) "" else " "
        val trail = if (after.isEmpty() || !after.first().isLetterOrDigit()) "" else " "
        return EditorText(before + lead + words + trail + after, input.start + lead.length + words.length)
    }

    /**
     * Call after a newline was typed just before [caret]. Continues the list or quote on the line
     * above, or ends it when that line was empty. Returns null when there is nothing to do.
     */
    fun continueBlock(text: String, caret: Int): EditorText? {
        if (caret < 1 || text[caret - 1] != '\n') return null
        val start = lineStart(text, caret - 1)
        val line = text.substring(start, caret - 1)
        val list = listMarker.find(line)
        val marker = list?.value ?: quoteMarker.find(line)?.value ?: return null
        if (isInsideFence(text, start)) return null

        if (line.length == marker.length) return EditorText(text.removeRange(start, caret), start)

        val next = when {
            list == null -> marker
            list.groupValues[2].isNotEmpty() -> "${list.groupValues[1]}${list.groupValues[2]} [ ] "
            list.groupValues[5].isNotEmpty() ->
                "${list.groupValues[1]}${list.groupValues[5].toLong() + 1}${list.groupValues[6]} "
            else -> marker
        }
        return EditorText(text.substring(0, caret) + next + text.substring(caret), caret + next.length)
    }

    private fun isInsideFence(text: String, offset: Int): Boolean =
        text.substring(0, offset).lineSequence().count { fence.containsMatchIn(it) } % 2 == 1

    private fun hasStyle(line: String, style: LineStyle): Boolean {
        if (style == LineStyle.QUOTE) return quoteMarker.containsMatchIn(line)
        val groups = listMarker.find(line)?.groupValues ?: return false
        return when (style) {
            LineStyle.TASK -> groups[2].isNotEmpty()
            LineStyle.BULLET -> groups[4].isNotEmpty()
            else -> groups[5].isNotEmpty()
        }
    }

    /** `*` and `**` share a character, so a run of three means both are on. */
    private fun isMarked(run: Int, marker: String): Boolean = when (marker) {
        "*" -> run == 1 || run == 3
        else -> run >= marker.length
    }

    private fun runBefore(text: String, offset: Int, char: Char): Int {
        var i = offset
        while (i > 0 && text[i - 1] == char) i--
        return offset - i
    }

    private fun runAfter(text: String, offset: Int, char: Char): Int {
        var i = offset
        while (i < text.length && text[i] == char) i++
        return i - offset
    }

    /** `** word **` is not bold in Markdown, so spaces at the edges stay outside. */
    private fun trimSelection(input: EditorText): EditorText {
        if (input.selected.isBlank()) return input
        var (text, start, end) = input
        while (text[start].isWhitespace()) start++
        while (text[end - 1].isWhitespace()) end--
        return EditorText(text, start, end)
    }

    private fun lineStart(text: String, offset: Int): Int =
        if (offset == 0) 0 else text.lastIndexOf('\n', offset - 1) + 1

    private fun lineEnd(text: String, offset: Int): Int =
        text.indexOf('\n', offset).let { if (it < 0) text.length else it }

    /** A selection that ends right after a newline does not include the next line. */
    private fun lastLineEnd(input: EditorText): Int {
        val end = if (input.end > input.start && input.text[input.end - 1] == '\n') input.end - 1 else input.end
        return lineEnd(input.text, end)
    }

    private fun selectedLines(input: EditorText): List<String> =
        input.text.substring(lineStart(input.text, input.start), lastLineEnd(input)).split('\n')

    private fun mapLines(input: EditorText, transform: (single: Boolean, line: String) -> String): EditorText {
        val from = lineStart(input.text, input.start)
        val to = lastLineEnd(input)
        val lines = selectedLines(input)
        val changed = lines.joinToString("\n") { transform(lines.size == 1, it) }
        val text = input.text.replaceRange(from, to, changed)
        val end = from + changed.length
        if (lines.size > 1) return EditorText(text, from, end)
        // One line: keep the cursor on the same characters.
        val shift = changed.length - (to - from)
        return EditorText(
            text,
            (input.start + shift).coerceIn(from, end),
            (minOf(input.end, to) + shift).coerceIn(from, end),
        )
    }

    /** Replaces the selection with [block], set apart by blank lines. */
    private fun insertBlock(input: EditorText, block: String, selectFrom: Int, selectTo: Int): EditorText {
        val before = input.text.substring(0, input.start)
        val after = input.text.substring(input.end)
        val lead = when {
            before.isEmpty() || before.endsWith("\n\n") -> ""
            before.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
        val trail = when {
            after.isEmpty() || after.startsWith("\n\n") -> ""
            after.startsWith("\n") -> "\n"
            else -> "\n\n"
        }
        val offset = before.length + lead.length
        return EditorText(before + lead + block + trail + after, offset + selectFrom, offset + selectTo)
    }
}
