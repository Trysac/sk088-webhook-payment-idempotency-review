---
name: webhook-payment-idempotency-review
description: "Review payment webhook receivers and payment calls in Kotlin for signature checks, retries, duplicate events and reconciliation. Reads Kotlin/Java sources; provider-neutral. Use when reviewing payment webhooks or preventing duplicate charges."
---

# Webhook and payment idempotency review (Lite)

## When to use

- "Review my payment webhook" or "prevent duplicate charges".
- A controller receives an `event` and updates an order.
- Charge requests are sent without an `Idempotency-Key`.
- A signature is compared with `==`.

## Agent flow

1. Locate webhook receivers and payment calls in the `*.kt` and `*.java` sources.
2. Run `sh scripts/scan-lite.sh <path>` (checks R01, R04 and R05; no build needed).
3. Verify the signature is computed on the raw body and that a time tolerance exists.
4. Verify deduplication by event id.
5. Verify idempotency keys on charge and refund calls.
6. Review reconciliation and out-of-order events with `references/checklist.md`.
7. Deliver the report: one line per finding, with file, line, rule and a fix.

## Scripts

`scripts/scan-lite.sh <path>` prints `file:line: RULE message` and exits 0 (no findings), 1 (findings) or 2
(usage error). It only reads files and uses `find`, `sort` and `awk`.

- SK088-R01 receiver without signature verification
- SK088-R04 no deduplication by event id
- SK088-R05 payment call without idempotency key

Results are heuristics: confirm each by reading the code. Use on your own code only.
