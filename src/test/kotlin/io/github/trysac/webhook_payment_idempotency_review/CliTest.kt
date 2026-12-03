package io.github.trysac.webhook_payment_idempotency_review

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

/**
 * End-to-end tests of `webhook-pay-review` with `--format json` and `--format md`: exit code 0 without
 * findings, 1 with findings, 2 on a usage error; output is byte-identical across 2 runs. Samples are
 * inert text written to a temporary directory.
 */
class CliTest {
    private class Outcome(
        val code: Int,
        val out: String,
        val err: String,
    )

    private fun run(vararg args: String): Outcome {
        val out = StringBuilder()
        val err = StringBuilder()
        val code = runCli(args.toList(), out, err)
        return Outcome(code, out.toString(), err.toString())
    }

    private fun write(
        dir: Path,
        name: String,
        text: String,
    ) {
        val file = dir.resolve(name)
        Files.createDirectories(file.parent)
        Files.writeString(file, text)
    }

    @Test
    fun findingsExitOneWithJson(
        @TempDir dir: Path,
    ) {
        write(dir, "PayClient.kt", Samples.CLIENT_UNKEYED)
        val result = run("scan", dir.toString(), "--format", "json")
        assertEquals(1, result.code)
        val expected =
            "{\"count\":1,\"findings\":[{\"file\":\"PayClient.kt\",\"line\":3,\"rule\":\"SK088-R05\"," +
                "\"severity\":\"error\",\"message\":\"Payment call without an idempotency key.\"}]}\n"
        assertEquals(expected, result.out)
    }

    @Test
    fun markdownIsTheDefaultAndExplicitFormat(
        @TempDir dir: Path,
    ) {
        write(dir, "PayClient.kt", Samples.CLIENT_UNKEYED)
        val row = "| PayClient.kt | 3 | SK088-R05 | error | Payment call without an idempotency key. |"
        val implicit = run("scan", dir.toString())
        val explicit = run("scan", dir.toString(), "--format", "md")
        assertEquals(1, implicit.code)
        assertTrue(implicit.out.contains(row))
        assertEquals(implicit.out, explicit.out)
        assertEquals(
            run("scan", dir.toString(), "--format=json").out,
            run("scan", dir.toString(), "--format", "json").out,
        )
    }

    @Test
    fun cleanReceiverExitsZero(
        @TempDir dir: Path,
    ) {
        write(dir, "PayHook.kt", Samples.receiver())
        val result = run("scan", dir.toString(), "--format", "json")
        assertEquals(0, result.code)
        assertEquals("{\"count\":0,\"findings\":[]}\n", result.out)
        assertTrue(run("scan", dir.toString()).out.contains("No findings."))
    }

    @Test
    fun projectWithoutPaymentsExitsZero(
        @TempDir dir: Path,
    ) {
        write(dir, "Util.kt", Samples.NO_PAYMENTS)
        assertEquals(0, run("scan", dir.toString()).code)
    }

    @Test
    fun everyRuleHasPositiveAndNegativeEndToEnd(
        @TempDir dir: Path,
    ) {
        for (case in Samples.cases()) {
            write(dir, "${case.rule}/bad/A.kt", case.bad)
            write(dir, "${case.rule}/good/A.kt", case.good)
            val bad = run("scan", dir.resolve("${case.rule}/bad").toString(), "--format", "json")
            val good = run("scan", dir.resolve("${case.rule}/good").toString(), "--format", "json")
            assertEquals(1, bad.code, case.rule)
            assertTrue(bad.out.contains(case.rule), case.rule)
            assertFalse(good.out.contains(case.rule), case.rule)
        }
    }

    @Test
    fun outputIsByteIdenticalAndSorted(
        @TempDir dir: Path,
    ) {
        write(dir, "b/Z.kt", Samples.CLIENT_UNKEYED)
        write(dir, "a/Y.kt", Samples.SIGNATURE_EQ)
        write(dir, "a/W.java", Samples.JAVA_RECEIVER)
        val first = run("scan", dir.toString(), "--format", "json")
        val second = run("scan", dir.toString(), "--format", "json")
        assertEquals(first.out, second.out)
        assertEquals(first.code, second.code)
        val order = listOf("a/W.java", "a/Y.kt", "b/Z.kt").map { first.out.indexOf(it) }
        assertEquals(order.sorted(), order)
        assertFalse(order.contains(-1))
    }

    @Test
    fun singleFileRootAndIgnoredFiles(
        @TempDir dir: Path,
    ) {
        write(dir, "build/Gen.kt", Samples.CLIENT_UNKEYED)
        write(dir, "notes.txt", Samples.CLIENT_UNKEYED)
        assertEquals(0, run("scan", dir.toString()).code)
        write(dir, "One.kt", Samples.CLIENT_UNKEYED)
        val single = run("scan", dir.resolve("One.kt").toString(), "--format", "json")
        assertEquals(1, single.code)
        assertTrue(single.out.contains("\"file\":\"One.kt\""))
    }

    @Test
    fun usageErrorsExitTwo() {
        val bad =
            listOf(
                emptyList<String>(),
                listOf("scan"),
                listOf("bogus", "x"),
                listOf("scan", "x", "y"),
                listOf("scan", "x", "--format"),
                listOf("scan", "x", "--format", "xml"),
                listOf("scan", "x", "--bogus"),
                listOf("scan", "a\u0000b"),
            )
        for (args in bad) {
            val err = StringBuilder()
            assertEquals(2, runCli(args, StringBuilder(), err), args.toString())
            assertTrue(err.startsWith("webhook-pay-review:"), args.toString())
            assertTrue(err.contains("usage: webhook-pay-review scan"), args.toString())
        }
    }

    @Test
    fun missingPathExitsTwo(
        @TempDir dir: Path,
    ) {
        val result = run("scan", dir.resolve("nope").toString())
        assertEquals(2, result.code)
        assertTrue(result.err.contains("path not found"))
    }

    @Test
    fun limitsRaiseTypedErrors(
        @TempDir dir: Path,
    ) {
        write(dir, "A.kt", "class A")
        write(dir, "B.kt", "class B")
        assertEquals("too_many_files", assertThrows<ReviewException> { Reviewer.scan(dir, maxFiles = 1) }.code)
        assertEquals("file_too_large", assertThrows<ReviewException> { Reviewer.scan(dir, maxFileBytes = 3L) }.code)
        assertEquals(emptyList<Finding>(), Reviewer.scan(dir))
    }

    @Test
    fun longPathsAreClippedInMessages() {
        val error = assertThrows<ReviewException> { Reviewer.scan(Path.of("x".repeat(300))) }
        assertEquals("path_not_found", error.code)
        assertTrue(error.message.orEmpty().length < 200)
    }
}
