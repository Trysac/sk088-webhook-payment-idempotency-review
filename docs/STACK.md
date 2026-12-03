# Stack

## Used

| Tool | Why |
|---|---|
| Kotlin 2 (JVM 21) | Language of the library and CLI; JVM bytecode 21. |
| Gradle (Kotlin DSL) | Build; the wrapper pins the distribution by SHA-256 and `gradle.lockfile` locks the configurations. |
| ktlint (Spotless) | Formatting, applied and checked by Spotless. |
| detekt | Static analysis with KDoc required on the public API. |
| JUnit 5 + jqwik | Example-based and property-based tests on the JUnit Platform. |
| Kover | Line coverage of the library; the gate reads its XML report. |
| Semgrep CE + OSV-Scanner | Rules of the factory; OSV advisories over the locked dependencies. |
| gitleaks | Secret scanning locally. |

## Discarded

| Tool | Why not |
|---|---|
| Maven | Gradle is the build the Kotlin tooling is made for. |
| Kotest | jqwik and JUnit 5 cover examples and properties. |
| Dokka | KDoc presence is enforced by detekt; a rendered site is not needed. |
| Shell scripts for gates | Not portable to Windows; the gates are a Java program in `scripts/Check.java`. |
