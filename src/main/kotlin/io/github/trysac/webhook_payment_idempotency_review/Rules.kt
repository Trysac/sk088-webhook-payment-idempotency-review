package io.github.trysac.webhook_payment_idempotency_review

private const val MAX_LINE = 2000
private const val WINDOW_BEFORE = 3
private const val WINDOW_AFTER = 12

private val COMMENT = Regex("""^\s*(//|/\*|\*)""")
private val ENDPOINT = Regex("""@(PostMapping|RequestMapping|POST)\b|(?<![.\w])post\s*\(""")
private val MENTION = Regex("""(?i)webhook|event""")
private val VERIFY =
    Regex("""(?i)hmac|\bverify\w*\(|constructEvent|isEqual|Mac\.getInstance|\w*signature\w*\(""")
private val TOLERANCE = Regex("""(?i)tolerance|timestamp|replay|maxAge""")
private val DEDUP =
    Regex(
        """(?i)processed_?events?|alreadyProcessed|isDuplicate|dedup|inbox|on conflict|""" +
            """insertIgnore|putIfAbsent|setIfAbsent|existsBy\w*Event|seenEvents?""",
    )
private val SIG_COMPARE =
    Regex(
        """(?i)\b(\w*(signature|hmac|digest)\w*|\w*sig)\s*(==|!=)\s*(?!null\b)[\w"(]|""" +
            """(==|!=)\s*\w*(signature|hmac|digest)\w*|\b\w*(signature|hmac|digest|sig)\.equals\(""",
    )
private val PAYMENT_CALL =
    Regex(
        """(?i)\b\w*(charge|payment|refund|payout|gateway)\w*\.""" +
            """(create\w*|charge\w*|capture\w*|refund\w*|payout\w*|pay)\(|""" +
            """\.(createCharge|chargeCard|createPayment\w*|capturePayment)\(|""" +
            """\.(post|exchange|postFor\w*)\(.*/(charges|payment_intents|payments|refunds)\b""",
    )
private val IDEMPOTENCY = Regex("""(?i)idempotency[-_ ]?key""")
private val STATE_UPDATE =
    Regex(
        """(?i)\.(status|state)\s*=[^=]|\b(update|set)(Order)?(Status|State)\(|""" +
            """\bmark(Paid|Failed|Refunded|Completed|AsPaid)\w*\(|\.copy\(\s*(status|state)\s*=""",
    )
private val ORDER_CHECK =
    Regex(
        """(?i)sequence|version|occurredAt|eventTime|lastEvent|isNewer|isStale|""" +
            """outOfOrder|isAfter|isBefore|\.created\b|eventCreated""",
    )
private val ERROR_RULES = setOf("SK088-R01", "SK088-R02", "SK088-R05")
private val MESSAGES =
    mapOf(
        "SK088-R01" to "Webhook receiver has no signature verification.",
        "SK088-R02" to "Signature compared without constant-time comparison.",
        "SK088-R03" to "No timestamp tolerance check; replayed events are accepted.",
        "SK088-R04" to "No deduplication by event id; retried events run twice.",
        "SK088-R05" to "Payment call without an idempotency key.",
        "SK088-R06" to "2xx response is sent before the event is persisted.",
        "SK088-R07" to "State updated without checking the event order.",
    )

/** Heuristic rules SK088-R01 to SK088-R07 applied to the text of one source file. */
internal object Rules {
    /** Analyzes [text] and returns the findings, labelled with [path]. Pure and deterministic. */
    fun analyze(
        path: String,
        text: String,
    ): List<Finding> {
        val code = text.lines().map { if (it.length > MAX_LINE || COMMENT.containsMatchIn(it)) "" else it }
        val found = mutableListOf<Finding>()
        found += signatureLines(path, code)
        found += paymentLines(path, code)
        val start = code.indexOfFirst { ENDPOINT.containsMatchIn(it) }
        if (start >= 0 && code.any { MENTION.containsMatchIn(it) }) {
            found += receiverFindings(path, code, start)
        }
        return found
    }

    private fun signatureLines(
        path: String,
        code: List<String>,
    ): List<Finding> {
        val hits = code.indices.filter { SIG_COMPARE.containsMatchIn(code[it]) }
        return hits.map { make(path, it, "SK088-R02") }
    }

    private fun paymentLines(
        path: String,
        code: List<String>,
    ): List<Finding> {
        val calls = code.indices.filter { isPaymentCall(code[it]) && !guarded(code, it) }
        return calls.map { make(path, it, "SK088-R05") }
    }

    private fun isPaymentCall(line: String): Boolean =
        !line.contains("fun ") && !line.contains("import ") && PAYMENT_CALL.containsMatchIn(line)

    private fun guarded(
        code: List<String>,
        index: Int,
    ): Boolean {
        val from = maxOf(0, index - WINDOW_BEFORE)
        val to = minOf(code.lastIndex, index + WINDOW_AFTER)
        return (from..to).any { IDEMPOTENCY.containsMatchIn(code[it]) }
    }

    private fun receiverFindings(
        path: String,
        code: List<String>,
        start: Int,
    ): List<Finding> {
        val found = mutableListOf<Finding>()
        if (lacks(code, VERIFY)) found += make(path, start, "SK088-R01")
        if (lacks(code, TOLERANCE)) found += make(path, start, "SK088-R03")
        if (lacks(code, DEDUP)) found += make(path, start, "SK088-R04")
        val ack = Acknowledgement.earlyAck(code, start)
        if (ack != null) found += make(path, ack, "SK088-R06")
        val update = code.indexOfFirst { STATE_UPDATE.containsMatchIn(it) }
        if (update >= 0 && lacks(code, ORDER_CHECK)) found += make(path, update, "SK088-R07")
        return found
    }

    private fun lacks(
        code: List<String>,
        regex: Regex,
    ): Boolean = code.none { regex.containsMatchIn(it) }

    private fun make(
        path: String,
        index: Int,
        rule: String,
    ): Finding {
        val severity = if (rule in ERROR_RULES) Severity.ERROR else Severity.WARNING
        return Finding(path, index + 1, rule, severity, MESSAGES.getValue(rule))
    }
}
