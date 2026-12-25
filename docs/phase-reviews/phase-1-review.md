# Phase 1 review: Spring Security fundamentals

| Field | Value |
|-------|-------|
| Phase | 1 — Spring Security fundamentals |
| Gate | G1 — Security |
| Review date | 2026-12-25 |
| Release | `v0.2.0` |
| **Gate result** | **Conditional pass** — all automated evidence and the quiz pass; the written explanation (requirement 6) is pending and must be submitted before the G2 gate |

## 1. Gate record

| # | G1 requirement | Evidence | Status |
|---|---|---|---|
| 1 | Anonymous caller gets the intended unauthenticated response | `AccessRulesTest.AnonymousCaller` | ✅ Automated |
| 2 | Customer cannot reach a staff endpoint | `AccessRulesTest.Customer`, `ProductCatalogMethodSecurityTest` | ✅ Automated |
| 3 | Staff endpoint allows only the intended permission | `AccessRulesTest.OperationsStaff`, `.CapabilitiesNotRoles` | ✅ Automated |
| 4 | Password never stored or returned in plain text | `IdentityAuthenticationTest.Login`, `.PasswordStorage` | ✅ Automated |
| 5 | Disabled or locked identity cannot authenticate | `IdentityAuthenticationTest.IdentityStatus` (with positive control) | ✅ Automated |
| 6 | Explain the path from HTTP request → filters → `AuthenticationProvider` → `SecurityContext` → authorization decision | Written explanation | ⏳ **Pending** |
| — | Phase 1 quiz (12 questions, pass mark 10) | 10 / 12 | ✅ Passed, at the pass mark |

**Test suite:** 34 tests, all green (self-reported; the `Tests run:` output line was not recorded). Every protection was switched off once to confirm its test fails (Learning Log 05, Steps 7.3–7.4).

## 2. What Phase 1 delivered

- **Own security chain, deny by default** (ADR-011): explicit rules, `denyAll` catch-all, `ERROR` dispatches permitted.
- **Session login and logout with CSRF tokens** (ADR-004): form login with JSON handlers, session-ID change at login, token rotation, `HttpOnly`/`SameSite=Strict`/`Secure` cookies, 15-minute idle timeout, CSP and `Referrer-Policy`; HTTP Basic removed.
- **Persistent identities** (ADR-012, ADR-014): roles as data bundling capabilities; database constraints refusing raw and `{noop}` passwords; idempotent seeding in `local`/`test` only; disabled and locked identities cannot log in.
- **Method security on every application-service method** (ADR-013).
- **Health details only for `platform:health:read:details`** (ADR-010 update).
- **Problem Details for every failure:** `AUTHENTICATION_REQUIRED`, `ACCESS_DENIED`, `LOGIN_FAILED`, `CSRF_TOKEN_INVALID`, `INTERNAL_ERROR` with `errorId`; security exceptions never swallowed.
- **34 automated tests** covering access rules, method security, login, sessions, CSRF, identity status, password storage and error masking.
- Contracts: `auth-session-v1`, `auth-login-v1`, `operations-products-v1`, `error-codes`. Security runbook. Learning Log 05.

## 3. Retrospective

**What went well**

- Every decision recorded before the code (ADR-004, -011 to -014) and every endpoint designed contract-first.
- Defence in depth everywhere: URL rules **and** method rules, database constraints **and** application checks, services re-checking authentication.
- The security model is proven by tests that run on every build, and each test was shown to fail when its protection is removed.
- Debugging discipline: when the session-ID test failed, the real application was checked first; the test double was fixed and production code left untouched.

**What did not go well**

- Manual experiments again mostly unrecorded, and most thinking questions were answered by Claude rather than attempted first — less active recall than intended.
- The gate's written explanation was not submitted — the second gate in a row.
- The quiz was passed exactly at the pass mark: two topics need revisiting.
- Several corrections of Claude's own material were needed (`FACTOR_PASSWORD` expectation, runbook advice on ADR-011, TRACE log text, a fragile PowerShell check, the MockMvc session-ID test). Each was caught by checking against the real system or the documentation — keep doing that.

## 4. Actions (close before the G2 gate)

| # | Action | Why | Status |
|---|---|---|---|
| A1 | Submit the written explanation (requirement 6); update section 1 | Gate requirement | Open |
| A2 | Name the two missed quiz questions and explain each topic in two sentences | Passed at the minimum | Open |
| A3 | From Phase 2 on, attempt every thinking question yourself — even one line — before reading the answer | Active recall is how the learning sticks | Open |
| A4 | Phase 0 action A2 (five key experiments): turn them into automated tests during Phase 2 | Evidence that records itself | Open |
| A5 | Every new rule or protection ships with a test that fails without it | Keep what worked in Step 7 | Ongoing |

## 5. Carried forward

**Phase 2 (testing):** Testcontainers instead of the shared Docker database; a URL-layer test isolated from method security; an architecture test that every application-service method declares its access; shared test helpers (login, CSRF, the session-cookie post-processor); test data builders.

**Later phases:**

| Topic | Phase |
|---|---|
| Problem Details with `code` for Spring MVC's own exceptions | 3 |
| Ownership checks (`:self`), customer self-registration | 3 |
| Expire sessions when an identity is disabled, locked or its roles change; maker-checker and audit for role changes | 8 |
| Login rate limiting and lockout; reject credentials in query strings; hash upgrade at login; Problem Details for filter-level errors | 10 |
| Shared session storage; HSTS and `Secure` cookies behind a proxy; request-wide trace IDs | 11 |

## 6. Revision history

| Date | Change |
|---|---|
| 2026-12-25 | Gate recorded as conditional pass (written explanation pending) |