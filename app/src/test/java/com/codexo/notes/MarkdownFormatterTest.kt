package com.codexo.notes

import com.codexo.notes.markdown.EditorText
import com.codexo.notes.markdown.LineStyle
import com.codexo.notes.markdown.MarkdownFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** In these strings « and » mark the selection and ‸ a cursor. */
class MarkdownFormatterTest {

    private fun parse(marked: String): EditorText {
        val cursor = marked.indexOf('‸')
        if (cursor >= 0) return EditorText(marked.replace("‸", ""), cursor)
        return EditorText(marked.replace("«", "").replace("»", ""), marked.indexOf('«'), marked.indexOf('»') - 1)
    }

    private fun EditorText.show(): String =
        if (start == end) text.substring(0, start) + "‸" + text.substring(start)
        else text.substring(0, start) + "«" + selected + "»" + text.substring(end)

    private fun check(from: String, to: String, command: (EditorText) -> EditorText) =
        assertEquals(to, command(parse(from)).show())

    private fun bold(text: EditorText) = MarkdownFormatter.toggleInline(text, "**")
    private fun italic(text: EditorText) = MarkdownFormatter.toggleInline(text, "*")

    @Test
    fun `bold wraps and unwraps`() {
        check("a «word» b", "a **«word»** b", ::bold)
        check("a **«word»** b", "a «word» b", ::bold)
        check("a «**word**» b", "a «word» b", ::bold)
        check("a ‸", "a **‸**", ::bold)
        check("a **‸**", "a ‸", ::bold)
        check("a «word »b", "a **«word»** b", ::bold)
    }

    @Test
    fun `italic and bold combine and come apart`() {
        check("**«word»**", "***«word»***", ::italic)
        check("***«word»***", "**«word»**", ::italic)
        check("***«word»***", "*«word»*", ::bold)
        check("*«word»*", "***«word»***", ::bold)
    }

    @Test
    fun `heading cycles through three levels`() {
        check("Ti‸tle", "# Ti‸tle", MarkdownFormatter::cycleHeading)
        check("# Ti‸tle", "## Ti‸tle", MarkdownFormatter::cycleHeading)
        check("### Ti‸tle", "Ti‸tle", MarkdownFormatter::cycleHeading)
        check("a\n‸\nb", "a\n# ‸\nb", MarkdownFormatter::cycleHeading)
    }

    @Test
    fun `lists toggle and convert`() {
        val task = { it: EditorText -> MarkdownFormatter.toggleLines(it, LineStyle.TASK) }
        val bullet = { it: EditorText -> MarkdownFormatter.toggleLines(it, LineStyle.BULLET) }
        val number = { it: EditorText -> MarkdownFormatter.toggleLines(it, LineStyle.NUMBER) }
        check("«one\n\ntwo»", "«1. one\n\n2. two»", number)
        check("«- one\n- two»", "«- [ ] one\n- [ ] two»", task)
        check("- [x] on‸e", "- on‸e", bullet)
        check("  - on‸e", "  on‸e", bullet)
        check("‸", "- ‸", bullet)
        check("«one\n»two", "- «one»\ntwo", bullet)
    }

    @Test
    fun `quote toggles`() {
        val quote = { it: EditorText -> MarkdownFormatter.toggleLines(it, LineStyle.QUOTE) }
        check("«a\nb»", "«> a\n> b»", quote)
        check("> a‸", "a‸", quote)
    }

    @Test
    fun `only list items indent`() {
        check("- a‸", "    - a‸", MarkdownFormatter::indent)
        check("plain‸", "plain‸", MarkdownFormatter::indent)
        check("    1. a‸", "1. a‸", MarkdownFormatter::outdent)
        check("‸- a", "‸- a", MarkdownFormatter::outdent)
    }

    @Test
    fun `link leaves the missing part selected`() {
        check("see «docs»", "see [docs](«url»)", MarkdownFormatter::insertLink)
        check("«https://a.b»", "[‸](https://a.b)", MarkdownFormatter::insertLink)
        check("‸", "[](«url»)", MarkdownFormatter::insertLink)
    }

    @Test
    fun `blocks are set apart by blank lines`() {
        check("a\n‸b", "a\n\n---\n‸\n\nb", MarkdownFormatter::insertDivider)
        check("«x = 1»", "```\n«x = 1»\n```", MarkdownFormatter::insertCodeBlock)
        check("a‸", "a\n\n| «Column» | Column |\n| --- | --- |\n|  |  |", MarkdownFormatter::insertTable)
    }

    @Test
    fun `dictated words are spaced`() {
        check("buy‸", "buy milk‸", { MarkdownFormatter.insertWords(it, "milk") })
        check("buy ‸now", "buy milk‸ now", { MarkdownFormatter.insertWords(it, "milk") })
        check("‸.", "milk‸.", { MarkdownFormatter.insertWords(it, "milk") })
    }

    private fun enter(marked: String): String? =
        parse(marked).let { MarkdownFormatter.continueBlock(it.text, it.start)?.show() }

    @Test
    fun `enter continues a list`() {
        assertEquals("- a\n- ‸", enter("- a\n‸"))
        assertEquals("  * a\n  * ‸b", enter("  * a\n‸b"))
        assertEquals("9. a\n10. ‸", enter("9. a\n‸"))
        assertEquals("- [x] a\n- [ ] ‸", enter("- [x] a\n‸"))
        assertEquals("> a\n> ‸", enter("> a\n‸"))
    }

    @Test
    fun `enter on an empty item ends the list`() {
        assertEquals("- a\n‸", enter("- a\n- \n‸"))
        assertEquals("‸", enter("- [ ] \n‸"))
    }

    @Test
    fun `enter elsewhere does nothing special`() {
        assertNull(enter("plain\n‸"))
        assertNull(enter("```\n- a\n‸"))
        assertNull(enter("\n‸- a"))
        assertNull(enter("‸"))
    }
}
