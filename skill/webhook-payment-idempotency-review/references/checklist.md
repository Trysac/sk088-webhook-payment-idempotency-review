# Review checklist

## Signature

- The HMAC is computed over the raw request body, not over re-serialized JSON.
- The comparison is constant time (`MessageDigest.isEqual`), never `==`.
- The signed timestamp is checked against a short tolerance to stop replays.

## Duplicates

- The event id is stored with a unique constraint before any side effect.
- A repeated event returns 2xx without running the side effect again.

## Payment calls

- Every charge, capture and refund sends an `Idempotency-Key` that is stable across retries.
- The key is derived from the order and attempt, not from a random value per call.

## Acknowledgement and order

- The event is saved before the 2xx response.
- State changes compare the event sequence or time with the stored state.

## Reconciliation

- A scheduled job compares provider records with local orders and reports differences.
- Missing events can be replayed from the provider without double effects.
