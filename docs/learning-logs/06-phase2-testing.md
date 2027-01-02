# Learning Log 06 — Phase 2, Assignment 6: Testing foundation

| Field | Value |
|-------|-------|
| Phase | 2 — JUnit, Mockito and application testing foundation |
| Started | 2026-12-27 |
| Status | In progress — Step 1-2 of 8 complete |

> Explanations drafted with Claude. **✅ Automated** = proven by a test that runs on every build. **✅ Observed** = seen on my machine, output line recorded. **Expected** = standard behaviour not captured from my own run. **⏳** = not yet run or not recorded.

## Assignment 6 roadmap

| Step | What it delivers | Status |
|---|---|---|
| 1 | Test levels, JUnit 5, `Money` test-first, refactoring with characterization tests | ✅ Done |
| 2 | Parameterized tests, access matrix, `*Test`/`*IT` split, written test conventions | ✅ Done |
| 3 | Mockito: mocks, stubs, verification, captors, when not to mock | Not started |
| 4 | Testcontainers: tests own a disposable PostgreSQL; no `.env`, no shared database | Not started |
| 5 | Slices: `@WebMvcTest` and `@DataJpaTest`; URL-layer test | Not started |
| 6 | Synthetic test data builders and shared helpers | Not started |
| 7 | Architecture tests and CI (`mvnw verify` on GitHub Actions) | Not started |
| 8 | G2 gate | Not started |

## G2 gate (blueprint)

- Unit, web-slice and database integration tests are understood and repeatable.
- I can explain which tests should be pure unit tests and which need a real database.
- Tests are deterministic and do not depend on developer machine state.

---

## Step 1: Test levels, JUnit 5 and Money

| Field | Value |
|-------|-------|
| Branches | `feature/e02-money-value-object`, `feature/e02-money-in-products` |
| Completed | 2026-12-31 |
| Time spent | Not recorded |

### 1.1 What I built

- `shared.money.Money` (record) with `MoneyTest` — 15 pure unit tests, written first, including a learning test on `double`.
- `ProductApiContractTest` — strict JSON characterization tests for the public catalogue, one product and the staff catalogue; committed before the refactoring.
- Product module refactored: `ProductSummary` and `ProductCatalogueEntry` carry `Money`; `ProductCatalogService` builds it at the persistence boundary; both response classes use `Money.toPlainString()` (the duplicated formatting is gone).
- `ProductResponseTest`, `OperationsProductResponseTest` — pure unit tests for the mapping.
- ADR-002 (one currency), ADR-015 (Money), ADR-000 rows for JUnit, Mockito, AssertJ.

---

### 1.2 Concepts in my own words

**Test levels — how much of the real system runs**

| Level | What runs | Speed | Belongs here |
|---|---|---|---|
| Unit | Plain Java objects | Milliseconds | Money, state transitions, limits, policies |
| Web slice (`@WebMvcTest`) | MVC + Security for one controller; services as test doubles | ~1 s start | Status, JSON shape, validation, URL rules |
| Persistence slice (`@DataJpaTest`) | JPA + real PostgreSQL | Seconds | Constraints, mappings, queries, locking |
| Full integration (`@SpringBootTest`) | Everything + real database | Several seconds | Use cases across layers |
| Architecture | Reads compiled classes | Seconds | Dependency and annotation rules |

- The pyramid: many unit tests, fewer slices, few full integration tests. If everything is a full integration test, the suite is slow and every failure is hard to diagnose.
- A "unit" is a unit of behaviour, not one class: no Spring, no I/O, nothing slow.
- **A real database is needed** when correctness depends on PostgreSQL itself: constraints, the SQL it runs, Flyway migrations and `validate`, transactions, isolation, locking. H2 is no substitute — it doesn't even run my migrations' PostgreSQL regex. **No database** for pure logic.
- My Phase 1 suite: every test boots the whole application and needs my running database and `.env` — when the context cannot start, every test fails, even those that read no data.

**JUnit 5**

- `@Test` methods in package-private classes; a **new test-class instance per test method** (seen in the lifecycle experiment), so tests never share fields or depend on order.
- `@BeforeEach`/`@AfterEach` around each test, `@BeforeAll`/`@AfterAll` once per class — only when setup is genuinely shared.
- Arrange–Act–Assert, one action per test, blank lines between the parts.
- Names describe behaviour: `money_addition_rejects_different_currencies()` — a failure names the broken rule.
- AssertJ: `assertThatIllegalArgumentException().isThrownBy(...)`, `isEqualByComparingTo`, `hasSameHashCodeAs`.

**Test-first**

- Red (doesn't even compile) → green (least code) → refactor (tests keep it safe).
- Writing the test first designs the class from the caller's side.
- A **learning test** documents how the language or a library behaves (`0.1 + 0.2 != 0.3`).

**Money**

- Value objects are records: no identity, never changing (unlike entities).
- `BigDecimal.equals` compares scale; normalizing in the compact constructor makes generated `equals` and `hashCode` consistent.
- `RoundingMode.UNNECESSARY` turns silent precision loss into an error; rounding is a business decision.
- `Money` is currency-neutral; INR-only is a policy enforced elsewhere (ADR-002).

**Refactoring safely**

- Refactoring = structure changes, behaviour doesn't. Only a test that pins behaviour *before* the change can prove that.
- Characterization tests record what the code does today; they must be green first and are committed separately.
- Strong types make the compiler the first safety net: its errors are the to-do list. Tests catch what compiles but is wrong.
- Strict JSON equality: an unexpected extra field is a possible leak, so strict is right for contract tests.
- Unit test (milliseconds) and contract test (whole application) of the same format: speed and guarantee — both needed.

---

### 1.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 1.1 | Suite time and number of `Started … in` lines | Several seconds; one line per distinct context (three: default, `@MockitoBean`, no MockMvc) | ⏳ Not recorded |
| 1.1 | Database stopped | Every Spring test fails, even those reading no data | ⏳ Not recorded |
| 1.1 | `.env` renamed | Startup fails on the seed-password placeholders | ⏳ Not recorded |
| 1.1 | JUnit / Mockito / AssertJ versions | Recorded in ADR-000 | ⏳ Not recorded |
| 1.2 | Tests before `Money` exists | Compile error: red | ⏳ Not recorded |
| 1.2 | `MoneyTest` | ✅ Automated | ✅ Automated |
| 1.2 | `MoneyTest` with the database stopped | Passes, milliseconds per test | ⏳ Not recorded |
| 1.2 | Constructor print | One print per test method | ⏳ Not recorded |
| 1.3 | Contract tests on the old code | Green before refactoring | ⏳ Not recorded |
| 1.3 | Records changed | Compile errors in the service and both responses | ⏳ Not recorded |
| 1.3 | Whole suite after refactoring | Green; contract tests unchanged | ✅ Automated (`ProductApiContractTest`) |
| 1.3 | `stripTrailingZeros()` in `Money.toPlainString()` | `MoneyTest.Formatting`, both response tests, all contract tests red | ⏳ Not recorded |

---

### 1.4 Answers to the thinking questions

**Which tests need only a smaller level?** Of seven examples, only the real-login session-ID test needs the full application: active-products query and the `{noop}` constraint → persistence slice; `403` on the staff catalogue and `INTERNAL_ERROR` → web slice; response formatting → unit; "controllers never call repositories" → architecture.

**`Money.add` in a `@SpringBootTest`?** Would pass, but slowly, fail for unrelated reasons (database down) and hide the cause.

**Why can't H2 prove the `{noop}` refusal?** It doesn't run my PostgreSQL migration; it proves H2's behaviour.

**Why did every test fail with the database stopped?** One shared context needs a database at startup — tests are held hostage by infrastructure they don't use.

**Normalize scale vs override `equals`?** Otherwise `equals` and `hashCode` disagree and hash-based collections break.

**Reject `10.005` instead of rounding?** Rounding changes money and depends on context — it belongs in the business rule that needs it.

**`0.1 + 0.2` at a bank?** Errors accumulate, balances stop reconciling, nobody notices until reconciliation.

**Green first, separate commit?** A red net can't distinguish new failures from old; the history proves the net existed before the change.

**Compiler vs tests?** The compiler finds every use of a changed type; tests find wrong behaviour that compiles (formats, swapped `String` fields).

**Strict JSON?** Accidental extra fields are leaks; deliberate ones should update the test anyway.

---

### 1.5 Decisions

- ADR-002: INR only in the first release, enforced where data enters or is stored; `Money` stays currency-neutral.
- ADR-015: `Money` value object, its rules and boundaries.
- New tests are named in the blueprint's behaviour style (`snake_case`). A written convention, and what happens to the Phase 1 names, follows in Step 2.
- Before any refactoring: characterization tests, green, committed separately.

---

### 1.6 Mistakes and corrections

None new in this step. Experiments mostly not recorded (Phase 1 action A3).

---

### 1.7 Open questions

- Rename the Phase 1 test methods to the new style? (Step 2.)
- Contract and security tests still need the running Docker database and `.env`. (Step 4.)
- `northstar.transfer.max-per-transaction` is still a `BigDecimal` in configuration. (When transfers are built.)
- Money in **requests** — validating amounts sent by clients. (Phase 3 and transfers.)

---

### 1.8 Explain-back check

- [ ] The five test levels: what runs, how fast, what belongs where
- [ ] The test pyramid, and why "everything integration" is a problem
- [ ] When a test needs a real PostgreSQL, and why H2 is not enough
- [ ] Why one database outage made all my tests fail
- [ ] JUnit's instance-per-test lifecycle and when to use `@BeforeEach`
- [ ] Arrange–Act–Assert and behaviour-style names
- [ ] Red–green–refactor, and what writing the test first changes
- [ ] Why `Money` is a record and normalizes its scale
- [ ] Why `Money` rejects rounding and mixed currencies
- [ ] Characterization tests: why green first, why a separate commit
- [ ] Compiler vs tests as safety nets
- [ ] Strict vs lenient JSON comparison

---

## Step 2: Parameterized tests and conventions

| Field | Value |
|-------|-------|
| Branch | `feature/e02-parameterized-tests` |
| Completed | 2027-01-02 |
| Time spent | Not recorded |

### 2.1 What I built

- `MoneyTest` rewritten as tables: 19 methods, 40 test invocations; new table of rejected non-decimal text (`"1,000.00"`, `"₹100"`, …).
- `AccessMatrixIT`: 24 rows — caller × method and path → status.
- Failsafe in `pom.xml` (with `-Duser.timezone=UTC`); every test that starts Spring renamed to `…IT`.
- `docs/testing/test-conventions.md`.
- `docs/runbooks/testing-troubleshooting.md` (the "Tests" section moved out of the security runbook); README updated.

---

### 2.2 Concepts in my own words

**Parameterized tests**

- `@ParameterizedTest` + a source: each row is its own test — own instance, own result, own line in the report.
- `name = "{0} + {1} = {2}"`: a failing row names its case.
- Sources: `@ValueSource` (one value), `@CsvSource` (several values; `textBlock` with `|` and `#` comments for readable tables), `@NullSource`/`@EmptySource`, `@MethodSource` (a `static` factory returning `Stream<Arguments>` — real objects). Sources can be combined.
- JUnit converts text to parameter types: numbers, booleans, enums, and any type with a `static` factory taking a `String` (`HttpMethod.valueOf`).
- Parameterize only when every row has the same arrange, act and kind of assertion. An `if` inside a parameterized test means two tests glued together.
- A row is a specification: changing it means changing a rule.

**The access matrix**

- The whole access policy as one table; adding an endpoint means adding rows *first*.
- Breadth (every endpoint × caller, status only) in the matrix; depth (codes, bodies, health details) in `AccessRulesIT`.
- Per-request identities: `user(...).authorities(...)` and `anonymous()` post-processors — `@WithMockUser` cannot vary per row.
- `csrf()` on every request so a row tests the authorization rule, not CSRF.
- The matrix tests outcomes, not which layer produced them.
- `GET /error` directly → `401`: only the *error dispatch* is permitted.

**Conventions and the build**

- A written convention turns chat decisions into rules a reviewer can point to.
- Surefire runs `*Test` in `mvnw test` (fast, no Docker); Failsafe runs `*IT` in `integration-test`, and its `verify` goal fails the build afterwards — so cleanup can run first. Always `mvnw verify`.
- Both plugins need the UTC `argLine` (ADR-009).
- IntelliJ's rename (`Shift+F6`) renames class and file; Git records it as a rename and keeps the history.
- Phase 1 method names: renamed when touched, not in a churn commit.

---

### 2.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 2.1 | `MoneyTest` | 40 invocations, all green | ✅ Automated |
| 2.1 | One wrong addition row | Only `0.10 + 0.20 = 0.31` fails | ⏳ Not recorded |
| 2.1 | Row `1.005 → 1.01` | Fails: more decimal places than INR allows | ⏳ Not recorded |
| 2.2 | `AccessMatrixIT` | 24 rows green | ✅ Automated |
| 2.2 | Public catalogue rule → `authenticated()` | The three anonymous catalogue rows red | ⏳ Not recorded |
| 2.2 | `/auth/csrf` rule removed | `ANONYMOUS GET /api/v1/auth/csrf` red (`401`) | ⏳ Not recorded |
| 2.2 | Staff catalogue rule → `authenticated()` | Matrix stays green (method security still denies) | ⏳ Not recorded |
| 2.3 | `mvnw test` with the database stopped | Green; only unit tests ran | ⏳ Not recorded |
| 2.3 | `mvnw verify` with the database stopped | Fails at Failsafe's `verify` goal | ⏳ Not recorded |
| 2.3 | `test` vs `verify` time | `test` much faster | ⏳ Not recorded |

---

### 2.4 Answers to the thinking questions

**New row or new test?** Row: same rule, another input. Test: another rule or another kind of assertion.

**`if`/`else` in a parameterized test?** Two tests glued together; split into valid and invalid tables.

**Why test what `Money` already rejects?** To turn an implementation accident into an enforced rule — a later "locale-aware" parser would otherwise silently change amounts.

**`csrf()` on every matrix request?** The matrix tests authorization rules; without tokens, unsafe rows would test CSRF. In `IdentityAuthenticationIT`, CSRF is the subject — automatic tokens would hide its bugs.

**Rows for `/customers/me`?** Anonymous `401`, customer `200`, staff `403` — written before the controller.

**Matrix green with a loosened URL rule?** Incomplete, not wrong: it tests outcomes. A URL-layer test with a test-double service closes the gap (Step 5).

**Why doesn't `integration-test` fail the build?** So `post-integration-test` cleanup still runs; `verify` fails afterwards.

**Mocking `Money`?** Proves only scripted answers; the real rules never run.

**Which ITs break "reference data only"?** Those logging in as seeded identities with `.env` passwords on the shared database — fixed by Testcontainers (Step 4).

---

### 2.5 Decisions

- `docs/testing/test-conventions.md` is the rulebook for tests.
- `*Test` = no Spring (Surefire, `mvnw test`); `*IT` = Spring (Failsafe, `mvnw verify`).
- Every new endpoint gets access-matrix rows before its controller.
- Phase 1 method names are renamed when touched.

---

### 2.6 Mistakes and corrections

None new in this step. Experiments mostly not recorded (Phase 1 action A3).

---

### 2.7 Open questions

- Integration tests still need the running Docker database and `.env`. (Step 4.)
- URL-layer test isolated from method security. (Step 5.)
- The README API table and the access matrix describe the same policy twice; they must change together.

---

### 2.8 Explain-back check

- [ ] How a parameterized test runs, and what `name` is for
- [ ] The four sources and when to use each
- [ ] When not to parameterize
- [ ] What the access matrix proves, and what it cannot
- [ ] Why the matrix varies callers with post-processors and adds `csrf()` everywhere
- [ ] `*Test` vs `*IT`, Surefire vs Failsafe, and why `verify`
- [ ] Why the Phase 1 names are renamed only when touched