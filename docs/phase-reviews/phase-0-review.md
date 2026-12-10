# Phase 0 review: engineering workspace and foundation

| Field | Value |
|-------|-------|
| Phase | 0 — Engineering workspace and Java refresh |
| Gate | G0 — Foundation |
| Review date | 2026-12-10 |
| Release | `v0.1.0` |
| **Gate result** | **Passed** — G0 quiz 13/15 (pass mark 12); actions A2–A4 are checked at the G1 gate |

## 1. Gate record

| # | G0 requirement (blueprint 2.3) | Evidence | Status |
|---|---|---|---|
| 1 | `mvnw verify` succeeds from a clean checkout | Clean-clone check (Step 6.1) in a new folder, following only the README | ✅ Self-reported; output not recorded |
| 2 | App starts with documented commands | Same check: README "Getting started" commands only | ✅ Self-reported; output not recorded |
| 3 | Flyway creates schema on a clean database | Same check after `docker compose down -v`; also verified repeatedly in Steps 3.2, 3.3 and 5.5 | ✅ Self-reported; output not recorded |
| 4 | Explain dependency injection, bean lifecycle, configuration properties and a database transaction | G0 quiz (15 questions, pass mark 12): **13/15**; four written explanations (Step 6.3) | ✅ Quiz passed; written explanations self-reported, text not recorded |
| — | Health check works (gate summary, blueprint 10.2) | `/actuator/health/readiness` returns `200 UP`; `503 DOWN` when the database stops (Step 4) | ✅ Self-reported |
| — | One sample REST endpoint with the versioning convention | `GET /api/v1/products` and `/{productCode}` match `docs/api/products-v1.md` (Step 5) | ✅ Observed |
| — | Learn-first topics | Maven, Git, Java for banking, HTTP (Logs 01–02); Spring Boot (Log 03); PostgreSQL transactions, constraints, isolation and indexes (Log 04) | ✅ Covered; many experiments still ⏳ |

**README gaps found in the clean-clone check:** none reported.

## 2. What Phase 0 delivered

- Spring Boot 4.2.0 on Java 21 (ADR-000), running in UTC (ADR-009).
- Typed, validated configuration; `local` and `test` profiles; a UTC `Clock` bean.
- PostgreSQL 18.7 in Docker Compose on `127.0.0.1:5433`, with the password only in an uncommitted `.env`.
- Flyway-owned schema (ADR-005): `account_products` with named constraints and the `NRB_SAVINGS_BASIC` reference product; Hibernate in `validate` mode.
- Locked-down Actuator: only `/actuator/health`, with liveness and readiness probes (ADR-010).
- The `product` module with api / application / infrastructure layers and two contract-first endpoints; RFC 9457 Problem Details with a stable `code`.
- Documentation: ADR-000, -005, -009, -010; the API contract; a troubleshooting runbook; learning logs 01–04.

## 3. Retrospective

**What went well**

- Every change went through a branch and a pull request, with Conventional Commit messages and documentation in the same pull request.
- Real problems were diagnosed from first principles and written up: the `Asia/Calcutta` time-zone failure, the non-empty schema refused by Flyway, the SQL double-quote error.
- Security-first decisions with evidence: the password never committed, the database bound to localhost, Actuator denied by default after seeing what `env` leaks.
- Contract-first API design.

**What did not go well**

- Many experiments were skipped or reported only as "working as expected" (about 40 ⏳ in Log 03, 27 in Log 04), so the logs contain expected results where my own evidence should be.
- The Spring Boot upgrade from 4.1.2 to 4.2.0 happened without a decision record and was recorded retroactively.
- The written G0 explanations are self-reported; their text is not in the learning log.

## 4. Actions (close before the G1 gate)

| # | Action | Why | Status |
|---|---|---|---|
| A1 | Submit the G0 quiz score and the four written explanations; update section 1 | Requirement 4 of the gate | ✅ Closed 2026-12-10 — quiz 13/15 |
| A2 | Run the five key experiments: the `@Valid` trap (Log 03, 4.5), two beans of one type (Log 03, 5.2), database failures (Log 04, 2.4), `validate` messages (Log 04, 3.4), money as a JSON number (Log 04, 5.4) | They cover the most common real-world failure modes | Open |
| A3 | From Phase 1 on, paste at least the key output line of every check into the learning log | Evidence, not expectations | Open |
| A4 | Any version change: its own pull request with ADR-000 updated first | Avoid a repeat of the undocumented upgrade | Open |

## 5. Carried into Phase 1

- Secure Actuator with Spring Security; health details `when-authorized` (ADR-010).
- Decide whether products are public or authenticated (blueprint 6.4).
- Catch-all `INTERNAL_ERROR` handler with a trace ID (Learning Log 04, Step 5 open questions).
- Testcontainers to replace the shared Docker database in tests (Phase 2).

## 6. Revision history

| Date | Change |
|---|---|
| 2026-12-10 | Gate recorded as conditional pass (quiz score pending) |
| 2026-12-10 | Quiz score 13/15 submitted; gate updated to passed; A1 closed |