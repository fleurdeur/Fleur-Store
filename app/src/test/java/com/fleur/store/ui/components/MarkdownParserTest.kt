package com.fleur.store.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MarkdownParserTest {
    @Test
    fun `html page wrapper keeps its heading`() {
        val blocks = parseMarkdown(
            """
            <div align="center">
              <h1>Fleur Store</h1>
              <p><strong>Your apps, in bloom.</strong></p>
            </div>
            """.trimIndent(),
        )
        val heading = blocks.filterIsInstance<MdBlock.Heading>().first()
        assertEquals(1, heading.level)
        assertEquals("Fleur Store", heading.text)
        assertTrue(blocks.any { it is MdBlock.Paragraph && it.text.contains("Your apps, in bloom.") })
    }

    @Test
    fun `a table nested inside a div is still a table`() {
        val blocks = parseMarkdown(
            """
            <div align="center">
            <table>
            <tr><th>Name</th><th>Detail</th></tr>
            <tr><td>Catalogue</td><td>Repositories</td></tr>
            </table>
            </div>
            """.trimIndent(),
        )
        val table = blocks.filterIsInstance<MdBlock.Table>().single()
        assertEquals(listOf("Name", "Detail"), table.header)
        assertEquals(listOf(listOf("Catalogue", "Repositories")), table.rows)
    }

    @Test
    fun `details stay collapsible`() {
        val blocks = parseMarkdown(
            """
            <details>
            <summary>Version history</summary>

            - 1.0.4
            - 1.0.3
            </details>
            """.trimIndent(),
        )
        val details = blocks.filterIsInstance<MdBlock.Details>().single()
        assertEquals("Version history", details.summary)
        assertTrue(details.body.contains("1.0.4"))
    }

    @Test
    fun `yaml front matter is hidden but a leading rule is not`() {
        val yaml = parseMarkdown("---\ntitle: Fleur\n---\n# Hello")
        assertEquals(1, yaml.count { it is MdBlock.Heading })
        val rule = parseMarkdown("---\n# Hello\n---")
        assertTrue(rule.first() is MdBlock.Rule)
        assertTrue(rule.last() is MdBlock.Rule)
    }

    @Test
    fun `hashtags are not headings`() {
        val blocks = parseMarkdown("#hashtag and # header")
        assertTrue(blocks.none { it is MdBlock.Heading })
    }

    @Test
    fun `task lists and indentation survive`() {
        val blocks = parseMarkdown("- [x] Done\n- [ ] Todo\n  - Nested")
        val bullets = blocks.filterIsInstance<MdBlock.Bullet>()
        assertEquals(true, bullets[0].checked)
        assertEquals(false, bullets[1].checked)
        assertEquals(1, bullets[2].depth)
    }

    @Test
    fun `html images become image blocks`() {
        val blocks = parseMarkdown("""<p align="center"><img src="docs/icon.png" alt="Icon" width="160" /></p>""")
        val image = blocks.filterIsInstance<MdBlock.Image>().single()
        assertEquals("docs/icon.png", image.url)
        assertEquals("Icon", image.alt)
    }

    @Test
    fun `pre code becomes a fenced block`() {
        val blocks = parseMarkdown("<pre><code>val x = 1 &amp;&amp; y</code></pre>")
        val code = blocks.filterIsInstance<MdBlock.Code>().single()
        assertEquals("val x = 1 && y", code.code.trim())
    }

    @Test
    fun `escaped pipes stay inside one cell`() {
        val blocks = parseMarkdown("| A | B |\n| --- | --- |\n| x \\| y | z |")
        val table = blocks.filterIsInstance<MdBlock.Table>().single()
        assertEquals(2, table.rows.first().size)
        assertTrue(table.rows.first()[0].contains("|"))
    }

    @Test
    fun `relative images resolve against sibling folders`() {
        val base = "https://raw.githubusercontent.com/fleurdeur/Fleur-Store/main"
        assertEquals(
            "https://raw.githubusercontent.com/fleurdeur/Fleur-Store/main/docs/icon.png",
            resolveUrl("docs/icon.png", base),
        )
        assertEquals(
            "https://raw.githubusercontent.com/fleurdeur/Fleur-Store/docs/icon.png",
            resolveUrl("../docs/icon.png", base),
        )
        assertFalse(resolveUrl("docs/icon.png", "").startsWith("http"))
    }

    @Test
    fun `the project readme keeps its structure`() {
        val readme = listOf(File("../README.md"), File("README.md")).firstOrNull { it.exists() }
            ?: return
        val blocks = parseMarkdown(readme.readText())
        val headings = blocks.filterIsInstance<MdBlock.Heading>()
        assertTrue(headings.any { it.level == 1 && it.text.contains("Fleur Store") })
        assertTrue(blocks.count { it is MdBlock.Table } >= 1)
        assertTrue("images=" + blocks.filterIsInstance<MdBlock.Image>().map { it.url }, blocks.any { it is MdBlock.Image && it.url.contains(".store/") })
        assertTrue(blocks.any { it is MdBlock.Bullet && it.text.contains("Before a burst") })
    }

    @Test
    fun `badges are not rendered as screenshots`() {
        val blocks = parseMarkdown("![Build](https://img.shields.io/badge/build-passing-green)")
        assertTrue(blocks.none { it is MdBlock.Image })
    }
}
