# Line-based heuristic rules with a library entry point

Status: accepted (generated, pending human review)

## Context

The tool must review payment webhook receivers and payment calls in Kotlin and Java deterministically, without network access, environment reads or executing the analysed code. Quality gates forbid third-party dependencies, and the build manifest cannot be changed, so the project has no application plugin.

## Decision

Implement SK088-R01 to SK088-R07 as regex heuristics over comment-stripped source lines, with a brace-depth tracker for the acknowledgement-order rule (R06). Expose a library API (Reviewer, Report, runCli) with a thin main function, a typed ReviewException with stable codes, and limits for file size, file count, directory depth and line length. Findings are sorted by file, line and rule so output is byte-identical across runs.

## Consequences

The tool is fast, dependency-free and easy to test with inline samples. It cannot see verification, deduplication or keys that live in other files, filters or interceptors, so each rule documents its heuristic caveat. The CLI is run through the compiled classes and the `kotlin` launcher until a human adds an application plugin to the build.
