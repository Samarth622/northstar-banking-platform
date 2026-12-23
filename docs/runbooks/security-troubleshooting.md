# Runbook: security problems (401, 403, login)

**Applies to:** local development. **Current state:** own deny-by-default chain (ADR-011), method security (ADR-013), HTTP Basic, and identities stored in the database (ADR-014). In `local` and `test` the seeder creates `asha.customer` and `ravi.operations` at startup, with the `NORTHSTAR_DEMO_*` passwords from `.env`.

All `401`/`403` responses are Problem Details: `401` has `"code":"AUTHENTICATION_REQUIRED"`, `403` has `"code":"ACCESS_DENIED"`.

## Diagnosis table

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| `401` for every login | Wrong username (Spring Boot's `user` no longer exists), or the identities were never seeded (e.g. after `docker compose down -v` with seeding off) | Startup log: `Seeded synthetic identity …`; `SELECT username FROM identity_users;` | Use `asha.customer` / `ravi.operations`; make sure `northstar.identity.seed.enabled: true` is in the profile file |
| `401` for one identity with the correct password | The identity is disabled or locked | `SELECT username, enabled, locked FROM identity_users;` | Locally only, and deliberately: `UPDATE identity_users SET enabled = TRUE, locked = FALSE WHERE username = '…';` The seeder never does this |
| `401` for a synthetic identity with the expected password | The typed value differs from `.env` (extra space), or `.env` changed and the app hasn't restarted | `Select-String -Path .env -Pattern NORTHSTAR_DEMO` | Copy without spaces; restart (the seeder re-hashes a changed password) |
| `401` for every login, `LazyInitializationException` in the log | Roles were read outside a transaction | `@Transactional(readOnly = true)` and `@EntityGraph` in `DatabaseUserDetailsService` / `IdentityUserRepository` | Restore both |
| Several `select` statements per login in the SQL log | `@EntityGraph` missing: N+1 queries | `IdentityUserRepository.findByUsername` | Restore `@EntityGraph(attributePaths = {"roles", "roles.capabilities"})` |
| Startup fails: `northstar.identity.seed.…-password must be set to at least 12 characters` | The `NORTHSTAR_DEMO_*` value is missing, `change-me`, or too short | `.env` | Generate a random value (README, Getting started) |
| Startup fails: `Could not resolve placeholder 'NORTHSTAR_DEMO_…'` | Variable missing from `.env`, or the profile file doesn't import `.env` | `.env`; `spring.config.import` in `application-local.yml` / `application-test.yml` | Add the variable |
| Startup fails: `Role … does not exist: has Flyway V5 been applied?` | Migrations missing or failed | `SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;` | Fix the migration problem first (database runbook) |
| `Using generated security password` appears | No `UserDetailsService` bean: `DatabaseUserDetailsService` removed or outside `com.northstar.bank` | Package of `DatabaseUserDetailsService` | Restore it — Boot's generated user must never come back |
| `401`/`403` on an endpoint you just added | No rule for it: it falls through to `denyAll` (ADR-011) | `SecurityConfig` | Add a rule **above** `anyRequest().denyAll()`; record it in the README API table and the contract's **Access** row |
| `403 ACCESS_DENIED` for a staff user on a staff endpoint | The identity's roles lack the **capability** the rule requires | `GET /api/v1/auth/session` as that identity | Locally: add the capability to the role (data). Permanently: a Flyway migration, reviewed in a PR (audited workflow from Phase 8) |
| `403` although the URL rule allows the request | The method rule on the application service denied it | `@PreAuthorize` on the service method; `/api/v1/auth/session` | Grant the capability, or correct both layers together |
| A caller without the capability gets `200` from a protected use case | `@EnableMethodSecurity` missing, or the call bypasses the proxy (same class, or `new`) | `SecurityConfig`; how the method is called | Enable method security; call protected methods only from other beans (ADR-013) |
| `401` (not `403`) from a method rule | The caller is anonymous: `ExceptionTranslationFilter` uses the entry point | — | Expected |
| A `@PreAuthorize` method denies everyone | Typo in the authority string | The expression | Build it from `identity.api.Authorities` constants |
| `401`/`403` for a path that doesn't exist, instead of `404` | By design: `denyAll` hides which paths exist | — | — |
| `403 ACCESS_DENIED` on `POST`/`PUT`/`PATCH`/`DELETE`, even without logging in | `CsrfFilter`: no valid CSRF token; it runs before authentication | The HTTP method | Expected until Step 6. **Never disable CSRF to make it go away** |
| `401` with an **empty** body | The entry point is not wired on `httpBasic` or `exceptionHandling` | `SecurityConfig` | Set it on both |
| Startup fails after editing `SecurityConfig`; the last `Caused by:` mentions `anyRequest` | A rule after `anyRequest()` | Rule order | Move `anyRequest().denyAll()` back to the last line |
| `500` where `401`/`403` was expected | An MVC exception handler caught `AuthenticationException` or `AccessDeniedException` | `ApiExceptionHandler` and any catch-all | Never handle security exceptions in `@RestControllerAdvice`; re-throw them |
| Browser shows its own login pop-up | A `401` with `WWW-Authenticate: Basic …` | — | Expected while HTTP Basic is used; use curl or Postman/Bruno |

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

**Switch off:**

```powershell
Remove-Item Env:LOGGING_LEVEL_ORG_SPRINGFRAMEWORK_SECURITY
```

Restart and check that no `Invoking …` lines appear. Delete any file the output was saved to.