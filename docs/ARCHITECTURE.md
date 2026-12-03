# Architecture

## Purpose

`io.github.trysac:webhook-payment-idempotency-review` is a small, dependency-free Kotlin library and CLI. It reads Kotlin and Java sources and reports heuristic findings for payment webhook receivers and payment calls: signature verification, constant-time comparison, timestamp tolerance, deduplication, idempotency keys, acknowledgement order and event ordering.

## Shape

```text
CLI (runCli, Main.kt) --+
                        +--> Reviewer.scan (file walk, limits) --> Rules.analyze --> Acknowledgement
library callers --------+                                              |
                        +--> Report.toJson / Report.toMarkdown <-- Finding list
```

- **Public API**: `Reviewer`, `Report`, `Text`, `Finding`, `Severity`, `ExitCode`, `ReviewException`, `BlankInputException`, `runCli`, `main`. `internal` and `private` declarations may change without a major version.
- **Analysis**: `Rules` applies seven line-based heuristics (SK088-R01 to R07) to each file after removing comment lines and lines over 2000 characters. `Acknowledgement` detects early 2xx responses by tracking brace depth within a handler.
- **Errors**: invalid input throws `ReviewException` (with a stable `code`) or `BlankInputException`, both `IllegalArgumentException` subclasses. The library itself never prints or exits; only `runCli` writes to the given appendables and `main` exits the process.
- **Side effects**: reading files under the scanned path only. No network, no environment reads.

## Quality contract

`scripts/Check.java` is the single definition of the gates; `fabrica.json` tells the factory how to run it. See [TESTING.md](TESTING.md).

## Decisions

Architecture decisions are recorded in [decisions/](decisions/) as numbered ADRs.
