# API error codes

Every error response is RFC 9457 Problem Details (`application/problem+json`) with a stable `code` extension (blueprint 6.9). Clients must branch on `code`, never on `title` or `detail`.

**Rules for every error**

- `detail` is fixed, safe text. It never echoes request input and never reveals stack traces, SQL or internal names.
- Responses never reveal whether another customer's resource or a username exists.
- A code, once published, keeps its meaning. New codes may be added.

| `code` | Status | Meaning | Status in this project |
|---|---|---|---|
| `RESOURCE_NOT_AVAILABLE` | `404` | The resource does not exist or is not available to the caller | Implemented |
| `AUTHENTICATION_REQUIRED` | `401` | Missing or invalid credentials | Implemented |
| `ACCESS_DENIED` | `403` | Authenticated, but not allowed to do this | Implemented (Assignment 5, Step 2) |
| `LOGIN_FAILED` | `401` | A login attempt failed; the reason is never given | Implemented (Assignment 5, Step 6) |
| `CSRF_TOKEN_INVALID` | `403` | A state-changing request without a valid CSRF token | Implemented (Assignment 5, Step 6) |
| `REQUEST_VALIDATION_FAILED` | `400` | Malformed JSON or invalid field format | Planned |
| `IDEMPOTENCY_KEY_CONFLICT` | `409` | Idempotency key reused with a different body | Planned (transfers) |
| `INVALID_STATE_TRANSITION` | `409` | Invalid account or transfer state change | Planned |
| `INSUFFICIENT_AVAILABLE_FUNDS` | `422` | Not enough available balance | Planned (transfers) |
| `RATE_LIMIT_EXCEEDED` | `429` | Too many requests | Planned (Phase 10) |
| `INTERNAL_ERROR` | `500` | Unexpected server failure. The response adds `errorId`, which matches exactly one `ERROR` log entry | Implemented (Assignment 5, Step 7) |