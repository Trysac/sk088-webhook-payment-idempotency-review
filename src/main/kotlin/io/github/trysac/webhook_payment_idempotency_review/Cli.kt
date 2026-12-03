package io.github.trysac.webhook_payment_idempotency_review

import java.nio.file.InvalidPathException
import java.nio.file.Path

private const val USAGE_TEXT = "usage: webhook-pay-review scan <path> [--format json|md]"
private const val FORMAT_FLAG = "--format"

private fun usage(message: String): Nothing = fail("usage", message)

private fun parse(args: List<String>): Pair<String, String> {
    if (args.firstOrNull() != "scan") {
        usage("expected the scan command")
    }
    var path: String? = null
    var format = "md"
    var index = 1
    while (index < args.size) {
        val arg = args[index]
        when {
            arg == FORMAT_FLAG -> {
                index++
                format = args.getOrNull(index) ?: usage("$FORMAT_FLAG needs a value")
            }

            arg.startsWith("$FORMAT_FLAG=") -> {
                format = arg.substringAfter('=')
            }

            arg.startsWith("--") -> {
                usage("unknown option: ${clip(arg)}")
            }

            path == null -> {
                path = arg
            }

            else -> {
                usage("only one path is accepted")
            }
        }
        index++
    }
    if (format != "json" && format != "md") {
        usage("unsupported format: ${clip(format)}")
    }
    return Pair(path ?: usage("missing path"), format)
}

private fun toPath(value: String): Path =
    try {
        Path.of(value)
    } catch (e: InvalidPathException) {
        throw ReviewException("usage", "invalid path: ${clip(value)}", e)
    }

/**
 * Runs `webhook-pay-review` with [args] (`scan <path> [--format json|md]`), writing the report to [out]
 * and errors to [err]. Returns an [ExitCode] value: 0 without findings, 1 with findings, 2 on a usage
 * error or unreadable input.
 */
public fun runCli(
    args: List<String>,
    out: Appendable,
    err: Appendable,
): Int {
    try {
        val (path, format) = parse(args)
        val findings = Reviewer.scan(toPath(path))
        out.append(if (format == "json") Report.toJson(findings) else Report.toMarkdown(findings))
        return if (findings.isEmpty()) ExitCode.OK else ExitCode.FINDINGS
    } catch (e: ReviewException) {
        err.append("webhook-pay-review: ${e.message}\n")
        if (e.code == "usage") err.append(USAGE_TEXT).append('\n')
        return ExitCode.USAGE
    }
}
