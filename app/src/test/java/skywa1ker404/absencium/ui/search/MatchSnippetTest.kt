package skywa1ker404.absencium.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchSnippetTest {
    @Test
    fun showsTheWordsAroundTheMatch() {
        val body = "Intro line. The mitochondria is the powerhouse of the cell and makes ATP. More text after."
        assertEquals("\u2026ia is the powerhouse of the ce\u2026", matchSnippet(body, "powerhouse", around = 10))
    }

    @Test
    fun nothingWhenNotFoundOrEmpty() {
        assertNull(matchSnippet("alpha beta", "gamma"))
        assertNull(matchSnippet("", "x"))
        assertNull(matchSnippet("alpha", ""))
    }

    @Test
    fun stripsMarkdownMarks() {
        assertEquals("a bold word here", matchSnippet("a **bold** word here", "word", around = 20))
    }
}
