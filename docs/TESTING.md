# Testing

## Running

```sh
java scripts/Gradle.java test   # JUnit 5 and jqwik tests
java scripts/Check.java         # every gate
```

## Policy

- Tests exercise the public API and assert returned values, thrown exceptions and their messages.
- Property tests (jqwik `@Property`) state invariants: determinism and findings staying inside the text (`AnalyzerPropertiesTest`), idempotence and trimming of `Text.normalize` (`TextPropertiesTest`).
- Each rule has at least one positive and one negative sample (`RulesTest`, `Samples.cases()`).
- Tests are deterministic: no network, no environment reads, temporary directories for file fixtures.

## Test files

- `RulesTest.kt`: unit tests for each rule SK088-R01 to R07, comment and long-line handling, null checks on signatures, `equals` on signatures, severity and line numbers.
- `AnalyzerPropertiesTest.kt`: jqwik properties of `Rules.analyze`.
- `CliTest.kt`: end-to-end runs of `runCli` with JSON and Markdown output, exit codes 0, 1 and 2, byte-identical sorted output, ignored directories, limits and clipped messages.
- `ReportTest.kt`: JSON and Markdown escaping and the empty report.
- `TextTest.kt` and `TextPropertiesTest.kt`: `Text.normalize` and `BlankInputException`.
- `DocsTest.kt`: README section headings and length, presence of the documentation files, and the skill frontmatter.
- `Samples.kt`: inert sample sources used as input text; they are never compiled or executed.

## Layout

Tests live in `src/test/kotlin/` in the library's package. Samples are kept in `Samples.kt` and written to temporary directories by the end-to-end tests.
