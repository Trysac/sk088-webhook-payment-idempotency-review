package io.github.trysac.webhook_payment_idempotency_review

private const val MAX_ECHO = 100

/** Base error of the library; [code] is a stable machine-readable identifier. */
public open class ReviewException(
    /** Stable machine-readable error code such as `usage` or `file_too_large`. */
    public val code: String,
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)

internal fun fail(
    code: String,
    message: String,
): Nothing = throw ReviewException(code, message)

internal fun clip(value: String): String = if (value.length > MAX_ECHO) value.take(MAX_ECHO) + "..." else value
