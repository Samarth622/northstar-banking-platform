# Runbook: security problems (401, 403, login)

**Applies to:** local development. **Current state:** Spring Boot's default security (Phase 1, Step 1) with one temporary user, `user`, whose password is printed at startup.

## Diagnosis table

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| `401` with an empty body on `/api/v1/...` | No credentials, or wrong ones | Did the request include `-u user`? | `curl.exe -i -u user <url>` and type the password at the prompt |
| `401` with the right user after a restart | The password changes on every start | The `Using generated security password` line from **this** run | Use the new password |
| Browser shows a login page | Default form login for browser requests | — | Log in with `user` and the generated password, or use curl |
| No `Using generated security password` line at startup | Own users are configured (expected from Step 3), or logging for `org.springframework.boot.security.autoconfigure` is set above WARN | Logging configuration | Keep that category at WARN or lower |
| `401` without credentials but `404` Problem Details with them | Normal: security runs before the controller, so an anonymous caller learns nothing about what exists | — | — |
| `403` | Authenticated but not allowed (rules from Step 2), or a missing CSRF token on a state-changing browser request (Step 6) | TRACE log: which filter denied, and which `Authentication` was set | Depends on the rule |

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