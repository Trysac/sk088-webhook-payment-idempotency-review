# webhook-payment-idempotency-review

Deterministic Kotlin library and CLI that reviews payment webhook receivers and payment calls in Kotlin and Java sources for signature verification, timestamp tolerance, duplicate events, idempotency keys, acknowledgement order and event ordering. It is provider-neutral, makes no network calls, reads no environment variables and never executes the analysed code. The analysis is heuristic: it reports patterns, not proofs.

The repository also ships the free Lite agent skill in `skill/webhook-payment-idempotency-review/`, which works without building anything (POSIX sh and awk).

## Install

Requires JDK 21 and Kotlin 2.

```sh
java scripts/Gradle.java classes
alias webhook-pay-review='kotlin -cp build/classes/kotlin/main io.github.trysac.webhook_payment_idempotency_review.MainKt'
```

The `kotlin` launcher puts the Kotlin runtime on the classpath. The full gates run with `java scripts/Check.java`.

## Usage

```sh
webhook-pay-review scan <path> [--format json|md]
```

The default format is `md`. Example: `PayClient.kt` charges a card without an idempotency key.

```sh
webhook-pay-review scan src --format json
```

```json
{"count":1,"findings":[{"file":"PayClient.kt","line":3,"rule":"SK088-R05","severity":"error","message":"Payment call without an idempotency key."}]}
```

Rules SK088-R01 to SK088-R07 are described in `docs/rules.md`; commands and flags in `docs/usage.md`.

Library use:

```kotlin
import io.github.trysac.webhook_payment_idempotency_review.Reviewer
import java.nio.file.Path

fun main() {
    for (f in Reviewer.scan(Path.of("src"))) println("${f.file}:${f.line}: ${f.rule} ${f.message}")
}
```

## Exit codes

| Code | Meaning |
|---|---|
| 0 | No findings |
| 1 | At least one finding |
| 2 | Usage error or unreadable input |

Public API: `Reviewer.scan(root, maxFiles, maxFileBytes)`, `Reviewer.analyze(path, text)`, `Report.toJson`, `Report.toMarkdown`, `runCli`, `Text.normalize`. Errors: `ReviewException` with a stable `code` (`usage`, `path_not_found`, `too_many_files`, `file_too_large`, `io_error`); `Text.normalize` throws `BlankInputException`.

Limits: 5000 files per scan, 1 MiB per file, directory depth 32, lines over 2000 characters are ignored. Directories named `build`, `.git`, `.gradle` and `node_modules` are skipped.

See [docs/SECURITY.md](docs/SECURITY.md) for the threat model.

MIT licensed. Defensive use on your own code only.
