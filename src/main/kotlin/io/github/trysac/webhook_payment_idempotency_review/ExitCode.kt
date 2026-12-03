package io.github.trysac.webhook_payment_idempotency_review

/** Process exit codes of the command line tool. */
public object ExitCode {
    /** No findings. */
    public const val OK: Int = 0

    /** At least one finding. */
    public const val FINDINGS: Int = 1

    /** Usage error or unreadable input. */
    public const val USAGE: Int = 2
}
