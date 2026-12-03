package io.github.trysac.webhook_payment_idempotency_review

import kotlin.system.exitProcess

/** Entry point of the `webhook-pay-review` command line tool. */
public fun main(args: Array<String>) {
    val code = runCli(args.toList(), System.out, System.err)
    System.out.flush()
    System.err.flush()
    exitProcess(code)
}
