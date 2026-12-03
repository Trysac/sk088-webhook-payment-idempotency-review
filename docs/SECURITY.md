# Security notes

## Threat model

`io.github.trysac:webhook-payment-idempotency-review` reads source files under a path given by the caller and writes a report. It makes no network calls and reads no environment variables.

Defended:

- **Untrusted input in the scanned tree**: the analysed code is never compiled or executed; it is read as text, with comment lines and lines over 2000 characters ignored.
- **Resource exhaustion**: a scan fails with `ReviewException` when a root holds more than 5000 source files (`too_many_files`), when a file exceeds 1 MiB (`file_too_large`), or when the walk goes deeper than 32 directory levels.
- **Unstable output**: findings are sorted by file, line and rule, so output is byte-identical across runs.
- **Report injection**: JSON strings escape quotes, backslashes and control characters; Markdown cells escape pipes and newlines.
- **Long messages**: paths and echoed arguments are clipped to 100 characters.

Not defended:

- **Detection completeness**: the rules are line-based heuristics. They can miss problems (false negatives) and flag safe code (false positives); findings are review prompts, not proof of a vulnerability.
- **Symbolic links and special files**: candidate files are filtered with `Files.isRegularFile`, but the walk is not hardened against adversarial directory trees beyond the depth and count limits.
- **Scanning untrusted repositories with large files below the limit**: up to 5000 files of 1 MiB each may be read in one scan.
- **Supply chain**: a compromised dependency, Gradle plugin or build tool. Mitigation: standard library only; plugins and dependencies pinned in `build.gradle.kts`; the Gradle distribution pinned by SHA-256; OSV-Scanner over the locked dependencies.
- **Leaked secrets**: tokens committed by mistake. Mitigation: `gitleaks` runs in the local gates; `.env` files are git-ignored.

## Publishing

Releases are git tags; publishing to Maven Central needs a namespace account and a signing key, which are never stored in the repository.

To report a vulnerability, see [SECURITY.md](../SECURITY.md).
