# API contract: authentication session (v1)

| Field | Value |
|-------|-------|
| Module | `identity` |
| Status | Accepted — to be implemented in Assignment 5, Step 2 |
| Base path | `/api/v1` (blueprint 6.1) |
| Access | Authenticated — any logged-in identity ([ADR-011](../adr/ADR-011-security-baseline-deny-by-default.md)) |

## `GET /api/v1/auth/session`

Returns a summary of the caller who is currently authenticated (blueprint 6.2). It is the simplest way to check *who the server thinks you are*.

**Authentication:** HTTP Basic for now (temporary, ADR-011). With curl, let curl prompt for the password:

```powershell
curl.exe -i -u user http://localhost:8080/api/v1/auth/session
```

**Response `200 OK`**

```json
{
  "username": "asha.customer",
  "authorities": [
    "customer:profile:read:self"
  ]
}
```

- `authorities` is sorted alphabetically and may be empty. Spring Boot's temporary development user `user` has none.
- Authentication factors are **not** listed. Spring Security 7 adds a `FACTOR_PASSWORD` authority (and other `FACTOR_*` authorities) to every login automatically; they describe *how* the caller logged in, not *what* they may do.

**Response `401 Unauthorized`** — no credentials, or wrong ones. Both cases are identical: the response never says whether the username exists or why authentication failed.

Header (while HTTP Basic is used): `WWW-Authenticate: Basic realm="northstar"`

```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Authentication is required to access this resource.",
  "instance": "/api/v1/auth/session",
  "code": "AUTHENTICATION_REQUIRED"
}
```

## Fields

| Field | Type | Meaning |
|---|---|---|
| `username` | string | The login name of the authenticated identity |
| `authorities` | array of strings | Capabilities granted to the identity (blueprint 5.3), sorted |

**Deliberately never exposed** (blueprint 6.2): password or password hash, credentials of any kind, session ID, account status flags (enabled, locked), internal IDs.

## Compatibility rules for v1

Same as [products-v1](products-v1.md#compatibility-rules-for-v1): new optional fields are allowed; removing, renaming or changing the type of a field requires v2.