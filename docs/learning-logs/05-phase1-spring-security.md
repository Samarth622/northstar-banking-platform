# Learning Log 05 — Phase 1, Assignment 5: Spring Security fundamentals

| Field | Value |
|-------|-------|
| Phase | 1 — Spring Security fundamentals |
| Started | 2026-12-10 |
| Status | Complete - G1 gate: conditional pass ([review](../phase-reviews//phase-1-review.md)) |

> Explanations drafted with Claude. **✅ Observed** = seen on my machine, with the key output line recorded. **Expected** = standard behaviour not captured from my own run. **⏳** = not yet run or not recorded. From this phase on, a check counts only with its output line (Phase 0 review, action A3).

## Assignment 5 roadmap

| Step | What it delivers | Status |
|---|---|---|
| 1 | How a request meets Spring Security: starter added, defaults observed, filter chain printed | ✅ Done |
| 2 | Own `SecurityFilterChain`, deny by default; `GET /api/v1/auth/session`; 401/403 as Problem Details | ✅ Done |
| 3 | Synthetic customer and staff identities, password encoder, staff-only product catalogue endpoint | ✅ Done |
| 4 | Method security: `@EnableMethodSecurity`; every application-service method declares its access | ✅ Done |
| 5 | Persistent identities: identity tables, own `UserDetailsService`, seeding, disabled/locked identities | ✅ Done |
| 6 | Sessions login and logout, CSRF tokens, cookie flags, security headers, CORS check | ✅ Done |
| 7 | Health details for staff, catch-all error handler, automated security tests | ✅ Done |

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
| 1.3 | Authenticated request | `UsernamePasswordAuthenticationToken` set with `Credentials=[PROTECTED]`; the default `user` has no roles, only `FACTOR_PASSWORD`, which Spring Security 7 adds to every pssword login; it passes because the rule is only "authenticated" | ⏳ Not recorded |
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

---

## Step 2: Own security chain, deny by default

| Field | Value |
|-------|-------|
| Branch | `feature/e01-deny-by-default-chain` |
| Completed | 2026-12-21 |
| Time spent | Not recorded |

### 2.1 What I built

- **Design first (own commit, before any code):** ADR-011 (security baseline), contract `docs/api/auth-session-v1.md`, error-code list `docs/api/error-codes.md`, products contract now says public `GET` only.
- `config/SecurityConfig` — the only `SecurityFilterChain`:

| # | Matches | Rule |
|---|---|---|
| 1 | `ERROR` dispatches | `permitAll` |
| 2 | `GET /actuator/health`, `/actuator/health/**` | `permitAll` |
| 3 | `GET /api/v1/products`, `/api/v1/products/*` | `permitAll` |
| 4 | `GET /api/v1/auth/session` | `authenticated` |
| 5 | anything else | `denyAll` |

- HTTP Basic (temporary, until Step 6); no form login; CSRF left on.
- `identity` module started: `SessionSummary`, `CurrentSessionService` (application); `SessionResponse`, `SessionController` (api).
- `shared/error`: `ApiProblems` (all codes and texts in one place), `ProblemDetailResponseWriter`; `ApiExceptionHandler` now uses `ApiProblems`.
- `config`: `ProblemDetailsAuthenticationEntryPoint` (every 401), `ProblemDetailsAccessDeniedHandler` (every 403).
- Security runbook, error-code statuses and README updated.

---

### 2.2 Concepts in my own words

**How rules are read**

- `authorizeHttpRequests` is a list of "matcher → rule" lines, checked top to bottom; the **first match decides**. Specific rules first, `anyRequest()` last — Spring Security refuses to start if a rule comes after `anyRequest()`, because it could never be reached.
- Matchers select by path, HTTP method or dispatcher type. In paths, `*` is exactly one segment, `**` any number.
- Rules: `permitAll` (anyone), `authenticated` (any logged-in identity), `hasAuthority("x")` (logged in and holding `x`), `denyAll` (nobody).
- `permitAll` does not switch security off: all filters still run, the caller still gets an anonymous `Authentication`, and CSRF still applies.
- Authorization runs on every dispatch, including Tomcat's error dispatch. Without rule 1, a real `500` could reach the client as a misleading `401`.

**Fail closed**

- With `authenticated()` as the catch-all, a forgotten rule opens a new endpoint to every logged-in user — including customers on staff endpoints. With `denyAll()`, a forgotten rule makes the endpoint unreachable, which the first test exposes.
- Unknown paths answer `401`/`403`, never `404`: nobody can map which endpoints exist.

**The chain bean**

- Defining my own `SecurityFilterChain` makes Spring Boot's default chain back off, Actuator security included. Boot's generated user stays: it comes from a different auto-configuration (`UserDetailsService`), which backs off only when I define users (Step 3).
- `HttpSecurity` is a builder that comes with defaults: CSRF, headers, session management, anonymous authentication, logout, exception translation. The lambda DSL is the only style in Spring Security 7 (no `.and()`).
- No `@EnableWebSecurity` needed with Spring Boot. `@Configuration(proxyBeanMethods = false)`: no proxy, because no `@Bean` method calls another.

**CSRF runs early**

- `CsrfFilter` sits before the authentication filters. A `POST` without a CSRF token gets `403` before anyone checks who is calling — even an anonymous caller hitting a `denyAll` path. Never "fix" this by disabling CSRF (Step 6).

**Finding the current caller**

| Way | Where |
|---|---|
| `SecurityContextHolder.getContext().getAuthentication()` | Any layer, on the request thread |
| Controller parameter `Authentication` | Controllers only |
| `@AuthenticationPrincipal` | Controllers only; the principal object |

- I read it in the application layer (blueprint 5.5), so later ownership checks can use the caller inside use cases.
- It works without passing parameters because the whole request runs on one thread and the context is thread-local. Code on another thread (`@Async`, own executors) sees an empty context unless it is passed on deliberately (e.g. `DelegatingSecurityContextExecutor`).
- `AuthenticationTrustResolver.isAuthenticated(...)` is false for `null`, for anonymous callers and for unauthenticated tokens. A `!= null` check would wrongly accept anonymous callers.
- **Defence in depth** (blueprint 5.2): the service re-checks authentication, so a wrong URL rule still cannot expose the endpoint.
- **Spring Security 7 adds `FACTOR_PASSWORD`** to every password login (the basis for multi-factor authentication). It describes *how* the caller logged in, not *what* they may do, so `/auth/session` filters `FACTOR_*` authorities out of `authorities`.

**Formatting security errors**

| Who | Formats |
|---|---|
| `ApiExceptionHandler` | Errors thrown inside Spring MVC — never security exceptions |
| `ProblemDetailsAuthenticationEntryPoint` | Every `401` |
| `ProblemDetailsAccessDeniedHandler` | Every `403`, including a missing CSRF token |

- Most security failures happen in filters, before Spring MVC, so `@RestControllerAdvice` never sees them.
- For security exceptions thrown inside MVC, only `ExceptionTranslationFilter` knows whether the caller is anonymous (`401`) or authenticated (`403`). An MVC handler would always answer `403`.
- Exceptions travel back up through the filters: every filter wraps the rest of the chain, so an exception from my service reaches `ExceptionTranslationFilter`'s `try/catch`.
- `BasicAuthenticationFilter` answers wrong credentials itself, using its own entry point — so the entry point is set on `httpBasic` **and** on `exceptionHandling`.
- Filters must write the response bytes themselves: `ProblemDetailResponseWriter` produces the same JSON shape as Spring MVC with Boot's Jackson 3 `JsonMapper`.
- Clients never see Spring's exception messages ("Bad credentials" etc.); only the fixed texts from `ApiProblems`.

---

### 2.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 2.2 | Health and readiness, anonymous | `200` | ⏳ Not recorded |
| 2.2 | `/actuator`, anonymous | `401` | ⏳ Not recorded |
| 2.2 | Products list, anonymous | `200` + JSON | ⏳ Not recorded |
| 2.2 | `/products/NOPE`, anonymous | `404` Problem Details (Step 1: `401`) | ⏳ Not recorded |
| 2.2 | `/auth/session` before the endpoint existed | Anonymous `401`; `user` `404` — the rule let the user through | ⏳ Not recorded |
| 2.2 | `/api/v1/unknown` | Anonymous `401`; `user` `403`; never `404` | ⏳ Not recorded |
| 2.2 | `POST /api/v1/products`, anonymous | `403` — CSRF filter, before authentication | ⏳ Not recorded |
| 2.2 | `anyRequest().denyAll()` moved to the top | Startup fails | ⏳ Not recorded |
| 2.2 | Startup log | `Using generated security password` still printed | ⏳ Not recorded |
| 2.3 | `/auth/session` as `user` | `200`, `{"username":"user","authorities":[]}` | ⏳ Not recorded |
| 2.3 | Anonymous / wrong password | `401`, identical | ⏳ Not recorded |
| 2.3 | Factor filter removed | `"authorities":["FACTOR_PASSWORD"]` | ⏳ Not recorded |
| 2.3 | Rule 4 set to `permitAll`, anonymous | Still `401` — the service check stops it | ⏳ Not recorded |
| 2.4 | Anonymous / wrong password on `/auth/session` | Identical `401`, `application/problem+json`, `WWW-Authenticate: Basic realm="northstar"`, `AUTHENTICATION_REQUIRED` | ⏳ Not recorded |
| 2.4 | `httpBasic` without the entry point | Wrong password: empty `401` again | ⏳ Not recorded |
| 2.4 | `/api/v1/unknown` | `user`: `403 ACCESS_DENIED`; anonymous: `401 AUTHENTICATION_REQUIRED` | ⏳ Not recorded |
| 2.4 | `POST /api/v1/products`, anonymous | `403 ACCESS_DENIED` Problem Details | ⏳ Not recorded |
| 2.4 | `/products/NOPE` | `404 RESOURCE_NOT_AVAILABLE`, unchanged | ⏳ Not recorded |
| 2.4 | Rule 4 set to `permitAll`, anonymous | `401` Problem Details from the service's exception | ⏳ Not recorded |
| 2.2–2.4 | `mvnw verify` after each mini-step | `BUILD SUCCESS` | ⏳ Not recorded |

---

### 2.4 Answers to the thinking questions

**`anyRequest().denyAll()` written first?** Startup fails: a rule after `anyRequest()` could never be reached, so Spring Security rejects the configuration.

**Anonymous `POST /api/v1/products`; `user` `DELETE /api/v1/products/…`?** Both `403` — and not because of `denyAll`: `CsrfFilter` rejects the missing token before authentication. To see `denyAll` itself, use an unknown `GET` path: anonymous `401`, `user` `403`.

**Why `GET /api/v1/products` and not just the path?** A path-only rule would make `POST`, `PUT` and `DELETE` on those paths public too. Method + path opens exactly what the contract promises.

**Still `Using generated security password` with my own chain?** Yes. My chain replaced Boot's *rules*; the default *user* comes from a separate auto-configuration that backs off only when I define users.

**Who turned the service's exception into a `401`?** `ExceptionTranslationFilter`. No MVC resolver handled the exception, `DispatcherServlet` re-threw it, and it travelled back up through the filters to the filter's `try/catch`, which found the `AuthenticationException` in the cause chain and called the entry point.

**The service on another thread (`@Async`)?** That thread has an empty `SecurityContext`, so the service rejects the call: a logged-in user gets an authentication error. Fail closed, but a bug; fixed by propagating the context deliberately.

**Is "You do not have permission…" right for a missing CSRF token?** Not really: the caller may be allowed; the request is missing a token. Better: a separate code (for example `CSRF_TOKEN_INVALID`), chosen in the access-denied handler when the exception is a `CsrfException`. Decided in Step 6.

**A catch-all `@ExceptionHandler(Exception.class)` and `@PreAuthorize`?** It would catch the `AccessDeniedException` inside MVC and answer `500 INTERNAL_ERROR` — hiding a denial as a server fault, and never giving an anonymous caller `401`. The catch-all must re-throw `AuthenticationException` and `AccessDeniedException` so they reach `ExceptionTranslationFilter`, with a test proving it (Step 7).

---

### 2.5 Decisions

- All in ADR-011: deny by default with explicit rules; products public, read-only; HTTP Basic temporary, no form login; CSRF on; `ERROR` dispatches permitted; `401`/`403` as Problem Details.
- Security errors are formatted by security components, MVC errors by `ApiExceptionHandler`; the content of every error is defined once, in `ApiProblems`.
- `FACTOR_*` authorities are not exposed by `/auth/session`.
- Application services re-check authentication instead of trusting the URL rule alone.

---

### 2.6 Mistakes and corrections

1. **Wrong expectation in 1.3 (from Claude):** "the default `user` has no authorities". Spring Security 7 adds `FACTOR_PASSWORD` to every password login. Lesson: a new major version changes defaults; check that version's documentation, not memory.
2. **Experiments still not recorded** (Phase 0 action A3 remains open). Every row above is an expected result, not evidence from my machine.

---

### 2.7 Open questions

- A dedicated code for CSRF failures? (Step 6.)
- HTTP Basic → session login, CSRF tokens for real clients. (Step 6.)
- Catch-all `INTERNAL_ERROR` handler that re-throws security exceptions. (Step 7.)
- Health details still visible to anonymous callers in `local`. (Step 7.)
- Security context propagation for asynchronous work. (When the first async use case appears.)

---

### 2.8 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] How rules are evaluated, and why `anyRequest()` must be last
- [ ] `permitAll` vs `authenticated` vs `hasAuthority` vs `denyAll`
- [ ] Why `permitAll` does not switch security off
- [ ] Why `ERROR` dispatches are permitted
- [ ] Fail open vs fail closed, and why the catch-all is `denyAll`
- [ ] Why an unknown path answers `401`/`403` instead of `404`
- [ ] Why an anonymous `POST` gets `403`
- [ ] What backs off when I define a `SecurityFilterChain`, and what doesn't
- [ ] Three ways to find the current caller, and why the application layer re-checks
- [ ] Why `SecurityContextHolder` works in a service, and why it fails on another thread
- [ ] What `FACTOR_PASSWORD` is and why it is not in `authorities`
- [ ] Why security errors are not formatted in `@RestControllerAdvice`
- [ ] Why the entry point is set on `httpBasic` and on `exceptionHandling`
- [ ] How an exception from a service reaches `ExceptionTranslationFilter`

---

## Step 3: Users, passwords and authorities

| Field | Value |
|-------|-------|
| Branch | `feature/e01-synthetic-users` |
| Completed | 2026-12-21 |
| Time spent | Not recorded |

### 3.1 What I built

- `identity.api.Authorities` — role and capability names as constants.
- `identity.infrastructure.DemoUserProperties` — the two synthetic passwords from `.env`, validated, `toString()` redacted.
- `identity.infrastructure.DemoIdentityConfig` — `PasswordEncoder` (delegating, bcrypt) and an in-memory `UserDetailsService` with `asha.customer` and `ravi.operations`.
- `application.yml` maps `NORTHSTAR_DEMO_*` to `northstar.identity.demo-users.*`; `.env.example` lists both with `change-me`.
- Contract `docs/api/operations-products-v1.md` (committed before the code).
- Flyway `V3`: withdrawn product `NRB_SAVINGS_CLASSIC` (reference data).
- `product` module: `ProductCatalogueEntry`, `listAllProducts()`, `OperationsProductResponse`, `OperationsProductListResponse`, `ProductOperationsController` → `GET /api/v1/operations/products`.
- `SecurityConfig` rule 5: that endpoint requires `product:catalogue:read:all`.
- ADR-012; runbook and README updated.

---

### 3.2 Concepts in my own words

**Storing passwords**

- **Encryption is reversible** with a key that lives on the same servers: steal both, get every password. Passwords that only need *checking* are never encrypted.
- **A one-way hash** is right, but not a fast one: SHA-256 runs billions of times per second on attacker hardware.
- **Salt**: random bytes per password, hashed with it and stored next to it. The same password gives a different hash for every user, so precomputed (rainbow) tables are useless.
- **Adaptive one-way functions** (bcrypt, scrypt, argon2, PBKDF2) are slow on purpose. Their work factor grows with hardware; aim for roughly one second per check on your own system. Every +1 bcrypt strength doubles the cost.
- **Who pays?** The server, on every password check. With HTTP Basic every request is a password check — a performance and denial-of-service problem. Sessions check once at login (Step 6).
- Support never sees passwords; they trigger a one-time, short-lived **reset**.

**`PasswordEncoder`**

- `encode(raw)` creates a new salted hash; `matches(raw, stored)` re-hashes the attempt with the stored salt and compares.
- `DelegatingPasswordEncoder` stores `{id}hash`, e.g. `{bcrypt}$2a$10$<22-char salt><31-char hash>`. New passwords use today's best algorithm; old ones still verify; at a successful login an old hash can be upgraded (`upgradeEncoding`), so no mass reset is ever needed.
- `{noop}` is a plain-text password with a label. Never.

**Where users come from**

- `UserDetailsService.loadUserByUsername(name)` returns `UserDetails`: username, hash, authorities and four status flags (enabled, not locked, not expired, credentials not expired).
- With one `UserDetailsService` bean and one `PasswordEncoder` bean, Spring Security builds the `DaoAuthenticationProvider` itself. Spring Boot's generated user backs off.
- `DaoAuthenticationProvider` performs a dummy password check for unknown usernames, so response **time** does not reveal which usernames exist (timing attack).
- Raw passwords are hashed once at startup; only hashes stay in memory.

**Authorities vs roles**

- An authority is a string. A role is an authority starting with `ROLE_`: `hasRole("X")` checks `ROLE_X`, `hasAuthority("x")` checks exactly `x`.
- Blueprint 5.3: capabilities `resource:action:scope`; roles are bundles of capabilities. **Rules check capabilities** — they survive role changes and grant exactly one action (least privilege).
- `.roles(...)` adds the prefix and replaces earlier authorities; `.authorities(...)` with full strings is explicit.
- `:self` (or `:own`) is a promise the URL rule cannot keep: it can check "has the authority", not "whose resource". Ownership is enforced in the application layer (Phase 3).

**Configuration safety**

- A record's generated `toString()` prints every field → override it for anything holding a secret.
- `.env` is imported as a properties file: relaxed binding (`NORTHSTAR_X_Y` → `northstar.x.y`) only applies to real environment variables, so each value is mapped explicitly in YAML.
- `@Validated` + `@Size(min = 12)` makes the app refuse to start with a placeholder. Boot's failure report prints the rejected value.

**The staff endpoint**

- Separate URL instead of `?includeInactive=true`: one URL, one access rule; the access decision must not depend on a value the client controls.
- The product module owns the endpoint; `/operations/` describes who calls it.
- Separate types per audience (`ProductSummary` public, `ProductCatalogueEntry` staff): a mapping mistake cannot leak staff-only fields to anonymous callers.
- A withdrawn product is reference data, added by a new Flyway migration. It finally proves the Assignment 4 promise: inactive and unknown products give identical `404`s.
- A new endpoint without a rule is caught by `denyAll` (`403` even for staff) — ADR-011 working as designed.

---

### 3.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 3.1 | A: same password encoded twice | Two different `{bcrypt}$2a$10$…` strings | ⏳ Not recorded |
| 3.1 | B: `matches` | `true`, `true`, `false` for a wrong password | ⏳ Not recorded |
| 3.1 | C: bcrypt strength 10 / 12 / 14 | About 4× slower per +2; around a second at 14 | ⏳ Not recorded |
| 3.1 | D: 1,000,000 SHA-256 hashes | Well under a second | ⏳ Not recorded |
| 3.1 | E: unsalted SHA-256 twice | Identical | ⏳ Not recorded |
| 3.2 | a: no `NORTHSTAR_DEMO_*` in `.env` | Startup fails: unresolved placeholder | ⏳ Not recorded |
| 3.2 | b: `change-me` | Startup fails: `size must be between 12 and …`; value printed | ⏳ Not recorded |
| 3.2 | c: random values | Starts; no `Using generated security password` | ⏳ Not recorded |
| 3.2 | d1: `-u user` | `401` — Boot's user is gone | ⏳ Not recorded |
| 3.2 | d2/d3: `/auth/session` as each identity | `200` with `ROLE_…` and the capability, sorted | ⏳ Not recorded |
| 3.2 | d4: wrong password vs unknown user | Identical `401` | ⏳ Not recorded |
| 3.2 | e: response time, unknown vs known user | Similar (dummy check) | ⏳ Not recorded |
| 3.3 | New endpoint before its rule, as staff | `403` (`denyAll`) | ⏳ Not recorded |
| 3.3 | a: startup | Flyway applies `V3` | ⏳ Not recorded |
| 3.3 | b: public list | Only `NRB_SAVINGS_BASIC` | ⏳ Not recorded |
| 3.3 | c: public `CLASSIC` vs `UNKNOWN` | Identical `404 RESOURCE_NOT_AVAILABLE` | ⏳ Not recorded |
| 3.3 | d: staff list as `ravi.operations` | `200`, both products, `CLASSIC` `"active":false` | ⏳ Not recorded |
| 3.3 | e: as `asha.customer` | `403 ACCESS_DENIED` | ⏳ Not recorded |
| 3.3 | f: anonymous | `401 AUTHENTICATION_REQUIRED` | ⏳ Not recorded |
| 3.3 | g: staff with role only, no capability | `403` | ⏳ Not recorded |
| 3.2–3.3 | `mvnw verify` | `BUILD SUCCESS` | ⏳ Not recorded |

---

### 3.4 Answers to the thinking questions

**Switching bcrypt → argon2?** Old `{bcrypt}` hashes still verify; new passwords are stored `{argon2}`; at a successful login an old hash is re-encoded. Nobody resets anything.

**Who pays for slow hashing, and why is HTTP Basic worse?** The server, on every check. Basic makes every request a check: CPU per request, falling throughput, and an easy denial-of-service. Sessions check once (Step 6).

**Encrypt passwords so support can read them?** Reversible means a stolen key (or a curious insider) reveals every password, which customers reuse elsewhere. Support triggers a reset instead.

**Role or capability for the staff endpoint?** Capability: exact, stable under role changes, least privilege.

**Where else can a password appear in plain text?** `.env`, terminal scrollback, PowerShell history if typed on a command line (not for the `Add-Content` generator, which stores the expression), IntelliJ run configurations, Boot's failure report. Never the application log.

**What does `:self` promise, and who keeps it?** Only one's own profile. The application layer, by loading data for the current caller or comparing the owner with the caller (Phase 3).

**Support agents need the full catalogue?** Only the role-to-capability mapping changes; rule and controller stay.

**Exposing withdrawn products without touching `SecurityConfig`?** Call `listAllProducts()` from a public controller or another module. URL rules protect URLs, not use cases → method security (Step 4).

---

### 3.5 Decisions

All in ADR-012: two synthetic identities in memory; passwords from `.env`, validated, hashed at startup with the delegating encoder; capabilities as constants; rules check capabilities; new staff rule.

---

### 3.6 Mistakes and corrections

1. **Runbook advice (from Claude):** "add a rule and update ADR-011's table" for every new endpoint. An ADR records a decision and is not edited for every endpoint. The living list of access rules is the README API table plus each contract's **Access** row. Runbook corrected.
2. Experiments still not recorded (action A3 open).

---

### 3.7 Open questions

- The staff use case is protected by its URL only. (Step 4.)
- `:self` ownership enforcement. (Phase 3.)
- Disabling and locking identities; upgrading old hashes at login. (Step 5.)
- Money formatting duplicated in two response types. (Phase 4, `Money` type.)

---

### 3.8 Explain-back check

- [ ] Why passwords are hashed and never encrypted
- [ ] Why SHA-256 is wrong for passwords, and what a salt defeats
- [ ] What a work factor is, who pays for it, and why HTTP Basic makes it worse
- [ ] The parts of `{bcrypt}$2a$10$…`, and how `{id}` allows changing algorithms
- [ ] `UserDetailsService`, `UserDetails` and its four flags, and who builds `DaoAuthenticationProvider`
- [ ] How unknown usernames are protected against timing attacks
- [ ] Authority vs role, and why rules check capabilities
- [ ] Why `:self` cannot be enforced by a URL rule
- [ ] Why `DemoUserProperties` overrides `toString()`
- [ ] Why `.env` values need explicit YAML mapping
- [ ] Why the staff view is a separate endpoint and a separate type

---

## Step 4: Method security

| Field | Value |
|-------|-------|
| Branch | `feature/e01-method-security` |
| Completed | 2026-12-22 |
| Time spent | Not recorded |

### 4.1 What I built

- `@EnableMethodSecurity` on `SecurityConfig`.
- `ProductCatalogService.listAllProducts()`: `@PreAuthorize` with `product:catalogue:read:all` (from the `Authorities` constant).
- `listActiveProducts()`, `findActiveProduct(...)`: `@PreAuthorize("permitAll()")`; `CurrentSessionService.currentSession()`: `@PreAuthorize("isAuthenticated()")`.
- ADR-013; runbook and README updated.

---

### 4.2 Concepts in my own words

**Two layers, two jobs**

| | URL rule | Method rule |
|---|---|---|
| Protects | A URL | A use case, from every caller |
| Runs | Filter chain, before Spring MVC | When the method is called |
| Good for | Early rejection; one list of entry points | Defence in depth; decisions using arguments (Phase 3) |

**How `@PreAuthorize` works**

- Spring wraps the bean in a proxy (like `@Transactional`). The proxy's `AuthorizationManagerBeforeMethodInterceptor` evaluates the SpEL expression against the current `Authentication`; if it passes, the real method runs.
- On denial it publishes an `AuthorizationDeniedEvent` and throws `AccessDeniedException`, which travels up through Spring MVC (ignored by `ApiExceptionHandler`) to `ExceptionTranslationFilter`: `401` for anonymous callers, `403` otherwise.
- The interceptor runs outside the transaction by default: a denied call never opens a transaction.

**Three traps**

1. **Not enabled:** Spring Boot does not turn method security on. Without `@EnableMethodSecurity`, `@PreAuthorize` silently does nothing.
2. **Self-invocation:** `this.method()` calls the object directly, not the proxy — no check. Never call a protected method from inside its own class.
3. **Opt-in per method:** an unannotated method is open to whatever reaches it. Hence: every application-service method declares its access, `permitAll()` included, so "public" is written down.

**Typo-safe expressions**

- SpEL is a string; a misspelt authority compiles and denies everyone.
- `"hasAuthority('" + Authorities.X + "')"` works because concatenated `static final String` constants are still compile-time constants.
- Alternative for many methods: meta-annotation templates (`AnnotationTemplateExpressionDefaults` + own annotation).

**Service, not controller**

- A controller is one entry point; the service is the use case behind all of them. Controllers hold no business or authorization rules (blueprint 3.5).

---

### 4.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 4.1 | a1: staff catalogue as `ravi.operations` | `200`, both products | ⏳ Not recorded |
| 4.1 | a2: as `asha.customer` | `403` — URL rule rejects first | ⏳ Not recorded |
| 4.1 | b: URL rule loosened to `authenticated()`, as `asha.customer` | `403` — the method rule stops her | ⏳ Not recorded |
| 4.1 | b: same, `@EnableMethodSecurity` removed | `200` with the withdrawn product — the annotation did nothing | ⏳ Not recorded |
| 4.1 | c: URL rule `permitAll()`, anonymous | `401` — method denial, anonymous → entry point | ⏳ Not recorded |
| 4.1 | d: self-invocation via a temporary public endpoint, anonymous | `2` — the check was bypassed | ⏳ Not recorded |
| 4.1 | e: `git diff` before commit | Only the intended annotations | ⏳ Not recorded |
| 4.2 | Public products anonymous; session as `asha.customer`; session anonymous | `200`; `200`; `401` | ⏳ Not recorded |
| 4.1–4.2 | `mvnw verify` | `BUILD SUCCESS` | ⏳ Not recorded |

---

### 4.4 Answers to the thinking questions

**Make sure no staff use case is left unannotated?** Annotate every application-service method, `permitAll()` included, and let an architecture test fail the build for any method without one (Phase 2).

**Why on the service, not the controller?** The controller is one door; the service is what every door leads to — other controllers, modules and jobs call it directly.

**Experiment d in a real bank?** "List a customer's accounts" reached without its check exposes another customer's accounts and balances: Broken Object Level Authorization, OWASP API Security risk number one.

---

### 4.5 Decisions

All in ADR-013: URL rules and method rules together; every application-service method declares its access; constants for authority names; no annotations on controllers; no self-invocation of protected methods.

---

### 4.6 Mistakes and corrections

None new in this step. Experiments still not recorded (action A3 open).

---

### 4.7 Open questions

- Architecture test for unannotated application-service methods. (Phase 2.)
- Ownership checks using method arguments; `@PostAuthorize` with `@Transactional` ordering. (Phase 3.)
- Meta-annotation templates once there are many protected methods.

---

### 4.8 Explain-back check

- [ ] What URL rules and method rules each protect, and why we keep both
- [ ] The path of a call through the proxy to `@PreAuthorize` and back to `ExceptionTranslationFilter`
- [ ] Why `@PreAuthorize` without `@EnableMethodSecurity` is dangerous
- [ ] Why `this.listAllProducts()` skips the check, and the fix
- [ ] Why every method gets an annotation, `permitAll()` included
- [ ] Why a method-level denial gives an anonymous caller `401`
- [ ] How constant concatenation keeps SpEL typo-safe
- [ ] Why the security check runs outside the transaction

---

## Step 5: Persistent identities

| Field | Value |
|-------|-------|
| Branch | `feature/e01-persistent-identities` |
| Completed | 2026-12-23 |
| Time spent | Not recorded |

### 5.1 What I built

- ADR-014 (committed first); ADR-012 marked superseded in part.
- Flyway `V4`: `identity_users`, `identity_roles`, `identity_role_capabilities`, `identity_user_roles`, all constraints named, index on `identity_user_roles.role_code`.
- Flyway `V5`: roles `CUSTOMER`, `OPERATIONS_MAKER` and their capabilities (reference data).
- `identity.infrastructure`: `IdentityRoleEntity` (`@Immutable`), `IdentityUserEntity`, `IdentityUserRepository` (`@EntityGraph`), `IdentityRoleRepository`, `DatabaseUserDetailsService`, `PasswordEncoderConfig`, `IdentitySeedProperties`, `SyntheticIdentitySeeder`.
- Removed: `DemoIdentityConfig`, `DemoUserProperties`, the `demo-users` mapping in `application.yml`.
- Seeding switched on only in `application-local.yml` and `application-test.yml`.
- Runbook and README updated.

---

### 5.2 Concepts in my own words

**The model**

- Roles are **data** that bundle capabilities. Authorities at login: `ROLE_<code>` per role plus all capabilities of those roles. Granting a capability to a role is one row — no code, no deploy.
- Spring Security's `JdbcUserDetailsManager` schema was rejected: per-user authorities, no roles, its own naming, outside JPA validation.

**The database protects itself**

- `CHECK` constraints stop *every* writer (future code, scripts, manual fixes), not only the application: `{id}` prefix required, `{noop}` refused, lowercase usernames.
- Identities are disabled, never deleted: history (transfers, approvals, audit) must keep pointing at the person who acted, and a reused username must never inherit someone else's history.
- PostgreSQL does not index foreign keys automatically. A composite index serves its first column; `role_code` in `identity_user_roles` needs its own index (searches by role, foreign-key checks).

**Reference data vs seeded data**

- Roles and capabilities: identical everywhere, no secrets → Flyway.
- Identities: carry passwords and must never exist in production as demo users → seeded at startup, only when `northstar.identity.seed.enabled=true`.
- The seeder is idempotent: creates missing identities, re-hashes a changed `.env` password, **never** changes `enabled`/`locked` — automation must not undo a security decision.
- It validates passwords itself and names the property, never the value (Boot's validation report would print it).

**Status flags**

- `enabled = false` → `isEnabled()` false; `locked = true` → `isAccountNonLocked()` false. `DaoAuthenticationProvider` checks them before the password.
- Disabled, locked, unknown user and wrong password all give the same `401`. The reason appears only in my own TRACE log.
- Under HTTP Basic, `loadUserByUsername` runs on every request (a query with joins plus a bcrypt check): a change takes effect immediately, at a high cost per request.

**JPA**

- `@ElementCollection` maps plain values (capabilities) in their own table; `@ManyToMany` + `@JoinTable` maps the user–role link; the user side owns it.
- `Set`, not `List`: fetching two `List` collections at once fails with `MultipleBagFetchException`.
- `@EntityGraph` loads user, roles and capabilities in **one** query — no N+1.
- The entity is mapped to Spring Security's `User` inside the transaction. Without the entity graph *and* the transaction, lazy `roles` fail with `LazyInitializationException` (`open-in-view` is off) and every login returns `401`.
- `created_at` is `insertable = false` so the database default fills it; `username` is `updatable = false`.
- No `toString()` on the entity: a generated one would print the password hash.
- **Dirty checking:** a managed entity changed inside a transaction is written at commit, without `save`.
- `@Transactional` on `ApplicationRunner.run()` works because Spring calls it through the proxy.
- `UsernameNotFoundException` is turned into `BadCredentialsException`, and a dummy hash check keeps the timing similar.

**Layers**

- `DatabaseUserDetailsService` is an adapter between a framework interface and persistence: `identity.infrastructure`, not `application`.

**Data changes in psql**

- Schema changes only through Flyway. Deliberate, reverted **data** changes to local synthetic identities are allowed for experiments; they must be committed, because the application only sees committed data.

---

### 5.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 5.1 | Flyway on startup | `V4` and `V5` applied | ⏳ Not recorded |
| 5.1 | `\di identity_*` | 6 indexes: 4 primary keys, `uq_identity_users_username`, `ix_identity_user_roles_role_code` | ⏳ Not recorded |
| 5.1 | Uppercase username / raw hash / `{noop}` / unknown role / bad capability | `ck_…username_format` / `ck_…password_hash_encoded` / `ck_…password_hash_not_plain` / `fk_identity_user_roles_role` / `ck_identity_role_capabilities_format` | ⏳ Not recorded |
| 5.2 | Start with the new entities | Starts; no generated password | ⏳ Not recorded |
| 5.2 | `@Column(name = "password")` | Schema validation: missing column | ⏳ Not recorded |
| 5.2 | Login before seeding | `401` | ⏳ Not recorded |
| 5.2 | SQL for one login | One `select` joining three tables; username as `?` | ⏳ Not recorded |
| 5.3 | First start / restart | `Seeded synthetic identity …` twice / nothing | ⏳ Not recorded |
| 5.3 | Logins and staff catalogue | As in Step 3, from the database | ⏳ Not recorded |
| 5.3 | Stored hashes | Prefix `{bcrypt}$2a$10$` | ⏳ Not recorded |
| 5.3 | `enabled = FALSE`, correct password | `401` without restart; `200` after re-enabling | ⏳ Not recorded |
| 5.3 | `locked = TRUE`, correct password | `401`; `200` after unlocking | ⏳ Not recorded |
| 5.3 | Staff capability added to `CUSTOMER` | `asha.customer` gets `200` on the staff catalogue; `403` after removal | ⏳ Not recorded |
| 5.3 | New `.env` password | `Updated the password hash …`, `update` without `save`; old `401`, new `200` | ⏳ Not recorded |
| 5.3 | `short` password | Startup fails, property named, value not printed | ⏳ Not recorded |
| 5.1–5.3 | `mvnw verify` | `BUILD SUCCESS` | ⏳ Not recorded |

---

### 5.4 Answers to the thinking questions

**Why `CHECK` constraints when the app never writes bad values?** The app is one writer among many (future code, scripts, manual fixes); one bad row is a usable plain-text password.

**Roles in a migration, identities not?** Roles: the permission model, identical everywhere, no secrets. Identities: passwords, and environment-specific.

**Disable instead of delete?** History must keep pointing at the person who acted; a reused username must not inherit it.

**Why the extra `role_code` index?** A composite index serves its first column only; searches by role and foreign-key checks need `role_code` indexed. In `identity_role_capabilities` it is already first in the primary key.

**Who hid "unknown user"?** `DaoAuthenticationProvider`: converts it to bad credentials and runs a dummy hash check against timing attacks.

**No `@EntityGraph`, no `@Transactional`?** `LazyInitializationException` on `getRoles()`; every login `401`, with a stack trace.

**Why `infrastructure`?** It adapts a framework interface to persistence; no use case, no business rule.

**Why no restart after disabling?** Basic runs `loadUserByUsername` on every request: immediate effect, high cost per request. Sessions (Step 6) check once — and raise the question of existing sessions.

**Why reset passwords but not status?** `.env` owns synthetic passwords; status is a security decision automation must never undo.

**One `INSERT` grants a staff capability?** Strength: permissions are data. Danger: invisible privilege escalation. Phase 8: maker-checker approval and audit for role changes.

---

### 5.5 Decisions

All in ADR-014: four identity tables; roles bundle capabilities; constraints in the database; roles as Flyway reference data; identities seeded only in `local`/`test`, idempotently, never touching status; disabled and locked identities cannot authenticate.

---

### 5.6 Mistakes and corrections

None new in this step. Experiments still not recorded (action A3 open).

---

### 5.7 Open questions

- What happens to existing sessions when an identity is disabled? (Step 6.)
- Automatic lockout after repeated failed logins. (Phase 10.)
- Maker-checker and audit for identity and role changes. (Phase 8.)
- Hash upgrade at login (`UserDetailsPasswordService`). (Phase 10.)
- Customer self-registration creates identities. (Phase 3.)
- Tests seed into the shared Docker database. (Testcontainers, Phase 2.)

---

### 5.8 Explain-back check

- [ ] The four identity tables and how authorities are built from them
- [ ] Why roles are data, and the danger that brings
- [ ] Which rules the database enforces, and why it enforces them at all
- [ ] Why identities are disabled, never deleted
- [ ] Why PostgreSQL needed `ix_identity_user_roles_role_code`
- [ ] Reference data vs seeded data, and why demo identities are not in a migration
- [ ] What the seeder does, and what it must never do
- [ ] `enabled` vs `locked`, and why both give the same `401` as a wrong password
- [ ] `@ElementCollection`, `@ManyToMany`/`@JoinTable`, and why `Set`
- [ ] The N+1 problem and how `@EntityGraph` avoids it
- [ ] When `LazyInitializationException` happens, and the two defences
- [ ] Dirty checking
- [ ] Why `loadUserByUsername` runs on every request under HTTP Basic

---

## Step 6: Sessions, login, logout and CSRF

| Field | Value |
|-------|-------|
| Branch | `feature/e01-session-login` |
| Completed | 2026-12-24 |
| Time spent | Not recorded |

### 6.1 What I built

- ADR-004 (number reserved by the blueprint), contract `docs/api/auth-login-v1.md`, two new error codes — committed before the code.
- `SecurityConfig`: `httpBasic` removed; `formLogin` at `POST /api/v1/auth/login` with JSON handlers and no generated page; `logout` at `POST /api/v1/auth/logout` → `204`; `NullRequestCache`; CSP `default-src 'none'; frame-ancestors 'none'` and `Referrer-Policy: no-referrer`; rules for the login flow.
- `identity.api`: `CsrfController` + `CsrfTokenResponse` (`GET /api/v1/auth/csrf`), `LoginSuccessHandler`, `LoginFailureHandler`.
- `ApiProblems`: `LOGIN_FAILED`, `CSRF_TOKEN_INVALID`; the access-denied handler answers CSRF failures with their own code; the entry point no longer sends `WWW-Authenticate`.
- Session cookie: `HttpOnly`, `SameSite=Strict`, `Secure` (off only in `local`/`test`), idle timeout 15 minutes.
- ADR-011 updated; runbook and README updated.

---

### 6.2 Concepts in my own words

**Sessions**

- Login checks the password once, stores the `SecurityContext` in an `HttpSession`, and sets `JSESSIONID`. Later requests are authenticated by the cookie: no password, no bcrypt.
- The session ID **is** the credential now; every defence in this step protects it.

**CSRF**

- Browsers attach cookies to every request to a site, including requests started by other sites. A forged form can therefore send an authenticated request.
- Defence: a secret synchronizer token that the attacking page cannot read (same-origin policy), required for every unsafe method — **including login** (login CSRF would log the victim into the attacker's account) and logout.
- The expected token lives in the session (`HttpSessionCsrfTokenRepository`); non-browser clients fetch it from `GET /api/v1/auth/csrf` and send it as `X-CSRF-TOKEN`.
- The value changes on every call (`XorCsrfTokenRequestAttributeHandler`, BREACH protection); all values stay valid until rotation.
- The token rotates at login and logout: anything known before authentication is useless after it.
- Future single-page client: `csrf.spa()` (cookie-based token).

**Session fixation**

- A session ID that existed before login might be known to an attacker. Changing it at login makes it worthless.
- Since Spring Security 6 the authentication **mechanism** must invoke the session-fixation and CSRF strategies. Form login does; a hand-written login controller must remember to — which is why form login with JSON handlers was chosen.

**Form login as an API**

- `loginPage(...)` set to our own URL stops Spring from generating an HTML page; success and failure handlers replace redirects with JSON.
- The success handler reuses `CurrentSessionService`, so the login response and `/auth/session` can never drift apart.
- The failure handler ignores the exception: wrong password, unknown user, disabled and locked all give the same `401 LOGIN_FAILED`.
- Form login reads fields with `request.getParameter`, which includes the query string — credentials in URLs end up in logs (hardening later).

**Request cache**

- Spring normally saves a rejected request in the session for a redirect after login. An API never redirects, and anonymous `401`s must not create sessions (memory exhaustion). `NullRequestCache` — not `disable()`, which would fall back to a session-based cache.

**Cookie flags and headers**

- `HttpOnly` (no JavaScript access), `Secure` (HTTPS only), `SameSite=Strict` (not sent on requests started by other sites — even a link from an email), 15-minute idle timeout. Secure by default; only `local`/`test` relax `Secure`.
- CSP `default-src 'none'; frame-ancestors 'none'`: a response rendered as HTML can load and run nothing and cannot be framed. `Referrer-Policy: no-referrer`. Spring's defaults stay: `nosniff`, `X-Frame-Options: DENY`, `Cache-Control: no-store` (nothing personal kept in browser or proxy caches), HSTS over HTTPS.
- No `WWW-Authenticate` on `401`: no standard scheme exists for cookie sessions (documented deviation).

**CORS**

- Enforced by browsers only; it protects users' browsers, not the API against curl or servers. No configuration = foreign pages cannot read responses. A preflight falls through to `denyAll`.

**The status gap**

- Status is checked at login, not per request: an existing session survives disabling until the idle timeout. Blueprint checklist: sessions must be invalidated on sensitive account changes → Phase 8.

---

### 6.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 6.2 | a/b: `GET /auth/csrf` with a cookie jar | Token returned; `JSESSIONID` created | ⏳ Not recorded |
| 6.2 | c/d: login with the token | `200` with the session summary; `JSESSIONID` **changed** | ⏳ Not recorded |
| 6.2 | e/f: `/auth/session`, staff catalogue with the cookie | `200`; `403 ACCESS_DENIED` | ⏳ Not recorded |
| 6.2 | g: logout with the pre-login token | `403 CSRF_TOKEN_INVALID` | ⏳ Not recorded |
| 6.2 | h/i: logout with a fresh token; `/auth/session` afterwards | `204`; `401` | ⏳ Not recorded |
| 6.2 | j/k/l: wrong password; no token; disabled identity | `401 LOGIN_FAILED`; `403 CSRF_TOKEN_INVALID`; `401 LOGIN_FAILED` | ⏳ Not recorded |
| 6.2 | m/n/o: `-u` (Basic); anonymous `/auth/session`; public products | `401` without `WWW-Authenticate`; `401` without `Set-Cookie`; `200` | ⏳ Not recorded |
| 6.3 | a: login `Set-Cookie` in `local` | `HttpOnly; SameSite=Strict`, no `Secure` | ⏳ Not recorded |
| 6.3 | b: `secure: true` locally | `Secure` appears | ⏳ Not recorded |
| 6.3 | c: 1-minute timeout, 90 s idle | `401` | ⏳ Not recorded |
| 6.3 | d: response headers | CSP, `Referrer-Policy`, `nosniff`, `X-Frame-Options`, `no-store` | ⏳ Not recorded |
| 6.3 | e/f: preflight and GET from a foreign origin | `401`, no CORS headers; `200` without `Access-Control-Allow-Origin` | ⏳ Not recorded |
| 6.3 | g: disable while logged in | Existing session `200`; new login `401` | ⏳ Not recorded |
| 6.2–6.3 | `mvnw verify` | `BUILD SUCCESS` | ⏳ Not recorded |

---

### 6.4 Answers to the thinking questions

**Forged login?** The victim works inside the attacker's account; whatever they enter is readable by the attacker later.

**Why change the session ID; why is a hand-written controller risky?** A pre-login ID may be known to an attacker. Since Spring Security 6, the mechanism must invoke the fixation and CSRF strategies and save the context; forgetting one fails silently.

**Does missing CORS stop curl?** No — browsers enforce CORS. It protects users' browsers from foreign pages reading responses.

**Closing the 15-minute gap?** Per-request status check (one query per request, custom filter) or per-user session tracking with expiry on disable (requires disabling through the application — Phase 8). Short timeouts only narrow the window.

**Why rotate the CSRF token at login?** Same logic as the session ID: nothing known before authentication stays valid after it.

**Why must anonymous `401`s not create sessions?** Every session costs memory until it times out: a loop of anonymous requests would exhaust it.

**`?password=` over HTTPS?** URLs are stored in access, proxy and monitoring logs, history and bookmarks, and leak via `Referer`.

**`SameSite=Strict` and an email link?** Cookie not sent on that first request; she looks logged out. Chosen anyway: sessions should not continue from external links, strongest CSRF layer, same-site client.

**Why `no-store`?** Personal and financial data must not stay in browser or proxy caches.

**Which checklist line does the gap break?** "Session invalidation on logout and sensitive account state changes." Fifteen minutes is enough to move money; acceptable only until Phase 8 provides the disabling use case.

---

### 6.5 Decisions

All in ADR-004: form login with JSON handlers; session cookie flags and timeout; CSRF via session-stored token, `/auth/csrf` endpoint, rotation at login and logout; no HTTP Basic, no login page, no request cache; no `WWW-Authenticate`; no CORS until a browser client exists; known status gap until Phase 8.

---

### 6.6 Mistakes and corrections

None new in this step. Experiments still not recorded (action A3 open).

---

### 6.7 Open questions

- Expire sessions when an identity is disabled or locked. (Phase 8.)
- Rate limiting on login; reject credentials in the query string. (Phase 10.)
- Shared session storage for several instances. (Phase 11.)
- HSTS and `Secure` cookies behind a TLS-terminating proxy (forwarded headers). (Phase 11.)
- A browser single-page client: `csrf.spa()` and an explicit CORS allowlist.
- Limit concurrent sessions per identity?

---

### 6.8 Explain-back check

- [ ] How session login works, and why the session ID is now the credential
- [ ] A CSRF attack on a bank, and how the synchronizer token stops it
- [ ] Why login and logout need a CSRF token too
- [ ] Why the CSRF token value changes on every call, and why it rotates at login and logout
- [ ] Session fixation, and why form login was chosen over a hand-written controller
- [ ] What the request cache is and why an API turns it off
- [ ] `HttpOnly`, `Secure`, `SameSite=Strict` and the idle timeout — what each prevents
- [ ] The two added headers and the defaults that stay
- [ ] What CORS does and does not protect
- [ ] Why there is no `WWW-Authenticate` header
- [ ] The disabled-identity gap and the two ways to close it

---

## Step 7: Health details, the catch-all handler and automated security tests

| Field | Value |
|-------|-------|
| Branch | `feature/e01-actuator-errors-tests` |
| Completed | 2026-12-25 |
| Time spent | Not recorded |

### 7.1 What I built

- Flyway `V6`: `platform:health:read:details` for `OPERATIONS_MAKER`; constant in `Authorities`.
- Health: `show-details` and `show-components` `when-authorized`, `roles` = the capability; `local` override removed. ADR-010 updated.
- `ApiExceptionHandler`: catch-all → `500 INTERNAL_ERROR` with `errorId` (one `ERROR` log line with the same ID); `AuthenticationException` and `AccessDeniedException` re-thrown.
- `spring-boot-starter-security-test`; 33 new tests in `AccessRulesTest`, `ProductCatalogMethodSecurityTest`, `IdentityAuthenticationTest`, `UnexpectedErrorTest`.
- Runbook and README updated.

---

### 7.2 Concepts in my own words

**Health details**

- `show-details` decides *what* is shown, `roles` decides *who* is authorized. `when-authorized` without `roles` = every authenticated user, i.e. every customer.
- `show-components` defaults to `always` (component names visible to everyone) — set to `when-authorized` too.
- Spring Boot checks each `roles` value against the caller's authorities, so a capability works.
- Authorities are fixed at login and stored in the session: a capability change only affects new logins.

**The catch-all handler**

- Different audiences: the customer gets fixed text and an `errorId`; support finds the incident by that ID; the developer reads the stack trace in the log; an attacker learns nothing.
- `@ExceptionHandler(Exception.class)` catches *everything* in Spring MVC — including security exceptions from `@PreAuthorize` and from services. Re-throwing the same exception makes Spring MVC treat it as unhandled, so it reaches `ExceptionTranslationFilter` (anonymous `401`, authenticated `403`).
- The log line holds method and path only — never the query string, headers or body.
- Spring Boot's Problem Details handler is ordered before mine and still answers Spring MVC's own exceptions (without our `code`).
- Exceptions thrown inside security filters never reach Spring MVC: they get Spring Boot's default error shape.

**Testing security**

- A test is evidence that records itself on every build. The most valuable tests prove *denials*.
- `MockMvcTester` sends requests through the whole filter chain and Spring MVC without a server; Spring Boot 4 needs `@AutoConfigureMockMvc` for it.
- `@WithMockUser` places a ready-made identity in the `SecurityContext` and skips login: it proves authorization, never passwords.
- Assertions check status, content type and `code` — never `detail`.
- A green end-to-end test does not show *which* layer protected you: each layer needs its own test (method security tested by calling the service directly).
- Real logins in MockMvc: a `MockHttpSession` plays the cookie; real CSRF tokens are fetched from `/auth/csrf`.
- `@Transactional` tests roll back; MockMvc runs on the test thread, so the application's database work joins the test transaction. Tests create their own identities instead of changing shared ones.
- A positive control proves the test setup itself works.
- `@MockitoBean` replaces a bean (and costs a separate application context).
- Prove every test can fail: switch the protection off, watch it go red, restore it.

---

### 7.3 Evidence

| What | Proven by | Result |
|---|---|---|
| Anonymous: public catalogue, status-only health, `401` elsewhere, unknown paths hidden | `AccessRulesTest.AnonymousCaller` | ✅ Automated |
| Customer: own session, `403` on staff catalogue and unknown paths, no health details | `AccessRulesTest.Customer` | ✅ Automated |
| Staff: full catalogue, health details | `AccessRulesTest.OperationsStaff` | ✅ Automated |
| Capability, not role, decides | `AccessRulesTest.CapabilitiesNotRoles` | ✅ Automated |
| Method rule protects the use case without HTTP | `ProductCatalogMethodSecurityTest` | ✅ Automated |
| Login, session-ID change, identical failures, CSRF on login | `IdentityAuthenticationTest.Login` | ✅ Automated |
| Session authenticates later requests; CSRF rotation; logout invalidates | `IdentityAuthenticationTest.SessionLifecycle` | ✅ Automated |
| Disabled and locked identities cannot log in (with positive control) | `IdentityAuthenticationTest.IdentityStatus` | ✅ Automated |
| Only `{bcrypt}` hashes stored; database refuses `{noop}` | `IdentityAuthenticationTest.PasswordStorage` | ✅ Automated |
| `INTERNAL_ERROR` reveals only `errorId`; security exceptions still `401`/`403` | `UnexpectedErrorTest` | ✅ Automated |
| Tests fail when protections are removed (`@PreAuthorize`, public rule, session fixation, disabled flag, re-throw) | Experiments 7.3 A/B, 7.4 A/B/C | ⏳ Not recorded |
| Database outage → `500` after the pool timeout; log line with the same `errorId` | Experiment 7.2 a–d | ⏳ Not recorded |

---

### 7.4 Answers to the thinking questions

**`when-authorized` without `roles`?** Every customer sees database and disk details.

**Why public status, private details?** Probes cannot log in; details help attackers, not platforms.

**What must Phase 8 do on role or status changes?** Expire existing sessions on status changes; force a new login (or reload authorities) on capability changes — via an audited workflow.

**From "error 7f3c…" to the cause?** Search the log for the ID → one `ERROR` line with time, path and stack trace. The response holds only a meaningless random value.

**Secrets in query string, headers, body?** A misplaced password or token; `Cookie`/`X-CSRF-TOKEN`; login passwords and personal data.

**Exception inside a security filter?** Spring Boot's default error JSON — no `code`, no `errorId` (Phase 10).

**URL rule loosened to `authenticated()` — does a test fail?** No: method security still denies. Testing the URL layer alone needs a test where the method layer cannot step in (Phase 2).

**What can `@WithMockUser` not detect?** Password checks, database loading, status flags, real authorities from roles, session-ID change, CSRF on login, login handlers.

**Why `code`, never `detail`?** `code` is the contract; `detail` is prose that may change.

**Why not disable a seeded identity in a test?** A failure halfway leaves shared state broken; rollback cleans up even on failure.

**Why the positive control?** Otherwise a broken fixture makes the "disabled" test pass for the wrong reason.

**Manual checks for security settings?** One line switches a protection off silently; only checks on every build catch it.

---

### 7.5 Decisions

- ADR-010 update: health details for holders of `platform:health:read:details`.
- Unexpected errors: `500 INTERNAL_ERROR` + `errorId`; security exceptions always re-thrown.
- Security behaviour is proven by automated tests on every build; every new rule or protection comes with a test that would fail without it.

---

### 7.6 Mistakes and corrections

1. **`changesTheSessionId` failed** ("14" not changed) although protection worked in the real application (checked first with the curl script). Cause: MockMvc attaches the session object directly and sends no cookie, so the request did not declare a valid requested session ID and Spring Security skipped the ID change. Fix: a `sessionCookieOf(session)` request post-processor in the login helper, and reading the ID from the request's session. Experiment A confirmed the test still fails when protection is off. Lesson: check the real application before "fixing" production code for a failing test — the test double may be what is wrong.
2. **PowerShell `null` error** in the cookie check: one line used alone (`$jar` unset) or no cookie in the jar. Fix: a function that reports `<no JSESSIONID in jar>` instead of failing.
3. **Runbook TRACE row (from Claude)** said `Changed session id from … to …`; the log line reads `Changed session id from …`. Corrected.

---

### 7.7 Open questions (carried into Phase 2 and later)

- Test the URL layer in isolation from method security. (Phase 2.)
- Testcontainers instead of the shared Docker database. (Phase 2.)
- Architecture test: every application-service method annotated. (Phase 2.)
- Problem Details (with `code`) for Spring MVC's own exceptions and for filter-level errors. (Phase 3 / Phase 10.)
- Request-wide trace IDs in logs and responses. (Phase 11.)

---

### 7.8 Explain-back check

- [ ] `show-details`, `show-components` and `roles`, and the trap without `roles`
- [ ] Why authorities are fixed at login, and what that means for role changes
- [ ] What each audience gets from an `INTERNAL_ERROR`
- [ ] Why the catch-all re-throws security exceptions, and what would break otherwise
- [ ] What `MockMvcTester` runs and what it doesn't
- [ ] What `@WithMockUser` proves and what it skips
- [ ] Why each layer of defence needs its own test
- [ ] How rolled-back tests create their own data, and why that beats changing shared data
- [ ] Positive controls
- [ ] How to prove that a test can fail
- [ ] Why the session-ID test needed a simulated cookie