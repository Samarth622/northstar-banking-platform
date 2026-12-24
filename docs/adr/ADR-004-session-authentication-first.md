# ADR-004: Session authentication first

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-12-23 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 3.10 (ADR-004 reserved), 5.4 Stage C, 6.2, security checklist; supersedes the temporary HTTP Basic decision in ADR-011; Learning Log 05, Step 6 |

## Context

HTTP Basic (ADR-011, temporary) sends the password with every request: a bcrypt check per request (CPU cost, denial-of-service risk), credentials cached by browsers, and no real logout. The blueprint chooses server-side sessions as the first authentication mechanism (Stage C) and OIDC as a later lab (Stage D).

## Options considered

1. **Keep HTTP Basic.**
2. **Own JSON login controller** — must invoke the session-fixation and CSRF strategies manually; easy to get subtly wrong.
3. **Spring Security form login with JSON success/failure handlers** — the framework performs session-fixation protection, CSRF token rotation and security-context persistence.
4. **Bearer tokens (JWT)** — hard to revoke; belong to the OIDC lab.

## Decision

Option 3.

**Endpoints** (`docs/api/auth-login-v1.md`)

| Endpoint | Purpose |
|---|---|
| `GET /api/v1/auth/csrf` | Returns the CSRF header name and token (public) |
| `POST /api/v1/auth/login` | Form fields `username`, `password`; `200` with the session summary; `401 LOGIN_FAILED` |
| `POST /api/v1/auth/logout` | Destroys the session; `204` |
| `GET /api/v1/auth/session` | Unchanged; now authenticated by session cookie |

**Session**

- Server-side `HttpSession` holds the `SecurityContext`; the session ID changes at login (session-fixation protection).
- Cookie: `HttpOnly`; `SameSite=Strict`; `Secure` everywhere except the `local` and `test` profiles (plain HTTP on localhost).
- Idle timeout: 15 minutes.
- No request cache: the API never redirects, and anonymous requests must not create sessions.

**CSRF**

- Enabled for all unsafe methods, including login and logout.
- Expected token stored in the session (`HttpSessionCsrfTokenRepository`); clients send it in `X-CSRF-TOKEN`; it rotates at login and logout.
- Failures: `403 CSRF_TOKEN_INVALID`.

**Removed:** HTTP Basic, and any generated login page.

**`401` responses** carry no `WWW-Authenticate` header: there is no standard challenge scheme for cookie sessions. Deliberate, documented deviation.

**CORS:** none configured, so browsers block cross-origin reads. When a browser client exists: an explicit allowlist of origins, never a wildcard together with credentials.

## Consequences

**Positive**

- One password check per login instead of per request.
- Logout really ends access.
- Session fixation and login CSRF are handled by the framework, not by our code.

**Negative**

- Clients must keep the session cookie and fetch CSRF tokens.
- Sessions live in the server's memory: lost on restart, not shared between instances (Spring Session, Phase 11).
- **A session that already exists survives disabling or locking its identity until the idle timeout.** The blueprint requires invalidation on sensitive account changes: Phase 8, when disabling becomes an audited use case.
- No rate limiting on login yet (Phase 10).

## Review triggers

- A browser single-page client: `csrf.spa()` (cookie-based token) and an explicit CORS allowlist.
- Phase 8: expire sessions when an identity is disabled or locked.
- Multiple instances: shared session storage.
- Stage D: OIDC federation.