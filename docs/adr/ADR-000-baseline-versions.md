# ADR-000: Baseline technology versions

| Field | Value |
|-------|-------|
| Status | **Accepted** |
| Date proposed | 2026-11-17 |
| Date accepted | 2026-11-23 |
| Deciders | Samarth (project owner) |
| Supersedes | Version statements in the blueprint ("Baseline technology choices" and section 11.1) |

## Context

The project blueprint (dated 13 November 2026) specifies Java 21, the Spring Boot 3.5.x line and PostgreSQL 18.x. The blueprint itself says not to copy versions from the document and to re-check official release pages when initializing the repository. It also notes that a newer Spring Boot 4.x generation exists.

This is a long-running learning project (many months). The goal is to learn the technology generation that teams are adopting now, and to avoid starting on a line that may reach end of open-source support mid-project.

## Options considered

1. **Follow the blueprint versions exactly** (Java 21, Spring Boot 4.2.0, PostgreSQL 18.7).
   - Pro: matches the blueprint's examples; large volume of existing tutorials.
   - Con: may start on an older generation with a shorter remaining support window.
2. **Use the newest stable version of every component.**
   - Pro: current generation; longest support runway; skills match what employers are adopting.
   - Con: some blueprint guidance and many online tutorials may target the older generation.
3. **Newest stable for everything except Java, where only an LTS release is used.**
   - Pro: avoids short-lived non-LTS Java releases.
   - Con: requires checking which Java releases are LTS and which the chosen Spring Boot line supports.

## Decision

**Use the newest stable Spring Boot release with Java 21 (LTS).**

Spring Boot follows option 2 (newest GA release at project generation). Java stays on 21, an LTS release supported by Spring Boot 4.2.0. Moving to Java 25 (the newest LTS) is a candidate future change — see "Review triggers".

PostgreSQL runs in Docker Compose for local development; the project does not depend on a locally installed PostgreSQL server.

## Version record

| Component | Version | Source checked | Compatible with the rest? |
|-----------|---------|----------------|---------------------------|
| JDK | 21 — vendor: _(fill in, from `java -version`)_ | `java -version`; startup log line "Starting … using Java 21" | ✅ Offered by Spring Initializr for Spring Boot 4.1.2; build and context-load test pass |
| Spring Boot | 4.2.0 | `pom.xml` (`spring-boot-starter-parent`); startup banner | ✅ Build, tests, PostgreSQL 18.7 connection and Flyway verified on 4.2.0 |
| Flyway | 12.11.0 — managed by Spring Boot BOM | Startup log; stack-trace jar names | ✅ Migrates and validates on PostgreSQL 18.7 |
| Spring Security | 7 | Managed by the Spring Boot 4.2.0 BOM; never pinned separately |
| Maven (via Wrapper) | _(fill in, from `.\mvnw.cmd -v`)_ | `.mvn/wrapper/maven-wrapper.properties` | ✅ Builds the project successfully |
| PostgreSQL (Docker image tag) | `postgres:18.7` | postgresql.org release announcements (18.7: 2026-11-12; 19.0: 2026-11-19); Docker Hub official image | ✅ Starts healthy with Docker Compose |
| Docker Engine (developer machine) | 29.9.3 | `docker version` | ✅ Developer tooling, not pinned |
| Docker Compose plugin (developer machine) | 5.7.1 | `docker compose version` | ✅ Developer tooling, not pinned |
| JUnit Jupiter | 6.1.3 | Managed by the Spring Boot 4.2.0 BOM |
| Mockito | 5.24.0 | Managed by the Spring Boot 4.2.0 BOM |
| AssertJ | 3.27.7 | Managed by the Spring Boot 4.2.0 BOM |

**Compatibility evidence (2026-11-23):** `.\mvnw.cmd clean verify` → `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`, on Java 21 with Spring Boot 4.1.2.

## Decision

**PostgreSQL exception (2026-12-07):** PostgreSQL uses 18.7 rather than the newest
major version, 19, which was released on 2026-11-19 and whose Flyway support could not
yet be confirmed. The image tag is pinned to an exact version so every machine runs the
same database; upgrades are deliberate, reviewed changes.

## Consequences

**Positive**

- The project is built on the current Spring Boot generation.
- Java 21 is an LTS release with a long support window.

**Negative / risks**

- Blueprint examples written for Spring Boot 3.x may not apply unchanged (for example, starter names and some APIs differ in 4.x). Mitigation: official documentation is the primary source; check the version every tutorial targets before following it.
- Java 21 is no longer the newest LTS. Mitigation: a deliberate review of Java 25 (see below).
- A brand-new PostgreSQL major version may not yet be supported by Flyway, the JDBC driver or Testcontainers. Mitigation: verify before fixing the Docker image tag.

## Review triggers

- **Java 25 upgrade:** to be evaluated deliberately (support timeline, Spring Boot support, tooling) and recorded here before any change. An automated upgrade tool briefly created an upgrade branch on 2026-11-23; it was deleted without changes, because version changes must go through this ADR.
- Adding PostgreSQL, Flyway or Testcontainers: fill in their rows.
- Any component in the table approaching end of support.
- Any compatibility problem discovered during development.
- **PostgreSQL 19:** re-evaluate once 19.1 is released and Flyway lists 19 as supported.
- **PostgreSQL 18 minor releases** (published about every three months): update the exact tag in `docker-compose.yaml`.

## Revision history

| Date | Change |
|------|--------|
| 2026-11-17 | Proposed: newest stable versions, provisionally. |
| 2026-11-23 | Accepted: Spring Boot 4.1.2 with Java 21; version record filled in; Java 25 noted as a review trigger. |
| 2026-12-07 | PostgreSQL 18.7 chosen and pinned; Docker tooling versions recorded; PostgreSQL 19 added as a review trigger. |
| 2026-12-09 | Spring Boot upgraded from 4.1.2 to 4.2.0 in commit `6085ebf` without an ADR update; recorded retroactively after verifying build, tests, PostgreSQL 18.7 and Flyway 12.11.0. Flyway version recorded. |