# Test conventions

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2027-01-02 |
| Related | Blueprint 7 (testing strategy); ADR-009 (UTC); ADR-015 (Money); Learning Log 06 |

These rules apply to every test in this repository. A reviewer may block a pull request that breaks them.

## 1. Every behaviour change ships with a test

- A new rule, endpoint or protection comes with a test that **fails without it**. Prove that once: break the code, watch the test go red, restore it.
- Every new endpoint adds rows to `AccessMatrixIT` for anonymous, customer and staff callers — before the controller exists.
- Before refactoring: characterization tests, green, committed separately.

## 2. Choose the smallest level that can prove the behaviour

| Kind of rule | Level | Tooling |
|---|---|---|
| Money, value objects, state transitions, limits, policies | Unit | JUnit, AssertJ; Mockito only at boundaries |
| HTTP status, JSON shape, request validation, URL access rules | Web slice | `@WebMvcTest`, `MockMvcTester`, Spring Security Test |
| Constraints, mappings, queries, locking, migrations | Persistence slice | `@DataJpaTest`, real PostgreSQL |
| Use cases across layers, login and sessions, transactions | Full integration | `@SpringBootTest`, real PostgreSQL |
| Package dependencies, annotations on layers | Architecture | ArchUnit |

**A real PostgreSQL is required** whenever correctness depends on the database itself: constraints, SQL, Flyway migrations, schema validation, transactions, isolation, locking. **Never H2** as a stand-in.
**No Spring and no database** for pure logic.

## 3. Names and locations

| What | Rule | Example |
|---|---|---|
| Unit test class | `<ClassUnderTest>Test`, same package as the class | `MoneyTest` |
| Test that starts Spring | `<Feature>IT`, in the package of its entry point | `AccessMatrixIT` |
| Test method | Behaviour, `snake_case`, readable as a requirement | `money_addition_rejects_different_currencies` |
| Parameterized display name | Shows the row's meaning | `name = "{0} + {1} = {2}"` |
| `@Nested` class | Groups by situation or caller, `PascalCase` | `AnonymousCaller`, `Arithmetic` |

- `*Test` runs with Surefire in `mvnw test` — no Docker, seconds. `*IT` runs with Failsafe in `mvnw verify`.
- **Phase 1 method names** (camelCase) are renamed to the behaviour style when the test is next changed — not in a separate renaming commit.

## 4. Structure of a test

- Arrange – Act – Assert, separated by blank lines; **one** action per test.
- One reason to fail: no `if`/`else` in a test. If rows need different assertions, they are different tests.
- AssertJ for all assertions.
- Error responses: assert status, content type and `code` — never `detail`.
- Contract tests compare JSON **strictly**.
- `@BeforeEach` only for setup that is genuinely shared; prefer explicit setup in the test.

## 5. Test data

- **Synthetic only.** Never real names, phone numbers, e-mail addresses, PAN, Aadhaar, account or card numbers — not even "just for a test".
- Invented identities are recognisable as such: `test.*`, `matrix.*`.
- Test passwords are synthetic constants in test code or test configuration, never copied from `.env` or anywhere real.
- A test creates the data it needs and leaves nothing behind (rolled-back transaction or disposable database). It relies only on **reference data** from Flyway, never on seeded or local data.
- Time-dependent rules use an injected `Clock` fixed by the test.

## 6. Test doubles

- Mock **boundaries** only: repositories in unit tests, external adapters, things that are slow or non-deterministic.
- Never mock value objects (`Money`), the class under test, or types you don't own unless wrapped.
- Verify interactions only when the interaction *is* the behaviour ("no posting when funds are insufficient"), not to mirror the implementation.

## 7. Forbidden

- `Thread.sleep` to wait for something.
- Depending on the order in which tests run.
- `System.out` in committed tests.
- `@Disabled` without a reason and a follow-up (`@Disabled("reason — see issue #12")`).
- Catching an exception to make a test pass.
- Network calls to real external services.
- `@SpringBootTest` for pure logic.
- Real secrets or real personal data.

## 8. Running tests

| Command | Runs | Needs |
|---|---|---|
| `.\mvnw.cmd test` | Unit tests (`*Test`) | Nothing |
| `.\mvnw.cmd verify` | Unit and integration tests (`*IT`) | Docker (until Step 4 of Phase 2: PostgreSQL running and `.env`) |

Run `verify` before every push. A failing `*IT` fails the build at the `verify` goal, not at `integration-test`.