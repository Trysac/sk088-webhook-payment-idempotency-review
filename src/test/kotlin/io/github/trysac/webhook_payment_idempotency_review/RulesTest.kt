package io.github.trysac.webhook_payment_idempotency_review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Unit tests of every rule: one positive and one negative sample each (inert text, never executed). */
class RulesTest {
    private fun rules(source: String): List<String> = Rules.analyze("A.kt", source).map { it.rule }

    @Test
    fun r01FlagsReceiverWithoutSignature() {
        assertEquals(listOf("SK088-R01"), rules(Samples.receiver(signature = false)))
    }

    @Test
    fun r01AcceptsSignedReceiver() {
        assertEquals(emptyList<String>(), rules(Samples.receiver()))
    }

    @Test
    fun r02FlagsEqualityOnSignature() {
        assertEquals(listOf("SK088-R02"), rules(Samples.SIGNATURE_EQ))
    }

    @Test
    fun r02AcceptsConstantTimeComparison() {
        assertEquals(emptyList<String>(), rules(Samples.SIGNATURE_SAFE))
    }

    @Test
    fun r03FlagsMissingTolerance() {
        assertEquals(listOf("SK088-R03"), rules(Samples.receiver(timestamp = false)))
    }

    @Test
    fun r04FlagsMissingDeduplication() {
        assertEquals(listOf("SK088-R04"), rules(Samples.receiver(dedup = false)))
    }

    @Test
    fun r05FlagsChargeWithoutKey() {
        assertEquals(listOf("SK088-R05"), rules(Samples.CLIENT_UNKEYED))
    }

    @Test
    fun r05AcceptsChargeWithKey() {
        assertEquals(emptyList<String>(), rules(Samples.CLIENT_KEYED))
    }

    @Test
    fun r06FlagsAckBeforePersist() {
        assertEquals(listOf("SK088-R06"), rules(Samples.ACK_BEFORE_PERSIST))
    }

    @Test
    fun r06FlagsAsyncPersist() {
        assertEquals(listOf("SK088-R06"), rules(Samples.ACK_ASYNC))
    }

    @Test
    fun r06AcceptsAckAfterPersist() {
        assertEquals(emptyList<String>(), rules(Samples.ACK_AFTER_PERSIST))
    }

    @Test
    fun r07FlagsUnorderedStateUpdate() {
        assertEquals(listOf("SK088-R07"), rules(Samples.STATE_UNORDERED))
    }

    @Test
    fun r07AcceptsOrderedStateUpdate() {
        assertEquals(emptyList<String>(), rules(Samples.STATE_ORDERED))
    }

    @Test
    fun everyRuleHasPositiveAndNegativeCase() {
        assertEquals(7, Samples.cases().size)
        for (case in Samples.cases()) {
            assertTrue(case.rule in rules(case.bad), case.rule)
            assertFalse(case.rule in rules(case.good), case.rule)
        }
    }

    @Test
    fun projectWithoutPaymentsHasNoFindings() {
        assertEquals(emptyList<String>(), rules(Samples.NO_PAYMENTS))
    }

    @Test
    fun javaReceiverIsAnalyzed() {
        assertTrue("SK088-R01" in rules(Samples.JAVA_RECEIVER))
    }

    @Test
    fun commentsAndHugeLinesAreIgnored() {
        val text = "// signature == expected\n" + "x".repeat(5000) + " signature == expected\n"
        assertEquals(emptyList<String>(), rules(text))
    }

    @Test
    fun nullChecksOnSignaturesAreNotComparisons() {
        assertEquals(emptyList<String>(), rules("if (signature == null) return"))
        assertEquals(emptyList<String>(), rules("if (signature != null) run()"))
    }

    @Test
    fun equalsCallOnSignatureIsFlagged() {
        assertEquals(listOf("SK088-R02"), rules("val ok = signature.equals(expected)"))
    }

    @Test
    fun findingsCarrySeverityLineAndMessage() {
        val error = Rules.analyze("A.kt", Samples.SIGNATURE_EQ).single()
        assertEquals(3, error.line)
        assertEquals(Severity.ERROR, error.severity)
        assertEquals("Signature compared without constant-time comparison.", error.message)
        val warning = Rules.analyze("A.kt", Samples.receiver(timestamp = false)).single()
        assertEquals(3, warning.line)
        assertEquals(Severity.WARNING, warning.severity)
    }

    @Test
    fun reviewerAnalyzeDelegatesToRules() {
        assertEquals(Rules.analyze("A.kt", Samples.CLIENT_UNKEYED), Reviewer.analyze("A.kt", Samples.CLIENT_UNKEYED))
    }
}
