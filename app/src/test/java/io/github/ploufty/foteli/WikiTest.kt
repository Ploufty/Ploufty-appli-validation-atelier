package io.github.ploufty.foteli

import io.github.ploufty.foteli.data.Wiki
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WikiTest {

    private val pages = Wiki.parse(File("../docs/wiki.md").readText(Charsets.UTF_8))
    private val lines = pages.flatMap { it.items.flatten() }

    @Test
    fun everyPageIsReadWithoutLeftoverMarkup() {
        assertEquals(10, pages.size)
        assertTrue(pages.all { it.items.isNotEmpty() })
        lines.forEach {
            assertFalse(it.text, it.text.startsWith("|") || it.text.startsWith("#") || it.text.contains("](") || it.text.contains("`"))
            assertEquals(it.text, 1, it.text.split("**").size % 2)
        }
    }

    @Test
    fun subPointsStayWithTheirPoint() {
        val item = Wiki.parse("# T\n## 1. Page\n- **A**\n  1. b\n    - c [d](e.md)\n- f").single().items
        assertEquals(2, item.size)
        assertEquals(listOf(0, 1, 2), item[0].map { it.level })
        assertEquals(listOf("•", "1.", "•"), item[0].map { it.marker })
        assertEquals("c d", item[0][2].text)
    }

    @Test
    fun searchIgnoresAccentsAndPlurals() {
        assertTrue(Wiki.search(pages, "épinglages").any { it.title.contains("mode classe") })
        assertEquals(Wiki.search(pages, "periode"), Wiki.search(pages, "Périodes"))
        assertTrue(Wiki.search(pages, "zzz").isEmpty())
        assertTrue(Wiki.search(pages, " ").isEmpty())
    }
}
