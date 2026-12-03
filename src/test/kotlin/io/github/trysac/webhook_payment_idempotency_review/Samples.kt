package io.github.trysac.webhook_payment_idempotency_review

/** One rule with a positive (`bad`) and a negative (`good`) sample. */
internal class RuleCase(
    val rule: String,
    val bad: String,
    val good: String,
)

/** Inert samples used as analyzer input text; they are never compiled or executed. */
internal object Samples {
    val CLIENT_UNKEYED: String =
        """
        class PayClient(private val gateway: Gateway) {
            fun charge(amount: Long) {
                gateway.createCharge(amount, "usd")
            }
        }
        """.trimIndent()

    val CLIENT_KEYED: String =
        """
        class PayClient(private val gateway: Gateway) {
            fun charge(amount: Long) {
                gateway.createCharge(amount, "usd", idempotencyKey = "order-1")
            }
        }
        """.trimIndent()

    val SIGNATURE_EQ: String =
        """
        class Check {
            fun verify(signature: String, expected: String): Boolean {
                return signature == expected
            }
        }
        """.trimIndent()

    val SIGNATURE_SAFE: String =
        """
        class Check {
            fun verify(signature: String, expected: String): Boolean {
                return MessageDigest.isEqual(signature.toByteArray(), expected.toByteArray())
            }
        }
        """.trimIndent()

    val ACK_BEFORE_PERSIST: String =
        """
        fun Route.hook(store: EventStore) {
            post("/webhooks/pay") {
                val body = call.receiveText()
                val mac = Mac.getInstance("HmacSHA256")
                val stamp = call.request.headers["X-Timestamp"]
                if (store.alreadyProcessed(body)) return@post
                call.respond(HttpStatusCode.OK)
                store.save(body)
            }
        }
        """.trimIndent()

    val ACK_AFTER_PERSIST: String =
        """
        fun Route.hook(store: EventStore) {
            post("/webhooks/pay") {
                val body = call.receiveText()
                val mac = Mac.getInstance("HmacSHA256")
                val stamp = call.request.headers["X-Timestamp"]
                if (store.alreadyProcessed(body)) return@post
                store.save(body)
                call.respond(HttpStatusCode.OK)
            }
        }
        """.trimIndent()

    val ACK_ASYNC: String =
        """
        @PostMapping("/webhooks/pay")
        fun receive(@RequestBody body: String): ResponseEntity<String> {
            val mac = Mac.getInstance("HmacSHA256")
            val timestamp = 1
            if (store.alreadyProcessed(body)) return ResponseEntity.ok("dup")
            CompletableFuture.runAsync { store.save(body) }
            return ResponseEntity.ok("ok")
        }
        """.trimIndent()

    val STATE_UNORDERED: String =
        """
        @PostMapping("/webhooks/pay")
        fun receive(@RequestBody body: String): ResponseEntity<String> {
            val mac = Mac.getInstance("HmacSHA256")
            val tolerance = 300
            if (store.alreadyProcessed(body)) return ResponseEntity.ok("dup")
            store.save(body)
            order.status = "PAID"
            return ResponseEntity.ok("ok")
        }
        """.trimIndent()

    val STATE_ORDERED: String =
        """
        @PostMapping("/webhooks/pay")
        fun receive(@RequestBody body: String): ResponseEntity<String> {
            val mac = Mac.getInstance("HmacSHA256")
            val tolerance = 300
            if (store.alreadyProcessed(body)) return ResponseEntity.ok("dup")
            store.save(body)
            if (event.sequence <= order.lastSequence) return ResponseEntity.ok("stale")
            order.status = "PAID"
            return ResponseEntity.ok("ok")
        }
        """.trimIndent()

    val JAVA_RECEIVER: String =
        """
        @RestController
        public class PayHook {
            @PostMapping("/webhooks/pay")
            public ResponseEntity<String> receive(@RequestBody String body) {
                return ResponseEntity.ok("ok");
            }
        }
        """.trimIndent()

    val NO_PAYMENTS: String =
        """
        class Util {
            fun add(a: Int, b: Int) = a + b
        }
        """.trimIndent()

    /** A receiver with the requested protections; line 3 is the endpoint. */
    fun receiver(
        signature: Boolean = true,
        timestamp: Boolean = true,
        dedup: Boolean = true,
    ): String =
        buildString {
            appendLine("@RestController")
            appendLine("class PayHook {")
            appendLine("    @PostMapping(\"/webhooks/pay\")")
            appendLine("    fun receive(@RequestBody body: String): ResponseEntity<String> {")
            if (signature) appendLine("        val mac = Mac.getInstance(\"HmacSHA256\")")
            if (timestamp) appendLine("        val tolerance = 300")
            if (dedup) appendLine("        if (store.alreadyProcessed(body)) return ResponseEntity.ok(\"dup\")")
            appendLine("        store.save(body)")
            appendLine("        return ResponseEntity.ok(\"ok\")")
            appendLine("    }")
            appendLine("}")
        }

    /** Every rule with its positive and negative sample. */
    fun cases(): List<RuleCase> =
        listOf(
            RuleCase("SK088-R01", receiver(signature = false), receiver()),
            RuleCase("SK088-R02", SIGNATURE_EQ, SIGNATURE_SAFE),
            RuleCase("SK088-R03", receiver(timestamp = false), receiver()),
            RuleCase("SK088-R04", receiver(dedup = false), receiver()),
            RuleCase("SK088-R05", CLIENT_UNKEYED, CLIENT_KEYED),
            RuleCase("SK088-R06", ACK_BEFORE_PERSIST, ACK_AFTER_PERSIST),
            RuleCase("SK088-R07", STATE_UNORDERED, STATE_ORDERED),
        )
}
