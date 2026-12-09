# ADR-005: Flyway owns schema migrations

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-12-09 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 3.7 (persistence strategy) and 4.11 (JPA guidance); ADR-000 (Flyway 12.11.0, PostgreSQL 18.7) |

## Context

The database schema will change throughout the project: new tables, columns, constraints and reference data. Every environment — developer machines, automated tests, CI and any future deployment — must end up with exactly the same schema. Every change must be reviewed, applied in order and applied exactly once.

The blueprint requires that Flyway migrations are the source of truth for schema evolution and that Hibernate only validates the schema (`ddl-auto=validate`), never updates it.

## Options considered

1. **Manual SQL in `psql`.**
   - Con: not repeatable, not reviewed, no record of what ran where.
2. **Hibernate `ddl-auto=update`.**
   - Pro: no SQL to write.
   - Con: changes are guessed from entities and never reviewed; it never renames or removes anything, so old columns and tables linger; it cannot migrate data; nothing records the change, so environments drift. Observed in Learning Log 04, Step 3.4, Check F.
3. **Liquibase.**
   - Pro: database-independent change formats, built-in rollback descriptions.
   - Con: more concepts and formats than this single-database project needs.
4. **Flyway with versioned SQL migrations.**
   - Pro: plain SQL that is reviewed like code; a history table records what ran; checksums detect edited migrations; first-class Spring Boot support.
   - Con: no automatic undo (corrections are new migrations).

## Decision

**Option 4. Flyway owns the schema; Hibernate validates it.**

1. Migrations live in `src/main/resources/db/migration` and are named `V<n>__<description>.sql` — whole-number versions, two underscores, lower-case words with underscores.
2. Spring Boot runs Flyway at startup, before Hibernate and before the application accepts requests.
3. **An applied migration is never edited or deleted.** Every change — including a correction — is a new migration, in the same spirit as ledger reversals. Flyway's `repair` is used only for an emergency agreed in review, never to hide an edited migration.
4. Before merging, check that the migration number is still free on `main`; renumber if not.
5. **Reference data** that every environment needs (for example savings products) is inserted by migrations. **Test data** is never placed in a versioned migration.
6. `spring.jpa.hibernate.ddl-auto=validate` in the base configuration, so every environment checks entities against the schema at startup.
7. No table is created or changed by hand in any shared or local database; experiments in `psql` are wrapped in `BEGIN … ROLLBACK`.

## Consequences

**Positive**

- A clean database gets the complete schema automatically (verified: V1 and V2 applied on an empty database during the tests).
- Schema changes are visible in pull requests and in `flyway_schema_history`.
- A mismatch between Java entities and the schema stops startup with a precise `Schema-validation` message.

**Negative / risks**

- No automatic rollback: a bad migration is fixed forward with a new migration.
- Migrations run at application startup. This suits a single local instance; with several instances or long-running migrations, a separate migration step may be better (Phase 11).
- Two branches can claim the same version number; the pre-merge check above is the mitigation.

## Review triggers

- Running more than one application instance against the same database, or zero-downtime deployments (consider expand-and-contract migrations).
- Phase 11 delivery: decide whether migrations run at startup or as a separate deployment step.
- Upgrading Flyway's major version.