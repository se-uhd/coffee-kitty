package de.seuhd.campuscoffee

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RuleIndexTest {
    private val rule = listOf("---", "description: 'the tests.'", "paths:", "  - 'src/test/**'", "---", "", "# Tests")

    private fun render(
        target: String,
        lineLength: Int = 120
    ): List<String> {
        val text = listOf("intro", RuleIndex.BEGIN, "an old line", RuleIndex.END, "outro").joinToString("\n")
        return RuleIndex(mapOf("tests.md" to rule), lineLength).render(target, text).lines()
    }

    @Test
    fun `the list in CLAUDE md replaces the old lines and names each rule with its description`() {
        assertEquals(
            listOf("intro", RuleIndex.BEGIN, "- `tests.md`: the tests.", RuleIndex.END, "outro"),
            render("CLAUDE.md")
        )
    }

    @Test
    fun `the list in CLAUDE md continues a long description on an indented line`() {
        assertEquals(
            listOf("intro", RuleIndex.BEGIN, "- `tests.md`: the", "  tests.", RuleIndex.END, "outro"),
            render("CLAUDE.md", lineLength = 20)
        )
    }

    @Test
    fun `the table in AGENTS md names each rule with its paths and its description`() {
        assertEquals(
            "| `.claude/rules/tests.md` | `src/test/**` | the tests. |",
            render("AGENTS.md").single { "tests.md" in it }
        )
    }
}
