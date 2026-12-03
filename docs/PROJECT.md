# Project record

## Objective

Review payment webhook receivers and payment calls in Kotlin and Java sources for signature checks, replay protection, duplicate events, idempotency keys and event ordering, and report heuristic findings as JSON or Markdown. The tool is provider-neutral and deterministic.

## Scope

- In scope: the `webhook-pay-review scan` command with `--format json|md`, seven heuristic rules SK088-R01 to SK088-R07, the public API documented in [README.md](../README.md), the Lite agent skill that runs with POSIX sh and awk, and the PRO pack.
- Out of scope: calling payment gateways, using real keys, PCI compliance assessment, and any network access.

## Timeline

| Date | Event |
|---|---|
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric | Value |
|---|---|
| Tokens (input / output) | 487366 / 301963 |
| Hours (human) | pending measurement |
| Cost (USD) | 1.8102 |

## Factory run sk088 (measured from API usage)

| Date (UTC) | Phase | Model | Batch | Input | Output | Cache write | Cache read | Cost (USD) |
|---|---|---|---|---|---|---|---|---|
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4589 | 128000 | 7259 | 0 | 0.6591 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4589 | 66318 | 0 | 7259 | 0.3365 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | no | 8 | 1557 | 10266 | 65522 | 0.0478 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | no | 6 | 1227 | 12454 | 48581 | 0.0483 |
| 2026-12-03 | generation | claude-sonnet-5-5 | yes | 4749 | 95728 | 0 | 7259 | 0.4838 |
| 2026-12-03 | fix-1 | claude-sonnet-5-5 | yes | 12 | 790 | 22814 | 73034 | 0.0532 |
| 2026-12-03 | fix-2 | claude-sonnet-5-5 | yes | 12 | 1389 | 22539 | 71747 | 0.0556 |
| 2026-12-03 | audit | claude-sonnet-5-5 | yes | 10 | 1709 | 28153 | 74163 | 0.0686 |
| 2026-12-03 | fix-3 | claude-sonnet-5-5 | yes | 14 | 610 | 23408 | 95864 | 0.0547 |
| 2026-12-03 | docs | claude-haiku-5-5 | yes | 29948 | 4635 | 0 | 0 | 0.0027 |

Total: $1.8102. Prices: Anthropic list prices. Providers serve the current version of each model id, so the date tells which version answered; versions, launch stages and price sources per line are in the factory's model register (docs/MODELS.md).
