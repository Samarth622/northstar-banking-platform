# Runbook: security problems (401, 403, login)

**Applies to:** local development. **Current state:** own deny-by-default chain (ADR-011), method security (ADR-013), identities in the database (ADR-014), and session login with CSRF tokens (ADR-004). In `local` and `test` the seeder creates `asha.customer` and `ravi.operations`. The login flow is in the README (API → Logging in).

All `401`/`403` responses are Problem Details: `401` has `"code":"AUTHENTICATION_REQUIRED"`, `403` has `"code":"ACCESS_DENIED"`.

## Diagnosis table

**Login and session**

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| `401 LOGIN_FAILED` | Wrong username or password, identity disabled or locked, or not seeded | Startup log: `Seeded synthetic identity …`; `SELECT username, enabled, locked FROM identity_users;`; the `.env` value | Correct the credentials; locally, re-enable deliberately |
| `403 CSRF_TOKEN_INVALID` | No `X-CSRF-TOKEN` header; a token from **before** login or logout (it rotates); a token from another session or cookie jar | When and with which jar the token was fetched | `GET /api/v1/auth/csrf` again with the **same** jar, send it as `X-CSRF-TOKEN`. **Never disable CSRF** |
| `401 AUTHENTICATION_REQUIRED` right after a successful login | The session cookie was not sent: `-b $jar` missing, a different jar file, or `Secure` cookies over plain HTTP | `Select-String -Path $jar -Pattern JSESSIONID`; `server.servlet.session.cookie.secure` in the profile | Send the jar; `local`/`test` must have `secure: false` |
| `401` after some time without requests | The session expired (15 minutes idle) | Time since the last request | Log in again |
| Everyone is logged out after a restart | Sessions live in the server's memory | — | Expected (shared storage: Phase 11) |
| A disabled or locked identity still works with its existing session | Known gap: status is checked at login only (ADR-004) | — | Wait for the timeout or restart the app; the real fix is Phase 8 |
| `GET /api/v1/auth/login` gives `401` | Login is `POST` only; there is no login page by design | The HTTP method | Use `POST` with form fields |
| A browser blocks the API from another origin | No CORS configuration, by design (ADR-004) | — | Expected until a browser client exists; then an explicit allowlist |

**Identities and seeding**

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| `401` for every login, `LazyInitializationException` in the log | Roles read outside a transaction | `@Transactional` and `@EntityGraph` in `DatabaseUserDetailsService` / `IdentityUserRepository` | Restore both |
| Several `select` statements per login | `@EntityGraph` missing (N+1) | `IdentityUserRepository.findByUsername` | Restore it |
| Startup fails: `northstar.identity.seed.…-password must be set to at least 12 characters` | `NORTHSTAR_DEMO_*` missing, `change-me` or too short | `.env` | Generate a random value |
| Startup fails: `Could not resolve placeholder 'NORTHSTAR_DEMO_…'` | Variable missing, or the profile file doesn't import `.env` | `.env`; `spring.config.import` | Add the variable |
| Startup fails: `Role … does not exist: has Flyway V5 been applied?` | Migrations missing or failed | `flyway_schema_history` | Fix migrations first (database runbook) |
| `Using generated security password` appears | No `UserDetailsService` bean | Package of `DatabaseUserDetailsService` | Restore it |

**Rules and errors**

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| `401`/`403` on an endpoint you just added | No rule: falls through to `denyAll` | `SecurityConfig` | Add a rule **above** `anyRequest().denyAll()`; record it in the README API table and the contract's **Access** row |
| `403 ACCESS_DENIED` for a staff identity on a staff endpoint | The identity's roles lack the capability | `GET /api/v1/auth/session` as that identity | Locally: role capability (data). Permanently: a reviewed migration |
| `403` although the URL rule allows the request | The method rule denied it | `@PreAuthorize` on the service method | Grant the capability, or correct both layers |
| A caller without the capability gets `200` from a protected use case | `@EnableMethodSecurity` missing, or the proxy bypassed (same class, `new`) | `SecurityConfig`; how the method is called | Enable; call protected methods only from other beans |
| `401` (not `403`) from a method rule | The caller is anonymous | — | Expected |
| A `@PreAuthorize` method denies everyone | Typo in the authority string | The expression | Use `Authorities` constants |
| `401`/`403` for a path that doesn't exist | By design: `denyAll` hides which paths exist | — | — |
| `401`/`403` with an **empty** body | Entry point or access-denied handler not wired in `exceptionHandling`, or login handlers missing | `SecurityConfig` | Restore them |
| Startup fails after editing `SecurityConfig`; `Caused by:` mentions `anyRequest` | A rule after `anyRequest()` | Rule order | `anyRequest().denyAll()` last |
| `500` where `401`/`403` was expected | An MVC handler caught a security exception | `ApiExceptionHandler`, any catch-all | Re-throw security exceptions |

## Health details and unexpected errors

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| Staff see only `{"status":"UP"}` | The identity lacks `platform:health:read:details`, or logged in before it was granted | `GET /api/v1/auth/session` for that identity | Grant via the role (Flyway `V6`); log in again |
| A customer sees health `components` | `management.endpoint.health.roles` missing: every authenticated user counts as authorized | `application.yml` | Restore `roles: "platform:health:read:details"` |
| `500 INTERNAL_ERROR` with an `errorId` | An unexpected exception | Search the application log for the `errorId` | Fix the cause shown in that one `ERROR` entry |
| An error body with `timestamp`, `status`, `error`, `path` (no `code`) | The exception happened inside a filter, outside Spring MVC | The log at that time | Known gap (Phase 10) |

## Tests

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| Every Spring test fails at startup: connection refused | The Docker database isn't running (tests use it until Phase 2) | `docker compose ps` | `docker compose up --wait` |
| Tests fail: `Could not resolve placeholder` or the seed-password message | `.env` missing values, or `application-test.yml` doesn't import `.env` | `.env`; `application-test.yml` | Add the values / the import |
| A security test fails after a change | A protection was removed or weakened — the test is doing its job | The failure message; `git diff` | Restore the protection, or change it deliberately with an ADR **and** an updated test |
| A session-ID test fails only in MockMvc | MockMvc sends no cookie | The `sessionCookieOf(...)` helper is used on the login request | Use it; check the real app with the curl script first |

## Seeing Spring Security's decisions (TRACE logging)

TRACE output shows every filter a request passes and who the caller is. It can also contain session IDs and request details, so:

- **local only, one session at a time**;
- switched on with an **environment variable**, never in a committed configuration file;
- never pasted into chats, tickets or pull requests;
- any file it was written to is deleted afterwards.

**Switch on (PowerShell, in the window that runs the app):**

```powershell
$env:LOGGING_LEVEL_ORG_SPRINGFRAMEWORK_SECURITY = "TRACE"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

In IntelliJ, add `LOGGING_LEVEL_ORG_SPRINGFRAMEWORK_SECURITY=TRACE` to the run configuration's environment variables instead, and remove it afterwards.

**What to look for:**

| Log text | When | Meaning |
|---|---|---|
| `Will secure any request with [...]` | Startup (from `DefaultSecurityFilterChain`) | The filters of one chain, in order. One line per chain |
| `Invoking <FilterName> (n/N)` | Each request | Which filter runs, and how far the request got |
| `Set SecurityContextHolder to ...` | Each request | Who the caller is: anonymous, or an authenticated token with its authorities |
| `Credentials=[PROTECTED]` | In the line above | Passwords are never printed. If you ever see one, stop and report it |
| `Changed session id from … to …` | At login | Session-fixation protection at work. The IDs are secrets: never copy them out of the log |

**Switch off:**

```powershell
Remove-Item Env:LOGGING_LEVEL_ORG_SPRINGFRAMEWORK_SECURITY
```

Restart and check that no `Invoking …` lines appear. Delete any file the output was saved to.