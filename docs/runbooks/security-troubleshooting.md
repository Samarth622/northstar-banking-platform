# Runbook: security problems (401, 403, login)

**Applies to:** local development. **Current state:** own deny-by-default chain (ADR-011), HTTP Basic, and Spring Boot's temporary user `user`, whose password is printed at startup.

All `401`/`403` responses are Problem Details: `401` has `"code":"AUTHENTICATION_REQUIRED"`, `403` has `"code":"ACCESS_DENIED"`.

## Diagnosis table

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| `401 AUTHENTICATION_REQUIRED` on `/api/v1/auth/session` | No credentials, or wrong ones | Did the request include `-u user`? | `curl.exe -i -u user <url>`, type the password at the prompt |
| `401` with the right user after a restart | The password changes on every start | The `Using generated security password` line from **this** run | Use the new password |
| `401`/`403` on an endpoint you just added | No rule for it: it falls through to `denyAll` (ADR-011) | `SecurityConfig` | Add a rule **above** `anyRequest().denyAll()`, and update ADR-011's table |
| `401`/`403` for a path that doesn't exist, instead of `404` | By design: `denyAll` hides which paths exist | — | — |
| `403 ACCESS_DENIED` on `POST`/`PUT`/`PATCH`/`DELETE`, even without logging in | `CsrfFilter`: no valid CSRF token. It runs before authentication | The HTTP method | Expected until Step 6. **Never disable CSRF to make it go away** |
| `403 ACCESS_DENIED` on a `GET` while logged in | Authenticated, but the rule denies it | TRACE log: which rule matched | Check the rule order in `SecurityConfig` |
| `401` with an **empty** body | The entry point is not wired: `httpBasic` without it (wrong password), or missing in `exceptionHandling` | `SecurityConfig` | Set the entry point on `httpBasic` **and** `exceptionHandling` |
| Startup fails after editing `SecurityConfig`; the last `Caused by:` mentions `anyRequest` | A rule was placed after `anyRequest()` | Rule order | Move `anyRequest().denyAll()` back to the last line |
| `500` where `401`/`403` was expected | An MVC exception handler caught `AuthenticationException` or `AccessDeniedException` | `ApiExceptionHandler` and any catch-all handler | Never handle security exceptions in `@RestControllerAdvice`; re-throw them |
| Browser shows its own login pop-up | A `401` with `WWW-Authenticate: Basic …` | — | Expected while HTTP Basic is used; use curl or Postman/Bruno |
| No `Using generated security password` line at startup | Own users are configured (expected from Step 3), or logging for `org.springframework.boot.security.autoconfigure` is set above WARN | Logging configuration | Keep that category at WARN or lower |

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