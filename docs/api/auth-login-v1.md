# API contract: login, logout and CSRF (v1)

| Field | Value |
|-------|-------|
| Module | `identity` |
| Status | Accepted — to be implemented in Assignment 5, Step 6 |
| Base path | `/api/v1/auth` (blueprint 6.2) |
| Decision | [ADR-004](../adr/ADR-004-session-authentication-first.md) |

## The flow

1. `GET /auth/csrf` → CSRF token (creates a session to hold it).
2. `POST /auth/login` with the token → new session ID; the old token is no longer valid.
3. `GET /auth/csrf` → fresh token.
4. Every request sends the session cookie; `POST`, `PUT`, `PATCH`, `DELETE` also send `X-CSRF-TOKEN`.
5. `POST /auth/logout` with the token → session destroyed. Fetch a new token before logging in again.

## `GET /api/v1/auth/csrf`

**Access:** public.

**Response `200 OK`**

```json
{
  "headerName": "X-CSRF-TOKEN",
  "token": "opaque-value-that-changes-on-every-call"
}
```

- The token value differs on every call (BREACH protection); every returned value is valid until the token rotates at login or logout.
- Clients treat `token` as opaque and send it back unchanged in the header named by `headerName`.

## `POST /api/v1/auth/login`

**Access:** public. CSRF token required.
**Request:** `Content-Type: application/x-www-form-urlencoded`, fields `username` and `password`.

**Response `200 OK`:** the same body as [`GET /api/v1/auth/session`](auth-session-v1.md), and a `Set-Cookie` with a **new** session ID.

**Response `401 Unauthorized`** — wrong password, unknown username, disabled or locked identity. All identical:

```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "The login attempt failed.",
  "instance": "/api/v1/auth/login",
  "code": "LOGIN_FAILED"
}
```

**Response `403 Forbidden`:** missing or invalid CSRF token (`CSRF_TOKEN_INVALID`).

## `POST /api/v1/auth/logout`

**Access:** any caller with a valid CSRF token; idempotent.
**Response `204 No Content`:** the session is destroyed and the session cookie cleared.
**Response `403 Forbidden`:** missing or invalid CSRF token.

## Session cookie

| Attribute | Value |
|---|---|
| Name | `JSESSIONID` |
| `HttpOnly` | Always |
| `SameSite` | `Strict` |
| `Secure` | Always, except the `local` and `test` profiles |
| Idle timeout | 15 minutes |

## Never

- Passwords in query strings, URLs or logs.
- Session IDs or CSRF tokens in logs, tickets or chats.
- A response that says *why* a login failed.