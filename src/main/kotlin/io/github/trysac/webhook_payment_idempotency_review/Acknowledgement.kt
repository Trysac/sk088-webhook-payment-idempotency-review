package io.github.trysac.webhook_payment_idempotency_review

private val RESPONSE =
    Regex("""^\s*(return\s+)?ResponseEntity\.(ok|accepted)\b|^\s*call\.respond\w*\(.*\b(OK|Accepted)\b""")
private val PERSIST = Regex("""\.(save|saveAndFlush|insert|persist|store|update|process|handle)\w*\(""")
private val ASYNC = Regex("""(?i)runAsync|\blaunch\b|executor\.|\.submit\(|\basync\b|supplyAsync""")

/** Detects a 2xx acknowledgement sent before the event is persisted (rule SK088-R06). */
internal object Acknowledgement {
    private class BodyLine(
        val index: Int,
        val depth: Int,
        val text: String,
    )

    /** Returns the 0-based line of an early acknowledgement in the handler starting at [start], or null. */
    fun earlyAck(
        code: List<String>,
        start: Int,
    ): Int? {
        val body = functionBody(code, start)
        return orderedAck(body) ?: asyncAck(body)
    }

    private fun orderedAck(body: List<BodyLine>): Int? {
        val ack = body.firstOrNull { it.depth == 1 && RESPONSE.containsMatchIn(it.text) }
        val persistedAfter =
            ack != null && body.any { it.index > ack.index && PERSIST.containsMatchIn(it.text) }
        return if (persistedAfter) ack.index else null
    }

    private fun asyncAck(body: List<BodyLine>): Int? {
        val async = body.firstOrNull { ASYNC.containsMatchIn(it.text) }
        val anyPersist = body.any { PERSIST.containsMatchIn(it.text) }
        val syncPersist =
            body.any { it.depth == 1 && PERSIST.containsMatchIn(it.text) && !ASYNC.containsMatchIn(it.text) }
        return if (async != null && anyPersist && !syncPersist) async.index else null
    }

    private fun functionBody(
        code: List<String>,
        start: Int,
    ): List<BodyLine> {
        val lines = mutableListOf<BodyLine>()
        var depth = 0
        var opened = false
        var index = start
        while (index < code.size && (!opened || depth > 0)) {
            val text = code[index]
            lines += BodyLine(index, depth, text)
            depth += text.count { it == '{' } - text.count { it == '}' }
            opened = opened || text.contains('{')
            index++
        }
        return lines
    }
}
