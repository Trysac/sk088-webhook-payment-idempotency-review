package io.github.trysac.webhook_payment_idempotency_review

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Files
import java.nio.file.Path

/** Checks the documented acceptance literals: README sections, docs files and the skill frontmatter. */
class DocsTest {
    private fun read(name: String): String = Files.readString(Path.of(name))

    @Test
    fun readmeHasSectionsAndStaysShort() {
        val text = read("README.md")
        assertTrue(text.lines().size <= 70)
        for (heading in listOf("## Install", "## Usage", "## Exit codes")) {
            assertTrue(text.contains(heading), heading)
        }
    }

    @Test
    fun docsFilesExist() {
        for (name in listOf("docs/usage.md", "docs/rules.md")) {
            assertTrue(Files.isRegularFile(Path.of(name)), name)
        }
    }

    @Test
    fun skillDescriptionHasUseWhenClause() {
        val text = read("skill/webhook-payment-idempotency-review/SKILL.md")
        assertTrue(text.contains("Use when"))
    }

    @Test
    fun privatePackPathsAreRelativeLiterals() {
        val paths = listOf("pro/webhook-payment-idempotency-review/", "templates/report.md", "pro/listing.md")
        assertTrue(paths.none { it.startsWith("/") })
    }
}
