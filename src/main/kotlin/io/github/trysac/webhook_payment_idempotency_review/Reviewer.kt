package io.github.trysac.webhook_payment_idempotency_review

import java.io.IOException
import java.io.UncheckedIOException
import java.nio.file.Files
import java.nio.file.Path

/** Scans Kotlin and Java sources for payment webhook and idempotency problems. */
public object Reviewer {
    /** Default maximum size in bytes of one scanned file. */
    public const val MAX_FILE_BYTES: Long = 1_048_576L

    /** Default maximum number of scanned files. */
    public const val MAX_FILES: Int = 5_000

    private const val MAX_DEPTH = 32
    private val SKIPPED_DIRS = setOf("build", ".git", ".gradle", "node_modules")
    private val SOURCE_EXTENSIONS = setOf("kt", "java")

    /** Analyzes the [text] of one source file, labelling findings with [path]. */
    public fun analyze(
        path: String,
        text: String,
    ): List<Finding> = Rules.analyze(path, text)

    /**
     * Scans [root] (a file or a directory) and returns findings sorted by file, line and rule.
     *
     * @throws ReviewException when the path is missing, unreadable, holds more than [maxFiles] sources
     *   or a file larger than [maxFileBytes]
     */
    public fun scan(
        root: Path,
        maxFiles: Int = MAX_FILES,
        maxFileBytes: Long = MAX_FILE_BYTES,
    ): List<Finding> {
        if (!Files.exists(root)) {
            fail("path_not_found", "path not found: ${clip(root.toString())}")
        }

        val files = collect(root)
        if (files.size > maxFiles) {
            fail("too_many_files", "more than $maxFiles source files")
        }

        val found = files.flatMap { analyzeFile(root, it, maxFileBytes) }
        return found.sortedWith(compareBy<Finding>({ it.file }, { it.line }, { it.rule }))
    }

    private fun collect(root: Path): List<Path> {
        val files =
            try {
                Files.walk(root, MAX_DEPTH).use { stream -> stream.filter { isCandidate(root, it) }.toList() }
            } catch (e: IOException) {
                ioFailure(root, e)
            } catch (e: UncheckedIOException) {
                ioFailure(root, e)
            }
        return files
    }

    private fun isCandidate(
        root: Path,
        path: Path,
    ): Boolean {
        val inSkipped = root.relativize(path).any { it.toString() in SKIPPED_DIRS }
        val extension = path.fileName.toString().substringAfterLast('.', "")
        return !inSkipped && extension in SOURCE_EXTENSIONS && Files.isRegularFile(path)
    }

    private fun analyzeFile(
        root: Path,
        file: Path,
        maxBytes: Long,
    ): List<Finding> {
        val display = if (root == file) file.fileName.toString() else root.relativize(file).joinToString("/")
        return Rules.analyze(display, readSource(file, maxBytes))
    }

    private fun readSource(
        file: Path,
        maxBytes: Long,
    ): String {
        try {
            if (Files.size(file) > maxBytes) {
                fail("file_too_large", "file exceeds $maxBytes bytes: ${clip(file.toString())}")
            }
            return String(Files.readAllBytes(file), Charsets.UTF_8)
        } catch (e: IOException) {
            ioFailure(file, e)
        }
    }

    private fun ioFailure(
        path: Path,
        cause: Exception,
    ): Nothing = throw ReviewException("io_error", "cannot read: ${clip(path.toString())}", cause)
}
