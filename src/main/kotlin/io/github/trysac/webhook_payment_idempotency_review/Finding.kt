package io.github.trysac.webhook_payment_idempotency_review

/** Severity of a finding. */
public enum class Severity {
    /** A defect that can lose or duplicate money. */
    ERROR,

    /** A weakness worth reviewing. */
    WARNING,
}

/** One finding reported by a rule. */
public data class Finding(
    /** Path relative to the scanned root, with `/` separators. */
    val file: String,
    /** 1-based line number. */
    val line: Int,
    /** Rule id such as `SK088-R01`. */
    val rule: String,
    /** Severity of the rule. */
    val severity: Severity,
    /** Human readable message. */
    val message: String,
)
