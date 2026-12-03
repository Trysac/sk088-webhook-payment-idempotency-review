# Usage

```sh
webhook-pay-review scan <path> [--format json|md]
```

`webhook-pay-review` is the compiled entry point `io.github.trysac.webhook_payment_idempotency_review.MainKt`
(see the README for the `kotlin -cp` alias).

## Arguments

- `scan <path>`: a `.kt` or `.java` file, or a directory scanned recursively (depth 32). Directories named
  `build`, `.git`, `.gradle` and `node_modules` are skipped. Other file types are ignored.
- `--format json|md` (or `--format=json`): `json` prints one line `{"count":N,"findings":[...]}`; `md` (the
  default) prints a Markdown table, or `No findings.`.

A finding has `file` (relative path with `/`), `line` (1-based), `rule`, `severity` (`error` or `warning`)
and `message`. Findings are sorted by file, line and rule, so two runs on the same input are byte-identical.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | No findings |
| 1 | At least one finding |
| 2 | Usage error (unknown option, missing path, bad format), missing path, file over 1 MiB, more than 5000 files |

Errors go to standard error as `webhook-pay-review: <message>`. Library callers get a `ReviewException` with
a stable `code`: `usage`, `path_not_found`, `too_many_files`, `file_too_large`, `io_error`.
