package io.github.trysac.webhook_payment_idempotency_review

import net.jqwik.api.ForAll
import net.jqwik.api.Property
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

/** Property tests of the analyzer invariants. */
class AnalyzerPropertiesTest {
    @Property
    fun analysisIsDeterministic(
        @ForAll text: String,
    ) {
        assertEquals(Rules.analyze("A.kt", text), Rules.analyze("A.kt", text))
    }

    @Property
    fun findingsStayInsideTheText(
        @ForAll text: String,
    ) {
        val lines = text.lines().size
        assertTrue(Rules.analyze("A.kt", text).all { it.line in 1..lines })
    }
}
