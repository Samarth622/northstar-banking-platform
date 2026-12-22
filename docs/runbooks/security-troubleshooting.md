# Runbook: security problems (401, 403, login)

**Applies to:** local development. **Current state:** own deny-by-default chain (ADR-011), HTTP Basic, and two synthetic identities, `asha.customer` and `ravi.operations` (ADR-012), whose passwords are the `NORTHSTAR_DEMO_*` values in `.env`.

All `401`/`403` responses are Problem Details: `401` has `"code":"AUTHENTICATION_REQUIRED"`, `403` has `"code":"ACCESS_DENIED"`.

## Diagnosis table

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| `401` for every login | Wrong username: Spring Boot's `user` no longer exists | Which username was sent? | Use `asha.customer` or `ravi.operations` |
| `401` for a synthetic user with the expected password | The typed value differs from `.env` (extra space), or `.env` changed after startup | `Select-String -Path .env -Pattern NORTHSTAR_DEMO` | Copy without spaces; restart after editing `.env` |
| Startup fails: `Could not resolve placeholder 'NORTHSTAR_DEMO_…'` | Variable missing from `.env`, or the profile file doesn't import `.env` | `.env`; `spring.config.import` in `application-local.yml` / `application-test.yml` | Add the variable (README, Getting started) |
| Startup fails: `northstar.identity.demo-users.…` `size must be between 12 and …` | `change-me` or another short value | `.env` | Generate a random value. The failure report prints the rejected value |
| `Using generated security password` appears again | No `UserDetailsService` bean: `DemoIdentityConfig` removed or outside `com.northstar.bank` | Package of `DemoIdentityConfig` | Restore it — Boot's generated user must never come back |
| `401`/`403` on an endpoint you just added | No rule for it: it falls through to `denyAll` (ADR-011) | `SecurityConfig` | Add a rule **above** `anyRequest().denyAll()`; record it in the README API table and the contract's **Access** row |
| `403 ACCESS_DENIED` for a staff user on a staff endpoint | The user lacks the **capability** the rule requires — rules check capabilities, not roles | `GET /api/v1/auth/session` as that user: is the capability listed? | Grant the capability in `DemoIdentityConfig` (until Step 5) |
| `401`/`403` for a path that doesn't exist, instead of `404` | By design: `denyAll` hides which paths exist | — | — |
| `403 ACCESS_DENIED` on `POST`/`PUT`/`PATCH`/`DELETE`, even without logging in | `CsrfFilter`: no valid CSRF token. It runs before authentication | The HTTP method | Expected until Step 6. **Never disable CSRF to make it go away** |
| `401` with an **empty** body | The entry point is not wired: `httpBasic` without it, or missing in `exceptionHandling` | `SecurityConfig` | Set the entry point on `httpBasic` **and** `exceptionHandling` |
| Startup fails after editing `SecurityConfig`; the last `Caused by:` mentions `anyRequest` | A rule was placed after `anyRequest()` | Rule order | Move `anyRequest().denyAll()` back to the last line |
| `500` where `401`/`403` was expected | An MVC exception handler caught `AuthenticationException` or `AccessDeniedException` | `ApiExceptionHandler` and any catch-all handler | Never handle security exceptions in `@RestControllerAdvice`; re-throw them |
| Browser shows its own login pop-up | A `401` with `WWW-Authenticate: Basic …` | — | Expected while HTTP Basic is used; use curl or Postman/Bruno |
| A caller without the capability gets `200` from a protected use case | `@EnableMethodSecurity` missing, or the call does not go through the Spring proxy (called from inside the same class, or on an object created with `new`) | `SecurityConfig`; how the method is called | Enable method security; call protected methods only from other beans (ADR-013) |
| `403` although the URL rule allows the request | The method rule on the application service denied it — defence in depth working | `@PreAuthorize` on the service method; `/api/v1/auth/session` for the caller's authorities | Grant the capability, or correct the rule if the decision changed (both layers together) |
| `401` (not `403`) from a method rule | The caller is anonymous: `ExceptionTranslationFilter` uses the entry point | — | Expected |
| A `@PreAuthorize` method denies everyone, even users who should pass | Typo in the authority string | The expression | Build it from `identity.api.Authorities` constants, never a literal |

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