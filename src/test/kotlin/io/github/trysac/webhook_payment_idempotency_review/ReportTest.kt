package io.github.trysac.webhook_payment_idempotency_review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Tests of the JSON and Markdown renderers. */
class ReportTest {
    private fun finding(
        file: String,
        message: String,
    ): Finding = Finding(file, 7, "SK088-R05", Severity.ERROR, message)

    @Test
    fun emptyJsonAndMarkdown() {
        assertEquals("{\"count\":0,\"findings\":[]}\n", Report.toJson(emptyList()))
        assertTrue(Report.toMarkdown(emptyList()).contains("No findings."))
    }

    @Test
    fun jsonEscapesSpecialCharacters() {
        assertTrue(Report.toJson(listOf(finding("a\"b.kt", "m"))).contains("""a\"b.kt"""))
        assertTrue(Report.toJson(listOf(finding("a\\b.kt", "m"))).contains("""a\\b.kt"""))
        assertTrue(Report.toJson(listOf(finding("a\nb.kt", "m"))).contains("""a\nb.kt"""))
        assertTrue(Report.toJson(listOf(finding("a\rb.kt", "m"))).contains("""a\rb.kt"""))
        assertTrue(Report.toJson(listOf(finding("a\tb.kt", "m"))).contains("""a\tb.kt"""))
        assertTrue(Report.toJson(listOf(finding("a\u0001b.kt", "m"))).contains("""a\u0001b.kt"""))
    }

    @Test
    fun markdownEscapesPipesAndNewlines() {
        val text = Report.toMarkdown(listOf(finding("a|b.kt", "m|n\nz")))
        assertTrue(text.contains("""| a\|b.kt | 7 | SK088-R05 | error | m\|n z |"""))
        assertTrue(text.startsWith("# Webhook payment idempotency review\n"))
    }
}
