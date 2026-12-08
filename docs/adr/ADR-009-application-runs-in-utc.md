# ADR-009: The application runs in UTC

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-12-08 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 3.7 (store timestamps in UTC); Learning Log 02, Part C; ADR-000 (PostgreSQL 18.7) |

## Context

The blueprint (section 3.7) requires timestamps to be stored in UTC and converted to local time only at the API or client boundary.

On 2026-12-08, the first database query failed at startup with:

```
FATAL: invalid value for parameter "TimeZone": "Asia/Calcutta"
```

Three things combined:

1. On Windows, the JDK maps the "India Standard Time" setting to the legacy zone ID `Asia/Calcutta` instead of the current `Asia/Kolkata`.
2. When the PostgreSQL JDBC driver opens a connection, it asks the database to use the JVM's default time zone for the session.
3. The `postgres:18.7` image is built on a recent Linux distribution that does not include legacy zone aliases, so PostgreSQL rejects `Asia/Calcutta` and refuses the connection.

The application's behaviour must also not depend on where a developer or server happens to be located.

## Options considered

1. **Run the JVM in UTC** (`-Duser.timezone=UTC`).
   - Pro: matches the blueprint's UTC rule; identical behaviour on every machine; standard for servers.
   - Con: the argument must be passed wherever the JVM is started; local log timestamps show UTC instead of Indian time.
2. **Run the JVM in `Asia/Kolkata`.**
   - Pro: fixes the invalid name; logs show local time.
   - Con: behaviour depends on Indian time, contradicting the UTC rule; developers elsewhere would differ.
3. **Build a custom PostgreSQL image that includes legacy zone names** (`tzdata-legacy`).
   - Pro: no JVM change.
   - Con: extra image to maintain, only to keep an outdated name working; the JVM would still not run in UTC.
4. **Call `TimeZone.setDefault(UTC)` in `main()`.**
   - Pro: one place in code.
   - Con: `@SpringBootTest` tests do not run `main()`, so tests would still fail; changes global state from application code.

## Decision

**Option 1. Every JVM that runs Northstar uses UTC as its default time zone, set with `-Duser.timezone=UTC`.**

| How the JVM is started | Where the argument is set |
|---|---|
| `mvnw spring-boot:run` | `pom.xml` → `spring-boot-maven-plugin` → `<jvmArguments>` |
| `mvnw verify` (tests) | `pom.xml` → `maven-surefire-plugin` → `<argLine>` |
| IntelliJ ▶ | Run configuration → VM options (tests: Maven setting "argLine" ticked) |
| `java -jar` | Command line: `java -Duser.timezone=UTC -jar …` (documented in the README) |
| Container image (Phase 11) | To be set in the `Dockerfile` |

## Consequences

**Positive**

- Database sessions use `UTC` (confirmed: the startup check logs `timezone=UTC`).
- Time-dependent behaviour is identical on every machine and in production.
- Consistent with storing `Instant` values in UTC.

**Negative / risks**

- Log timestamps on developer machines are in UTC (`+00:00`), not Indian time. Developers must read logs in UTC — standard practice for operations.
- Starting the JVM without the argument brings the original failure back. Mitigation: README instructions; review whether a startup check should refuse to run when the JVM default zone is not UTC.
- When code coverage (JaCoCo) is added, Surefire's `argLine` must be combined with the coverage agent's (`@{argLine} -Duser.timezone=UTC`).

## Review triggers

- Adding JaCoCo or any other tool that uses Surefire's `argLine`.
- Writing the `Dockerfile` (Phase 11).
- Introducing any business rule based on a local calendar day (for example daily limits in `Asia/Kolkata`) — those use an explicit `ZoneId`, never the JVM default.