package com.codexo.notes

import androidx.compose.ui.graphics.Color
import com.codexo.notes.markdown.MarkdownHighlighter
import com.codexo.notes.markdown.MarkdownParser
import com.codexo.notes.markdown.SyntaxKind
import com.codexo.notes.markdown.children
import com.codexo.notes.ui.editor.countWords
import com.codexo.notes.ui.editor.safeFileName
import com.codexo.notes.ui.markdown.InlineStyle
import com.codexo.notes.ui.markdown.markdownExcerpt
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParsingTest {

    private fun Node.items(): List<ListItem> =
        children().flatMap { (if (it is ListItem) listOf(it) else emptyList()) + it.items() }.toList()

    @Test
    fun `each task points at its own mark`() {
        val source = "Intro [ ] no\n\n- [ ] one\n    - [x] two\n\n> 1. [X] three\n\n- plain"
        val marks = MarkdownParser.parse(source).items().map { MarkdownParser.taskMarkOffset(source, it) }
        assertEquals(
            listOf(source.indexOf("[ ] one") + 1, source.indexOf("[x]") + 1, source.indexOf("[X]") + 1, null),
            marks,
        )
    }

    @Test
    fun `a task is ignored when the text has changed`() {
        val item = MarkdownParser.parse("text\n\n- [ ] one").items().single()
        assertNull(MarkdownParser.taskMarkOffset("short", item))
        assertNull(MarkdownParser.taskMarkOffset("text\n\nsomething else", item))
    }

    @Test
    fun `very deep nesting still parses`() {
        MarkdownParser.parse(">".repeat(5_000) + " a").items()
    }

    private fun highlighted(text: String, kind: SyntaxKind) =
        MarkdownHighlighter.highlight(text).filter { it.kind == kind }.map { text.substring(it.start, it.end) }

    @Test
    fun `highlights inline styles`() {
        val text = "a **b** and *c* and ~~d~~ and `*e*` and [f](http://x_y_z)"
        assertEquals(listOf("**b**"), highlighted(text, SyntaxKind.BOLD))
        assertEquals(listOf("*c*"), highlighted(text, SyntaxKind.ITALIC))
        assertEquals(listOf("~~d~~"), highlighted(text, SyntaxKind.STRIKETHROUGH))
        assertEquals(listOf("`*e*`"), highlighted(text, SyntaxKind.CODE))
        assertEquals(listOf("[f](http://x_y_z)"), highlighted(text, SyntaxKind.LINK))
        assertTrue(highlighted("snake_case_name 2 * 3 * 4", SyntaxKind.ITALIC).isEmpty())
    }

    @Test
    fun `code fences hide Markdown inside them`() {
        val text = "# A\n```\n# B\n```\n# C"
        assertEquals(listOf("# A", "# C"), highlighted(text, SyntaxKind.HEADING))
    }

    @Test
    fun `highlighting stays in bounds`() {
        val text = "\n**\n``\n[]()\n>\n- \n#\n~~~\nx"
        MarkdownHighlighter.highlight(text).forEach { assertTrue("$it", it.start in 0..it.end && it.end <= text.length) }
    }

    @Test
    fun `excerpt shows text without the Markdown characters`() {
        val style = InlineStyle(Color.Red, Color.Gray, null)
        assertEquals(
            "Shop\n☐ milk\n☑ eggs\n1. one\n2. two\nold\nline",
            markdownExcerpt("# Shop\n- [ ] **milk**\n- [x] eggs\n\n1. one\n2. two\n\nold\nline", style).text,
        )
        assertEquals("", markdownExcerpt("", style).text)
    }

    @Test
    fun `counts words and not symbols`() {
        assertEquals(4, countWords("# Hello, big-ish world\n\n- x ---"))
        assertEquals(0, countWords("  \n"))
    }

    @Test
    fun `file names are safe`() {
        assertEquals("a b c", safeFileName("a/b:c"))
        assertEquals("note", safeFileName(".."))
    }
}
