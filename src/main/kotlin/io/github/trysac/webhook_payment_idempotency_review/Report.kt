package io.github.trysac.webhook_payment_idempotency_review

private const val SPACE = 0x20

/** Renders findings as JSON or Markdown; the output depends only on the findings. */
public object Report {
    /** Renders [findings] as one JSON line ending with a newline. */
    public fun toJson(findings: List<Finding>): String {
        val items = findings.joinToString(",") { item(it) }
        return "{\"count\":${findings.size},\"findings\":[$items]}\n"
    }

    /** Renders [findings] as a Markdown report. */
    public fun toMarkdown(findings: List<Finding>): String {
        val out = StringBuilder("# Webhook payment idempotency review\n\n")
        if (findings.isEmpty()) {
            out.append("No findings.\n")
        } else {
            out.append("Findings: ${findings.size}\n\n")
            out.append("| File | Line | Rule | Severity | Message |\n")
            out.append("|---|---|---|---|---|\n")
            findings.forEach { out.append(row(it)) }
        }
        return out.toString()
    }

    private fun item(finding: Finding): String {
        val parts =
            listOf(
                "\"file\":${quote(finding.file)}",
                "\"line\":${finding.line}",
                "\"rule\":${quote(finding.rule)}",
                "\"severity\":${quote(finding.severity.name.lowercase())}",
                "\"message\":${quote(finding.message)}",
            )
        return parts.joinToString(",", "{", "}")
    }

    private fun quote(value: String): String {
        val body = StringBuilder()
        for (ch in value) {
            when {
                ch == '"' -> body.append("\\\"")
                ch == '\\' -> body.append("\\\\")
                ch == '\n' -> body.append("\\n")
                ch == '\r' -> body.append("\\r")
                ch == '\t' -> body.append("\\t")
                ch.code < SPACE -> body.append("\\u%04x".format(ch.code))
                else -> body.append(ch)
            }
        }
        return "\"$body\""
    }

    private fun row(finding: Finding): String {
        val cells =
            listOf(
                cell(finding.file),
                finding.line.toString(),
                finding.rule,
                finding.severity.name.lowercase(),
                cell(finding.message),
            )
        return cells.joinToString(" | ", "| ", " |\n")
    }

    private fun cell(value: String): String = value.replace("|", "\\|").replace("\n", " ")
}
