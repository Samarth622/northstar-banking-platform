# Learning Log 05 — Phase 1, Assignment 5: Spring Security fundamentals

| Field | Value |
|-------|-------|
| Phase | 1 — Spring Security fundamentals |
| Started | 2026-12-10 |
| Status | In progress — Step 1 of 7 complete |

> Explanations drafted with Claude. **✅ Observed** = seen on my machine, with the key output line recorded. **Expected** = standard behaviour not captured from my own run. **⏳** = not yet run or not recorded. From this phase on, a check counts only with its output line (Phase 0 review, action A3).

## Assignment 5 roadmap

| Step | What it delivers | Status |
|---|---|---|
| 1 | How a request meets Spring Security: starter added, defaults observed, filter chain printed | ✅ Done |
| 2 | Own `SecurityFilterChain`, deny by default; 401/403 as Problem Details | Not started |
| 3 | Synthetic customer and staff users, password encoder, `/api/v1/me`, staff-only endpoint | Not started |
| 4 | Method security with `@EnableMethodSecurity` and `@PreAuthorize` | Not started |
| 5 | Persistent identities: Flyway table, `UserDetailsService`, `DaoAuthenticationProvider`, disabled/locked users | Not started |
| 6 | Sessions, login/logout, CSRF, CORS, security headers | Not started |
| 7 | Secured Actuator, catch-all error handling, first security tests, G1 gate | Not started |

---

## Step 1: How a request meets Spring Security

| Field | Value |
|-------|-------|
| Branch | `feature/e01-security-starter` |
| Completed | 2026-12-19 |
| Time spent | Not recorded |

### 1.1 What I built

- `pom.xml`: `spring-boot-starter-security`, no version (managed by the Spring Boot BOM).
- ADR-000: a Spring Security row with the version from `dependency:tree`.
- No Java code: this step only observes Spring Boot's default security.
- New runbook `docs/runbooks/security-troubleshooting.md`, including how to switch on TRACE logging temporarily.
- README: temporary login for API calls, health endpoints public, link to the security runbook.

---

### 1.2 Concepts in my own words

**Authentication vs authorization**

- **Authentication** answers *who are you?* It ends with an identity or a failure.
- **Authorization** answers *may this identity do this action on this resource?* It always comes after authentication.
- Most real banking breaches are authorization failures: a properly logged-in user reads someone else's data because the server never checked ownership (blueprint 5.6).

| Status | Official name | Real meaning |
|---|---|---|
| 401 | Unauthorized | Unauthenticated — we don't know who you are |
| 403 | Forbidden | We know who you are, and the answer is no |

**Where security runs**

- Spring Security is made of **servlet filters** that run *before* `DispatcherServlet`, so before any controller.
- `DelegatingFilterProxy` is a plain servlet filter registered with Tomcat; it hands the work to the `FilterChainProxy` bean.
- `FilterChainProxy` is the entry point to all of Spring Security. It picks the **first** `SecurityFilterChain` that matches the request, runs only that chain, and clears the `SecurityContext` when the request ends.
- A `SecurityFilterChain` is an ordered list of security filters. A filter only affects the filters after it, so order matters.

**Four filters to know**

| Filter | Job |
|---|---|
| `SecurityContextHolderFilter` | Loads an existing login (e.g. from the session) |
| Authentication filters (`BasicAuthenticationFilter`, `UsernamePasswordAuthenticationFilter`) | Read credentials if the request sent any; call `AuthenticationManager` |
| `ExceptionTranslationFilter` | Turns security exceptions into responses |
| `AuthorizationFilter` | Last filter: decides whether this request may continue |

**The objects**

- `Authentication` — one caller: principal (who), credentials (erased after a successful check), authorities (what they may do), authenticated flag.
- `SecurityContext` — holds the current `Authentication`.
- `SecurityContextHolder` — where code finds it; per thread, so each request sees only its own caller. Cleared after every request so a reused thread never carries the previous customer.
- If nobody authenticates, `AnonymousAuthenticationFilter` stores an **anonymous** `Authentication`, so a decision can always be made.

**Who writes 401 and 403**

`AuthorizationFilter` does not write a response; it throws. `ExceptionTranslationFilter` catches the exception:

- caller not authenticated → `AuthenticationEntryPoint` → 401 (or a redirect to a login page for browsers);
- caller authenticated but not allowed → `AccessDeniedHandler` → 403.

Because this happens before `DispatcherServlet`, `@RestControllerAdvice` never sees these failures.

**Spring Boot's defaults**

- Auto-configuration: Spring Security on the classpath and no `SecurityFilterChain` bean of my own → Boot builds a default chain. Adding the jar can only make the app more locked, never less.
- Every endpoint requires authentication, including `/error`; with Actuator present, `/actuator/health` stays public.
- One in-memory user `user` with a random password printed at WARN level at startup, for development only. It disappears as soon as I define my own users (Step 3).
- Content negotiation: browsers are redirected to a generated login page; API clients such as curl get `401`.
- Default protections: CSRF, session fixation protection, and security headers (`X-Content-Type-Options`, `X-Frame-Options`, cache control; HSTS only over HTTPS).
- HTTP Basic sends `Base64(username:password)` on **every** request. Base64 is encoding, not encryption, so Basic is only acceptable over HTTPS.

**Seeing decisions**

- Startup: DEBUG from `DefaultSecurityFilterChain` lists the filters of each chain (`Will secure any request with …`).
- Per request: TRACE for `org.springframework.security` logs every filter invoked (`Invoking … (n/N)`) and who the caller is.
- TRACE output can contain session IDs and other sensitive details, so it is switched on only locally and temporarily through an environment variable, and never committed.

---

### 1.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 1.2 | `dependency:tree` for `org.springframework.security` | `spring-security-core`, `-config`, `-web`, all the same 7.x version | ⏳ Not recorded |
| 1.2 | Startup log | WARN `Using generated security password: …` and the development-only warning | ⏳ Not recorded |
| 1.2 | A: products without credentials | `401`, a `WWW-Authenticate: Basic …` header, empty body | ⏳ Not recorded |
| 1.2 | B: products with `-u user` (password typed at curl's prompt) | `200` with the JSON product list | ⏳ Not recorded |
| 1.2 | C: wrong password for `user` vs unknown user `nobody` | Both `401`, identical — no way to tell which user exists | ⏳ Not recorded |
| 1.2 | D: `/actuator/health` and `/readiness` without credentials | `200` and, in `local`, the full `components` details, visible to anonymous callers | ⏳ Not recorded |
| 1.2 | E: `/products/NOPE` without / with credentials | Without: `401`, empty body (the controller never runs). With: `404` Problem Details | ⏳ Not recorded |
| 1.2 | F: browser | Redirect to a generated `/login` page; JSON after login; `/logout` shows a confirmation page with a button (logout is a POST) | ⏳ Not recorded |
| 1.2 | G: headers vs Step 5.3 | New: `Cache-Control: no-cache, no-store, max-age=0, must-revalidate`, `Pragma`, `Expires: 0`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `X-XSS-Protection: 0`. No HSTS over plain HTTP | ⏳ Not recorded |
| 1.2 | H: `mvnw verify` | `BUILD SUCCESS` — `contextLoads` makes no HTTP calls | ⏳ Not recorded |
| 1.3 | Startup with TRACE: `Will secure any request with` | One chain; about 15–16 filters, from `DisableEncodeUrlFilter` to `AuthorizationFilter` | ⏳ Not recorded |
| 1.3 | Anonymous request | Anonymous token set; denied at the last filter; entry point used → `401` | ⏳ Not recorded |
| 1.3 | Authenticated request | `UsernamePasswordAuthenticationToken` set with `Credentials=[PROTECTED]`; the default `user` has **no** authorities, yet passes because the rule is only "authenticated" | ⏳ Not recorded |
| 1.3 | TRACE switched off again | No `Invoking …` lines after restart; trace file deleted | ⏳ Not recorded |

---

### 1.4 Answers to the thinking questions

**Asha (customer) calls the staff endpoint — 401 or 403?** 403. She is authenticated, so `AuthorizationFilter` throws `AccessDeniedException`; `ExceptionTranslationFilter` calls the `AccessDeniedHandler`, which writes the 403.

**Will `ApiExceptionHandler` format a security 401/403?** No. Security rejects the request in a filter, before `DispatcherServlet`; `@RestControllerAdvice` only handles exceptions inside Spring MVC. Problem Details for 401/403 need an own `AuthenticationEntryPoint` and `AccessDeniedHandler` (Step 2).

**Catch-all chain checked before an `/actuator/**` chain?** The catch-all matches every request first, so the actuator chain never runs. Specific chains must be ordered first (`@Order` plus `securityMatcher`).

**Why may Boot print a password in the log?** It exists only because no user is configured, is random per start, is marked development-only, and disappears as soon as real users are defined. In production, logs are shipped, stored and read by many people, so a secret there counts as leaked.

**Why do a wrong password and an unknown user get the same response?** Different responses would let an attacker discover which usernames exist (account enumeration) and then target them. Blueprint 5.2: fail safely; never disclose whether a username exists or why a password was wrong.

---

### 1.5 Decisions

- **TRACE logging is never committed.** It is switched on with an environment variable for one session and switched off afterwards (runbook).
- **Credentials are never typed on the command line.** `curl.exe -u user` makes curl prompt for the password, which keeps it out of PowerShell's history.
- **Spring Security's version comes only from the Spring Boot BOM** and is recorded in ADR-000.

---

### 1.6 Open questions (carried into later steps)

- Security's 401 has an empty body, unlike the Problem Details from my controllers. (Step 2.)
- Form login and HTTP Basic are both on by default; which does a REST API actually need? (Steps 2 and 6.)
- Health details are visible to anonymous callers in `local`. (Step 7, ADR-010.)
- The generated `user` has no authorities; real users need customer and staff authorities. (Step 3.)

---

### 1.7 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] Authentication vs authorization, with a bank example
- [ ] The real meaning of 401 and 403
- [ ] Why security runs before the controller, and what that means for `@RestControllerAdvice`
- [ ] `DelegatingFilterProxy` → `FilterChainProxy` → `SecurityFilterChain`, and "first match wins"
- [ ] `Authentication`, `SecurityContext` and `SecurityContextHolder`, and why the holder is cleared after each request
- [ ] What the anonymous `Authentication` is for
- [ ] `AuthenticationEntryPoint` vs `AccessDeniedHandler`
- [ ] What Spring Boot configures when the starter is added, and what makes it back off
- [ ] Why a wrong password and an unknown user must look the same
- [ ] Why TRACE security logging stays local and temporary