# Rules

All rules are line-based heuristics over source text; they do not parse or run the code. Comment lines and
lines over 2000 characters are ignored. Receiver rules (R01, R03, R04, R06, R07) apply to files that have a
POST endpoint (`@PostMapping`, `@RequestMapping`, `@POST`, or a `post(` route) and mention `webhook` or `event`.

## SK088-R01 receiver without signature verification

- What: a webhook receiver with no HMAC, `verify...(`, `constructEvent`, `isEqual` or `...signature...(` call.
- Why: anyone can post forged payment events.
- Fix: compute the HMAC over the raw request body and reject mismatches before parsing.
- Caveat: verification done in a filter or another file is not seen; move or mark it in the receiver.

## SK088-R02 signature compared without constant time

- What: `signature == expected`, `!=` or `.equals(` on names containing signature, hmac, digest or sig.
- Why: early-exit comparison leaks timing information.
- Fix: `MessageDigest.isEqual` on the byte arrays.
- Caveat: names are matched by text; a variable named `design` ends with `sig` and can be flagged.

## SK088-R03 no timestamp tolerance

- What: a receiver that never mentions tolerance, timestamp, replay or maxAge.
- Why: a captured valid request can be replayed later.
- Fix: sign the timestamp with the body and reject events older than a small window (for example 5 minutes).
- Caveat: any mention of the words satisfies the check.

## SK088-R04 no deduplication by event id

- What: no processed-events table, `alreadyProcessed`, `isDuplicate`, `dedup`, `inbox`, `ON CONFLICT`,
  `putIfAbsent`, `setIfAbsent` or similar.
- Why: providers retry; a retried event runs twice and can charge or ship twice.
- Fix: insert the event id with a unique constraint before processing; skip when it already exists.
- Caveat: deduplication in another layer is not seen.

## SK088-R05 payment call without idempotency key

- What: a call such as `gateway.createCharge(`, `Charge.create(`, `paymentService.pay(` or a `.post(` to
  `/charges`, `/payments`, `/payment_intents`, `/refunds` with no `Idempotency-Key` within 3 lines before or
  12 lines after.
- Why: a network retry creates a second charge.
- Fix: derive a stable key from the order and attempt, and send it as the `Idempotency-Key` header.
- Caveat: keys set by a shared HTTP interceptor are not seen.

## SK088-R06 2xx before persisting the event

- What: an unconditional 2xx response (`return ResponseEntity.ok`, `call.respond(HttpStatusCode.OK)`) followed
  by a save in the same handler, or persistence only inside an async block.
- Why: a crash after the response loses the event, and the provider will not retry.
- Fix: persist the event (inbox row) first, then acknowledge; process asynchronously from the inbox.
- Caveat: only the first handler of a file is checked.

## SK088-R07 state updated without event order check

- What: `x.status = ...`, `setStatus(`, `markPaid(` and similar with no sequence, version, occurredAt,
  isNewer or similar check in the file.
- Why: events can arrive out of order; an old event can overwrite a newer state.
- Fix: compare the event sequence or timestamp with the stored one and ignore stale events.
- Caveat: a word like `version` anywhere in the file satisfies the check.
