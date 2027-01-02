# Runbook: test problems

**Applies to:** local development. **Build setup:** unit tests (`*Test`) run with Surefire in `mvnw test`; integration tests (`*IT`) run with Failsafe in `mvnw verify` ([test conventions](../testing/test-conventions.md) §3, §8).

## Diagnosis table

**Tests that don't run, or run at the wrong time**

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| A new test class never runs | Its name ends in neither `Test` nor `IT` | The class name; `target\surefire-reports`, `target\failsafe-reports` | Rename per convention §3 |
| An `*IT` runs in IntelliJ but not in `mvnw test` | Expected: integration tests run only in `verify` | — | `.\mvnw.cmd verify` |
| `mvnw test` suddenly needs Docker | A test that starts Spring is named `…Test` | Does the class have `@SpringBootTest`? | Rename it to `…IT` |
| `mvnw test` green, `mvnw verify` red | An integration test failed | `target\failsafe-reports\*.txt` | Fix the cause |
| Failsafe reports failures, yet the build says `BUILD SUCCESS` | Only `integration-test` was run; the `verify` goal fails the build | The command used | Always run `verify` |
| Integration tests show times in a local time zone | Failsafe is missing `-Duser.timezone=UTC` | `pom.xml`, Failsafe `argLine` | Add it (ADR-009) |

**Failures**

| What you see | Likely cause | First check | Fix |
|---|---|---|---|
| Every `*IT` fails at startup: connection refused | The Docker database isn't running (until Phase 2, Step 4) | `docker compose ps` | `docker compose up --wait` |
| ITs fail: `Could not resolve placeholder` or the seed-password message | `.env` missing values, or `application-test.yml` doesn't import it | `.env`; `application-test.yml` | Add the values / the import |
| One parameterized row fails | That case, or the rule behind it, changed | The row's display name in the report | Fix the code — or change the row *deliberately*, with the rule |
| An access-matrix row fails | An access rule changed | `git diff src/main/java/**/SecurityConfig.java` | Restore the rule, or update the row, the README API table and the contract together |
| A security test fails after a change | A protection was removed or weakened — the test is doing its job | The failure message; `git diff` | Restore it, or change it deliberately with an ADR and an updated test |
| A session-ID test fails only in MockMvc | MockMvc sends no cookie | Is `sessionCookieOf(...)` used on the login request? | Use it; check the real app with the curl script first |