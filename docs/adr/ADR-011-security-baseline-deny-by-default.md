# ADR-011: Security baseline — explicit, deny-by-default filter chain

| Field | Value |
|-------|-------|
| Status | Accepted — the temporary HTTP Basic decision is superseded by [ADR-004](ADR-004-session-authentication-first.md) |
| Date | 2026-12-19 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 5.2 (deny by default), 6.2 (`/auth/session`), 6.4 (products access decision), 6.9 (error model), 10.2 ticket 7; ADR-010; Learning Log 05, Step 2 |

## Context

Adding `spring-boot-starter-security` (Learning Log 05, Step 1) gave Spring Boot's default chain:

- every request requires authentication, with form login and HTTP Basic both enabled;
- one generated development user with no authorities;
- `/actuator/health` public, with full details in `local`;
- `401` responses with an empty body, unlike the Problem Details returned by our controllers.

This configuration is implicit: it is not visible in the code or in reviews, and it can change when Spring Boot changes. With an "authenticated" catch-all, **every new endpoint is automatically open to every logged-in user**. Once staff endpoints exist (Step 3), a forgotten rule would let any customer call them.

## Options considered

1. **Keep Spring Boot's default chain.** No work; implicit; the forgotten-rule risk above; error format inconsistent.
2. **Own chain, `anyRequest().authenticated()` as the catch-all.** Visible in code, but still fails open for logged-in users.
3. **Own chain, explicit allow rules, `anyRequest().denyAll()` as the catch-all.** Every endpoint is unreachable until a rule names it.

## Decision

Option 3. One `SecurityFilterChain` bean with these rules, evaluated top to bottom; the first match decides:

| # | Matches | Rule | Reason |
|---|---|---|---|
| 1 | `ERROR` dispatches | `permitAll` | The original request was already authorized. Without this, a real error (e.g. `500`) would be re-authorized and masked as `401`/`403`. Error responses contain no stack trace or SQL |
| 2 | `GET /actuator/health`, `GET /actuator/health/**` | `permitAll` | Platforms probe health without credentials (ADR-010) |
| 3 | `GET /api/v1/products`, `GET /api/v1/products/*` | `permitAll` | Public product catalogue — see below |
| 4 | `GET /api/v1/auth/session` | `authenticated` | Any logged-in identity may read its own summary (blueprint 6.2) |
| 5 | Any other request | `denyAll` | Deny by default (blueprint 5.2) |

**Products are public (read-only).** Banks publish savings product terms so that prospective customers can compare them before signing up; in the account-opening journey (blueprint 1.4) logged-in customers choose from the same catalogue. The catalogue holds only published terms of active products — no customer data, no internal IDs. Scraping is an accepted risk; rate limiting is a Phase 10 topic. Only `GET` is public: any other method on the same paths falls through to `denyAll`.

**Authentication mechanism (temporary): HTTP Basic only.**

- Form login is off: this is a REST API with no HTML pages.
- HTTP Basic sends `Base64(username:password)` on every request, so it is acceptable only on `localhost` or over HTTPS. Step 6 replaces it with session login (blueprint 5.4, Stage C).

**CSRF protection stays enabled.** It costs nothing for `GET`, and disabling it "for now" is exactly the kind of temporary change that ships. Step 6 handles CSRF for session login.

**Security failures use Problem Details** (blueprint 6.9), formatted in one place together with all other API errors:

| Situation | Status | `code` | `detail` |
|---|---|---|---|
| Missing or invalid credentials | `401` | `AUTHENTICATION_REQUIRED` | `Authentication is required to access this resource.` |
| Authenticated, not allowed | `403` | `ACCESS_DENIED` | `You do not have permission to perform this action.` |

- The `detail` is fixed text: it never says whether the username exists or why the credentials were wrong, and never echoes input.
- While HTTP Basic is used, a `401` also carries `WWW-Authenticate: Basic realm="northstar"`, as HTTP requires.

## Consequences

**Positive**

- A new endpoint is unreachable until its pull request adds a rule. Mistakes fail closed and are noticed immediately.
- All access rules are in one class, visible in every review.
- Clients see one error format for every failure.

**Negative**

- Every new endpoint needs a rule — one more line per pull request (intended).
- Spring Boot's generated `user` remains until Step 3 defines real users: defining a `SecurityFilterChain` does not remove the default `UserDetailsService`.
- Health details are still visible to anonymous callers in `local` until Step 7.

**Rules for pull requests**

- Every new endpoint adds its rule to the chain, above the `denyAll` catch-all.
- From Step 7 on, every rule has a test proving both the allowed and the denied case.

## Review triggers

- Step 6: session login replaces HTTP Basic; CSRF and session settings are revisited.
- Step 7: Actuator access and health details.
- Any request to make an additional endpoint public.

## Update (2026-12-24)

HTTP Basic was replaced by session login (ADR-004). Rule 4 (`GET /api/v1/auth/session`) is unchanged; the chain gained rules for `GET /api/v1/auth/csrf` and `POST /api/v1/auth/login` / `logout` (public) and for the staff catalogue (ADR-012). `401` responses no longer carry `WWW-Authenticate`. The current list of rules is the README API table and each contract's **Access** row.