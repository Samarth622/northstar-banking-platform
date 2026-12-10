# Runbook: local database problems

**Applies to:** local development with Docker Compose PostgreSQL (`localhost:5433`, database `northstar`, user `northstar_app`).

## How to read the error

In the stack trace, find:

1. the **first line** — what failed;
2. the **first line from `com.northstar.bank`** — where our code was involved;
3. the **last `Caused by:`** — why. Use it to find the row below.

## Diagnosis table

| Last `Caused by:` / failure message | Likely cause | First check | Fix |
|---|---|---|---|
| `Connection to localhost:5433 refused` | Database not running | `docker compose ps` | `docker compose up --wait` (Docker Desktop must be running) |
| `password authentication failed for user "northstar_app"` **and** a matching failure in `docker compose logs postgres` | Wrong password — often an environment variable overriding `.env` | `Get-ChildItem Env:NORTHSTAR*` | Remove the stray variable (`Remove-Item Env:NORTHSTAR_DB_PASSWORD`) or correct `.env` |
| `password authentication failed for user "northstar_app"` **but no new line** in `docker compose logs postgres` | Connected to a **different** PostgreSQL — usually the local Windows service on 5432 | The port in `spring.datasource.url` | Use port `5433` |
| `database "…" does not exist` | Wrong database name in the URL | `spring.datasource.url` vs `POSTGRES_DB` in `docker-compose.yml` | Use `/northstar` |
| `invalid value for parameter "TimeZone": "Asia/Calcutta"` | JVM started without `-Duser.timezone=UTC` | How the app was started (IntelliJ VM options, `java -jar` command) | Add `-Duser.timezone=UTC` (ADR-009) |
| `Could not resolve placeholder 'NORTHSTAR_DB_PASSWORD'` | `.env` missing, or the working directory is not the repository root | `Get-ChildItem -Force -Name .env*`; IntelliJ run configuration → Working directory | Create `.env` from `.env.example`; set the working directory |
| `Failed to configure a DataSource: 'url' attribute is not specified` | No profile active | The startup line `The following … profiles are active` | Start with the `local` profile |

## Flyway and Hibernate startup errors

| Message (in the last `Caused by:`) | Cause | First check | Fix |
|---|---|---|---|
| `Found non-empty schema(s) "public" but no schema history table` | Tables exist that Flyway did not create (made by hand, or left from an experiment) | `\dt` in `psql` | **Local:** `docker compose down -v`, then `docker compose up --wait`. Do **not** use `baselineOnMigrate` — it would mark the database as version 1 and skip V1. |
| `Migration checksum mismatch for migration version N` | An applied migration file was edited | `git diff` / `git log` for the migration file | Restore the file (`git restore <file>`); put the change in a **new** migration |
| `Migration … failed! Changes successfully rolled back.` | An SQL error in a new migration; nothing from it was kept or recorded | `Message`, `Position` and `Line` in Flyway's error block | Fix the new migration (allowed: it was never applied) and restart |
| `SQL State 42703` … `column "Some Text" does not exist` | Text written in `"double quotes"` — SQL reads that as a column name | The values in the migration | Use `'single quotes'` for text values |
| `Found more than one migration with version N` | Two migration files share a version number (often after merging branches) | `Get-ChildItem src\main\resources\db\migration` | Renumber the migration that has **not** been applied anywhere shared |
| `Schema-validation: missing table […]` / `missing column […]` | An entity's `@Table` or `@Column` name does not match the schema | The entity's annotations vs `\d <table>` | Correct the entity — or, if the schema should change, add a migration |
| `No property '…' found for type 'AccountProductEntity'` (at startup) | A Spring Data method name has a typo, or uses a column name (`product_code`) instead of the Java field name (`productCode`) | The method name vs the entity's field names | Correct the method name |
| `Schema-validation: wrong column type encountered in column […]` | The Java type does not match the column type (e.g. `Integer` for `numeric`, `String` for `char(3)`) | The `found` / `expecting` parts of the message | Use the matching Java type, or `@JdbcTypeCode` for special SQL types |

## Health check results

| What you see | Meaning | First check | Fix |
|---|---|---|---|
| `/actuator/health` and `/actuator/health/readiness` return **503 DOWN**; `/actuator/health/liveness` returns **200 UP** | The application is alive but cannot reach the database | `docker compose ps` | Start the database; health returns to UP by itself |
| A health request takes about **30 seconds** before answering | HikariCP is waiting for a database connection (default connection timeout) | `docker compose ps` | Same as above |
| `/actuator/health` shows only `status` (no `components`) | Expected outside the `local` profile: `show-details: never` (ADR-010) | Active profile in the startup log | Use the `local` profile to see details |
| Any Actuator endpoint other than health returns **404** | Expected: deny by default (ADR-010) | — | Do not expose more endpoints without an ADR update and security rules |
| Startup log says `Exposing` more than **1** endpoint | Exposure was widened | `management.endpoints.web.exposure.include` in every YAML file | Restore `include: health` |

**Why "password authentication failed" can mean two different things:** PostgreSQL gives the same message whether the password is wrong or the user does not exist, so an attacker cannot learn which usernames are valid (user enumeration). The server log tells the two cases apart; the client never does.

> The messages above are PostgreSQL's, Flyway's, Hibernate's and the driver's standard messages. Confirm each one by running the Step 2.4 failure experiments, and update this table if your output differs.