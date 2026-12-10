# Learning Log 04 — Phase 0, Assignment 4: Database foundation

| Field | Value |
|-------|-------|
| Phase | 0 — Engineering workspace and Java refresh |
| Started | 2026-12-07 |
| Status | Complete — Phase 0 gate: passed |


## Assignment 4 roadmap

| Step | What it delivers | Status |
|---|---|---|
| 1 | PostgreSQL in Docker | ✅ Done |
| 2 | Spring Boot connected to the database, password kept out of the repository | ✅ Done |
| 3 | First table created by a Flyway migration | ✅ Done |
| 4 | Health check with Spring Boot Actuator | ✅ Done |
| 5 | One sample REST endpoint with the API versioning convention | ✅ Done |
| 6 | Phase 0 gate: clean-clone check and G0 quiz | ✅ Passed (see `docs/phase-reviews/phase-0-review.md`) |

---

## Step 1: PostgreSQL in Docker

| Field | Value |
|-------|-------|
| Branch | `feature/e00-docker-postgres` |
| Completed | 2026-12-07 |
| Time spent | Not recorded |

### 1.1 What I built

`docker-compose.yml` in the repository root:

```yaml
name: northstar

services:
  postgres:
    image: postgres:18.7
    environment:
      POSTGRES_DB: northstar
      POSTGRES_USER: northstar_app
      POSTGRES_PASSWORD: ${NORTHSTAR_DB_PASSWORD:?Set NORTHSTAR_DB_PASSWORD in your .env file}
    ports:
      - "127.0.0.1:5433:5432"
    volumes:
      - pgdata:/var/lib/postgresql
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U northstar_app -d northstar"]
      interval: 5s
      timeout: 3s
      retries: 10

volumes:
  pgdata:
```

- `.env.example` (committed) — the variable name with a fake value: `NORTHSTAR_DB_PASSWORD=change-me`.
- `.env` (local only, ignored by Git) — my real local password, generated randomly. Never shared or committed.

---

### 1.2 Concepts in my own words

**Why the database runs in Docker** — a locally installed database differs between machines (version, settings, password), which causes "works on my machine" problems. The blueprint (section 8.1) says the project must not depend on a locally installed PostgreSQL. A Compose file committed with the code gives every developer — and later the CI server — exactly the same database.

**Docker terms**

| Term | What it is | Java analogy |
|---|---|---|
| Image | A packaged, read-only template: PostgreSQL plus the minimal operating-system files it needs | A class |
| Container | A running instance of an image; can be created, stopped and deleted | An object made from the class |
| Registry | Where images are published; Docker Hub hosts the official `postgres` image | Maven Central |
| Port mapping | `host:container` — a port on my computer that leads to a port inside the container | |
| Volume | Storage managed by Docker that outlives the container | |
| Docker Compose | A YAML file describing which containers to run and how; one command starts them | Like `pom.xml`, but for running services |

On Windows, Docker Desktop runs Linux containers inside a lightweight Linux virtual machine (WSL 2). The command is `docker compose` (with a space); `docker-compose` with a hyphen is the retired version 1 tool.

**Images are cached; `--rm` removes containers** — the first `docker run hello-world` pulled the image from Docker Hub; the second used the cached copy. `--rm` deleted the container when it finished, so `docker images` still listed the image while `docker ps -a` showed no container.

**The port clash** — only one program can listen on a port. My local PostgreSQL already uses 5432, PostgreSQL's standard port. So the container is published on **5433** on my computer, while PostgreSQL inside the container still uses 5432. `Test-NetConnection localhost -Port <n> -InformationLevel Quiet` answers `True` (in use) or `False` (free).

**Infrastructure as code** — describing the database in a committed file instead of typing commands: the file is the documentation, it is reviewed like code, and every machine gets the same result.

**Pinning an exact image version** — `postgres:18.7`, not `postgres:18` or `postgres:latest`. Everyone runs exactly the same database, and an upgrade is a deliberate, reviewed one-line change (recorded in ADR-000).

**Why PostgreSQL 18.7 and not 19** — PostgreSQL 19 was released on 2026-11-19, only weeks before this step, and Flyway's support for it could not be confirmed. 18.7 is the newest patch of a major version that has had a year of fixes. PostgreSQL 19 is a review trigger in ADR-000.

**The PostgreSQL 18 volume path** — from version 18, the official image expects its volume at `/var/lib/postgresql`. Most tutorials still mount `/var/lib/postgresql/data`, which is correct only for 17 and older and can stop a version 18 container from starting. Lesson: check which version a tutorial targets.

**Keeping the password out of Git**

| File | Committed? | Contents |
|---|---|---|
| `docker-compose.yml` | Yes | Everything that is not secret; the password only as `${NORTHSTAR_DB_PASSWORD}` |
| `.env` | Never (ignored) | My real local password |
| `.env.example` | Yes | The same variable name with a fake value, so others know what to create |

Docker Compose reads `.env` from the project folder automatically and fills in each `${…}` placeholder. `git check-ignore -v .env` proves the file is ignored; `git check-ignore -v .env.example` must print nothing.

**Fail fast in Compose** — `${NORTHSTAR_DB_PASSWORD:?message}` stops Compose with my message if the variable is missing — the same fail-fast idea as Spring's startup validation.

**Binding to `127.0.0.1`** — `"127.0.0.1:5433:5432"` makes the database reachable only from my own computer, not from other machines on the same network (for example public Wi-Fi).

**Project name** — `name: northstar` fixes the names Compose uses for containers and volumes (`northstar_pgdata`), regardless of the folder name (mine contains a typo).

**Healthcheck and `--wait`** — Docker runs `pg_isready` inside the container every 5 seconds. `docker compose ps` shows `healthy` once the database accepts connections, and `docker compose up --wait` returns only then.

**`psql` and `docker compose exec`** — `psql` is PostgreSQL's command-line client and is already inside the container. `docker compose exec postgres <command>` runs a command inside the running service. Inside the container, `psql` connects through a local channel the image trusts, so it does not ask for a password; connections through the network port (which Spring Boot will use) do require it.

**Useful `psql` commands**

| Command | Shows |
|---|---|
| `SELECT version();` | The PostgreSQL version |
| `SHOW timezone;` | The database time zone (`Etc/UTC` — matching Northstar's UTC rule) |
| `\conninfo` | Current database and user |
| `\dt` | Tables |
| `\q` | Quit |

**Container lifetime vs data lifetime**

| Command | Container | Data in the volume |
|---|---|---|
| `docker compose up --wait` | Created if needed, started, waits for healthy | Kept |
| `docker compose stop` / `start` | Stopped / started, not deleted | Kept |
| `docker compose down` | Deleted | **Kept** |
| `docker compose down -v` | Deleted | **Deleted** |

The volume — not the container — is what makes the data last.

**Flyway owns the schema** — the `volume_test` table was the only table I will ever create by hand. From Step 3, every table is created by a reviewed Flyway migration (blueprint guardrail).

---

### 1.3 My environment

| Tool | Version / state |
|---|---|
| Docker Engine | 29.9.3 |
| Docker Compose plugin | 5.7.1 |
| WSL | `docker-desktop` distribution on version 2 |
| Local PostgreSQL | Installed as a Windows service on port 5432 — kept running |
| Port 5433 | Free — used for the Docker database |

---

### 1.4 Decisions

| Decision | Choice | Why | Recorded in |
|---|---|---|---|
| PostgreSQL version | `postgres:18.7`, exact tag | Mature, supported by the tools; reproducible | ADR-000 |
| Port clash | Option A: publish on 5433 | No admin rights; local PostgreSQL keeps working | This log, README |
| Network exposure | Bind to `127.0.0.1` only | Not reachable from other machines | `docker-compose.yml` |
| Password | Only in `.env`, ignored by Git | Blueprint 8.3: no secrets in committed files | `.env.example`, README |
| Data storage | Named volume at `/var/lib/postgresql` | Survives container deletion; correct path for 18+ | `docker-compose.yml` |

---

### 1.5 Daily commands

```powershell
docker compose up --wait          # start the database (Docker Desktop must be running)
docker compose ps                 # status and health
docker compose logs postgres      # database log
docker compose stop               # stop at the end of the day (data kept)
docker compose down               # remove the container (data kept)
docker compose exec postgres psql -U northstar_app -d northstar   # open psql
```

`docker compose down -v` **deletes all data** — only when I deliberately want an empty database.

---

### 1.6 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 1.1 | `docker version` | Client and Server sections | ✅ Observed: Engine 29.9.3 |
| 1.1 | `docker compose version` | Compose plugin installed | ✅ Observed: 5.7.1 |
| 1.1 | `wsl --list --verbose` | `docker-desktop` on version 2 | ✅ Observed: version 2 |
| 1.1 | `hello-world` twice | First run pulls the image; second uses the cache | ✅ Observed |
| 1.1 | `docker images`, `docker ps -a` | Image listed; no container (removed by `--rm`) | ✅ Observed: image kept, no container |
| 1.2 | `Test-NetConnection` on 5432 and 5433 | 5432 `True` (local PostgreSQL); 5433 `False` (free) | ✅ Observed (reported as expected) |
| 1.2 | `git check-ignore -v .env` | Prints the ignoring rule | ✅ Observed: rule printed |
| 1.2 | `git check-ignore -v .env.example` | Prints nothing | ✅ Observed after fixing (see mistakes) |
| 1.2 | `docker compose config --quiet` | No output — file valid | ✅ Observed: no output |
| 1.2 | Same, with `.env` renamed | Error ending in my message `Set NORTHSTAR_DB_PASSWORD in your .env file` | ✅ Observed: message about the `.env` file |
| 1.2 | `docker compose config --images` | `postgres:18.7` | ✅ Observed: `postgres:18.7` |
| 1.2 | `git status` | `docker-compose.yml` and `.env.example` untracked; `.env` absent | ✅ Observed after fixing (see mistakes) |
| 1.3 | `docker compose up --wait` | Pulls the image, returns when healthy | ✅ Observed (reported as expected) |
| 1.3 | `docker compose ps` | STATUS includes `healthy`; PORTS `127.0.0.1:5433->5432/tcp` | ✅ Observed (reported as expected) |
| 1.3 | `docker compose logs postgres` | `database system is ready to accept connections` | ✅ Observed (reported as expected) |
| 1.3 | `SELECT version();` | Starts with `PostgreSQL 18.7` | ✅ Observed (reported as expected) |
| 1.3 | `SHOW timezone;` | `Etc/UTC` | ✅ Observed (reported as expected) |
| 1.3 | `\dt` | No tables | ✅ Observed (reported as expected) |
| 1.3 | A: `stop`, `start` | Row still there | ✅ Observed (reported as expected) |
| 1.3 | B: `down`, `up --wait` | Container deleted; volume `northstar_pgdata` kept; row still there | ✅ Observed (reported as expected) |
| 1.3 | C: `down -v`, `up --wait` | Volume deleted; error `relation "volume_test" does not exist` | ✅ Observed (reported as expected) |

---

### 1.7 Answers to the thinking questions

**Why not just use my local PostgreSQL?** Its version, settings and password exist only on my machine and are undocumented. The Compose file makes the database identical and documented for everyone.

**Why an exact image version?** So every machine runs the same database, and upgrades are deliberate and reviewed.

**Why bind to `127.0.0.1`?** A database reachable from the network is an unnecessary risk, even with synthetic data.

**`down` vs `down -v`:** `down` deletes the container but keeps the data in the named volume; `down -v` deletes the volume too, so all data is lost.

**Why didn't `psql` inside the container ask for a password?** It connected through the container's local channel, which the official image trusts. Network connections — like Spring Boot's — need the password.

---

### 1.8 Mistakes I made and what they taught me

1. **I could not interpret the `Get-NetTCPConnection` output.** `Test-NetConnection … -InformationLevel Quiet` answers simply `True` or `False`. Lesson: pick the diagnostic command whose output answers the exact question.
2. **`.env.example` did not appear in `git status` at first.** Fixed before committing. Lesson: `git status` must list every file I expect to commit — not only exclude the secrets.
3. **Trap avoided: the PostgreSQL 18 volume path.** Most tutorials mount `/var/lib/postgresql/data`, which is wrong for 18+. Lesson: check which version a tutorial was written for.

---

### 1.9 Open questions

- How will Spring Boot read the password from `.env`? *(Step 2.)*
- Spring Boot can start Docker Compose automatically (`spring-boot-docker-compose`). Helpful, or too much hidden magic while learning?
- What are the trade-offs between the Debian-based and Alpine-based `postgres` images?
- How will automated tests get a database? *(Phase 2: Testcontainers.)*
- When is the right time to move to PostgreSQL 19? *(ADR-000 review trigger.)*

---

### 1.10 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] Why the database runs in Docker, not as a local install
- [ ] Image vs container vs volume, with the Java analogy
- [ ] Port mapping, the 5432 clash and why I chose 5433
- [ ] Why the image version is pinned, and why 18.7 instead of 19
- [ ] The PostgreSQL 18 volume path trap
- [ ] How the password stays out of Git (`.env`, `.env.example`, `.gitignore`)
- [ ] What `:?` does in the Compose file
- [ ] Why the port is bound to `127.0.0.1`
- [ ] What the healthcheck and `--wait` do
- [ ] What `stop`, `down` and `down -v` do to the container and to the data

---

## Step 2: Connect Spring Boot to the database

| Field | Value |
|-------|-------|
| Branch | `feature/e00-database-connection` |
| Completed | 2026-12-08 |
| Time spent | Not recorded |

### 2.1 What I built

- `pom.xml`: `spring-boot-starter-jdbc` and the PostgreSQL driver (`runtime` scope); `-Duser.timezone=UTC` for `spring-boot:run` (`jvmArguments`) and for tests (Surefire `argLine`).
- `application-local.yml` and `src/test/resources/application-test.yml`: URL and username, the password as `${NORTHSTAR_DB_PASSWORD}`, imported from `.env`:

```yaml
spring:
  config:
    import: "optional:file:.env[.properties]"
  datasource:
    url: "jdbc:postgresql://localhost:5433/northstar"
    username: northstar_app
    password: "${NORTHSTAR_DB_PASSWORD}"
```

- `com.northstar.bank.config.DatabaseConnectionCheck` — a **temporary** startup check that runs `SELECT version()` and `SHOW timezone` with `JdbcClient` and logs the result. It will be deleted in Step 4, when the Actuator health check takes over.
- ADR-009 (the application runs in UTC) and the runbook `docs/runbooks/local-database-troubleshooting.md`.

---

### 2.2 Concepts in my own words

**JDBC and drivers** — JDBC (`java.sql`) is Java's standard API for SQL databases, made mostly of interfaces (`Connection`, `PreparedStatement`, `ResultSet`). Each vendor ships a driver that implements them. JDBC is the standard socket; the driver is the adapter for one database.

**Why the driver has `runtime` scope** — my code uses only the JDBC interfaces. With `runtime` scope the driver is present when the app runs but invisible to the compiler, so I cannot accidentally depend on PostgreSQL-specific classes.

**`DataSource` and connection pool** — opening a connection is slow (network, security handshake, password check). A pool keeps connections open and lends them out. Spring Boot's default pool is HikariCP, which arrived inside `spring-boot-starter-jdbc` without my asking for it.

**Why adding the starter broke startup** — the starter put JDBC classes on the classpath, so `DataSourceAutoConfiguration` **matched** and tried to build a pool, but had no URL: `Failed to configure a DataSource: 'url' attribute is not specified`. The same error as my very first project attempt.

**Spring's own properties** — `spring.datasource.url`, `.username` and `.password` are read by Spring Boot automatically.

**Anatomy of a JDBC URL** — `jdbc:postgresql://localhost:5433/northstar`: `jdbc:` (a JDBC connection), `postgresql:` (which driver — Spring Boot deduces the driver class from this), `//localhost:5433` (host and port), `/northstar` (database).

**Importing `.env` into Spring Boot** — Docker Compose reads `.env` automatically; Spring Boot does not. `spring.config.import: "optional:file:.env[.properties]"` loads it from the working directory; `[.properties]` tells Spring Boot the format because the file has no extension; `optional:` skips it if absent so servers can supply real environment variables instead. Real environment variables override imported files.

**Why the settings live in profiles** — `application.yml` ships everywhere; each environment supplies its own database. A side effect: starting **without** a profile now fails fast (no URL).

**Temporary trade-off for tests** — the `test` profile uses the same Docker database, so tests need Docker running and share data with local runs. Phase 2 replaces this with Testcontainers (a throwaway database per test run).

**Configured is not connected** — the pool opens connections lazily, the first time something asks for one. Before `DatabaseConnectionCheck`, the app started with no `HikariPool` lines at all — a wrong password would not have been noticed.

**`JdbcClient`** — Spring's compact API for SQL, auto-configured as a bean:

```java
jdbcClient.sql("SELECT version()").query(String.class).single();
```

`.single()` expects exactly one row and throws otherwise — fail fast instead of guessing.

**Never concatenate values into SQL** — always use parameters:

```java
jdbcClient.sql("SELECT * FROM customer WHERE email = :email").param("email", email);
```

A value passed as a parameter can never become SQL, which makes SQL injection impossible.

**The pool from PostgreSQL's side** — `pg_stat_activity` lists live connections. HikariCP's default keeps up to ten connections open and idle, even if the app ran only two queries. Ctrl+C shuts the pool down and closes them.

**Reading a stack trace** — three lines matter: the **first** line (what failed), the **first line from `com.northstar.bank`** (where our code was involved) and the **last `Caused by:`** (why).

---

### 2.3 Problem I hit: `invalid value for parameter "TimeZone": "Asia/Calcutta"`

**Symptom** — the first query failed at startup:

```
CannotGetJdbcConnectionException: Failed to obtain JDBC Connection
  at com.northstar.bank.config.DatabaseConnectionCheck.run(DatabaseConnectionCheck.java:24)
Caused by: org.postgresql.util.PSQLException: FATAL: invalid value for parameter "TimeZone": "Asia/Calcutta"
```

**Root cause — three things combined:**

1. Java on Windows maps "India Standard Time" to the **legacy** ID `Asia/Calcutta` (the current name is `Asia/Kolkata`, Log 02 C5) — a known OpenJDK bug.
2. The PostgreSQL JDBC driver asks the database to use the **JVM's default time zone** for each session.
3. The `postgres:18.7` image is built on a modern Linux without legacy zone aliases, so PostgreSQL rejects the name and refuses the connection.

**Fix** — run every JVM in UTC with `-Duser.timezone=UTC` (ADR-009): `jvmArguments` for `spring-boot:run`, Surefire `argLine` for tests, VM options in IntelliJ, and on the command line for `java -jar`. Afterwards the startup check logged `timezone=UTC`.

**Lessons**

- Fail-fast helped: the problem appeared at startup, with a precise reason, not during a customer request.
- My (and Claude's) prediction was wrong: we expected the app to *log* an India zone; the database *rejected* it instead. Experiments beat predictions.
- A dependency on "the machine's default time zone" is a hidden dependency on where the computer is. Northstar removes it.

---

### 2.4 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 2.1 | `dependency:tree` | PostgreSQL driver, HikariCP and `spring-jdbc` present | ✅ Observed (reported as expected) |
| 2.1 | Run with `local`, no settings | Fails: `Failed to configure a DataSource: 'url' attribute is not specified` | ✅ Observed (reported as expected) |
| 2.1 | `clean verify` | `contextLoads()` fails for the same reason | ✅ Observed (reported as expected) |
| 2.1 | `--debug` conditions report | `DataSourceAutoConfiguration matched` | ✅ Observed (reported as expected) |
| 2.2 | Run with `local` | Starts; no `HikariPool` lines — the pool is lazy | ✅ Observed (reported as expected) |
| 2.2 | Run without a profile | Fails: no URL | ✅ Observed (reported as expected) |
| 2.2 | `.env` renamed | Fails: `Could not resolve placeholder 'NORTHSTAR_DB_PASSWORD'` | ✅ Observed (reported as expected) |
| 2.2 | `clean verify` | Passes | ✅ Observed (reported as expected) |
| 2.2 | `git grep` for "password" | Only placeholders and `change-me` | ✅ Observed (reported as expected) |
| 2.3 | First run of `DatabaseConnectionCheck` | Expected an India zone in the log | ✅ Observed: **startup failed** — `invalid value for parameter "TimeZone": "Asia/Calcutta"` (see 2.3) |
| 2.3 | Run after the UTC fix | `Database connected \| PostgreSQL 18.7 … \| timezone=UTC`; `HikariPool` lines after `Started` | ✅ Observed (reported working) |
| 2.3 | `pg_stat_activity` while running, then after Ctrl+C | About ten idle connections; none after shutdown | ⏳ Not yet run |
| 2.3 | `clean verify` after the fix | Passes; the check also runs during the test | ✅ Observed (reported working) |
| 2.4 | A: database stopped | `Connection to localhost:5433 refused`, almost immediately | ⏳ Not yet run |
| 2.4 | A: `clean verify` with database stopped | Build fails — tests depend on Docker for now | ⏳ Not yet run |
| 2.4 | B: wrong password via environment variable | `password authentication failed for user "northstar_app"`; the environment variable beat `.env` | ⏳ Not yet run |
| 2.4 | B: Docker log | The failed login is recorded, with server-side detail | ⏳ Not yet run |
| 2.4 | C: port 5432 | Same message as B, from the local Windows PostgreSQL | ⏳ Not yet run |
| 2.4 | C: Docker log | No new line — a different server rejected us | ⏳ Not yet run |
| 2.4 | D: database `northstar_typo` | `database "northstar_typo" does not exist` | ⏳ Not yet run |

The diagnosis table from 2.4 is in `docs/runbooks/local-database-troubleshooting.md`.

---

### 2.5 Answers to the thinking questions

**Why is failing without a profile better than starting?** An app without a database cannot do its job; starting anyway would hide the mistake until a request fails.

**Why must the password never be in a profile file?** Profile files in `src/main/resources` are packed into the JAR and stored in Git history. The password comes from `.env` locally and from a real environment variable elsewhere.

**Why does PostgreSQL give the same message for a wrong password and an unknown user?** So that an attacker cannot discover which usernames exist (user enumeration) — the same reasoning as Northstar answering 404 instead of 403 for another customer's account (Log 02, E2). The server log tells them apart; the client never does.

---

### 2.6 Mistakes I made and what they taught me

1. **My project was running Spring Boot 4.2.0** (visible in the stack trace's jar names) while ADR-000 recorded 4.1.2. Lesson: versions change by decision, in their own pull request, with ADR-000 updated — never as a side effect.
2. **I skipped the 2.4 failure experiments** (marked ⏳). They are exactly the errors I will meet in real incidents; the runbook should be confirmed against my own output.

---

### 2.7 Open questions

- Should the application refuse to start if the JVM default zone is not UTC? (ADR-009 review.)
- How do Hikari's pool settings (`maximumPoolSize`, `connectionTimeout`) affect a busy banking API? (Phase 10 performance work.)
- How will Testcontainers give each test run its own database? (Phase 2.)
- When the first timestamp column is created (Step 3), which PostgreSQL type — `timestamptz` or `timestamp`? (Hint: an `Instant` is a moment.)

---

### 2.8 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] JDBC, drivers, and why the driver uses `runtime` scope
- [ ] What a connection pool is and why HikariCP keeps connections open
- [ ] Why adding the JDBC starter made startup fail, using the conditions report
- [ ] The four parts of a JDBC URL
- [ ] How the password travels from `.env` to Spring Boot without appearing in YAML
- [ ] Why a real environment variable overrides `.env`
- [ ] Why starting the app is not proof of connecting
- [ ] How `JdbcClient` runs a query, and why values are always passed as parameters
- [ ] How to read a stack trace in three lines
- [ ] Why `Asia/Calcutta` broke the connection, and why the fix is UTC
- [ ] What each error in the runbook means and what to check first

---

## Step 3: Flyway, and Hibernate validation

| Field | Value |
|-------|-------|
| Branch | `feature/e00-flyway` |
| Completed | 2026-12-09 |
| Time spent | Not recorded |

### 3.1 What I built

- `pom.xml`: `spring-boot-starter-flyway`, `flyway-database-postgresql` (`runtime`) and `spring-boot-starter-data-jpa`.
- `V1__create_account_products.sql` — the first real table, in the `product` module:

```sql
CREATE TABLE account_products (
    id                  BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_code        VARCHAR(40)   NOT NULL,
    name                VARCHAR(100)  NOT NULL,
    currency            CHAR(3)       NOT NULL,
    min_opening_amount  NUMERIC(19,2) NOT NULL,
    active              BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_account_products_product_code UNIQUE (product_code),
    CONSTRAINT ck_account_products_currency     CHECK (currency = 'INR'),
    CONSTRAINT ck_account_products_min_opening  CHECK (min_opening_amount >= 0)
);
```

- `V2__insert_basic_savings_product.sql` — reference data: `NRB_SAVINGS_BASIC`, "Northstar Basic Savings", INR, minimum opening amount 1000.00.
- `com.northstar.bank.product.infrastructure.AccountProductEntity` — an `@Immutable` JPA entity mapping the table.
- Base `application.yml`: `spring.jpa.hibernate.ddl-auto: validate` and `spring.jpa.open-in-view: false`.
- ADR-005 (Flyway owns schema migrations); ADR-000 updated for Spring Boot 4.2.0 and Flyway 12.11.0; runbook extended.

---

### 3.2 Concepts in my own words

**Why migrations** — the schema must be identical in every environment, and every change must be reviewed, ordered and applied exactly once. Hand-written SQL in `psql` is not repeatable; Hibernate's `update` guesses and is never reviewed.

**How Flyway works**

| Piece | Meaning |
|---|---|
| Migration scripts | SQL files in `src/main/resources/db/migration` (copied to `target/classes` by the build) |
| Naming | `V1__create_account_products.sql` — `V`, version, two underscores, description |
| `flyway_schema_history` | Flyway's table recording every applied migration: rank, version, description, script, checksum, installed by, installed on, execution time, success |
| At startup | Applies only new migrations, in version order |
| Lock | Flyway takes a PostgreSQL advisory lock while migrating, so only one instance migrates at a time |

**The golden rule** — an applied migration is never edited or deleted, because environments where it already ran will never run it again. The checksum detects edits: `Migration checksum mismatch … Applied to database … Resolved locally`. Corrections are new migrations — like ledger reversals. `repair` is for agreed emergencies only.

**Failed migrations roll back completely** — PostgreSQL runs schema changes inside a transaction, so a failing migration leaves nothing behind and is not recorded (`Changes successfully rolled back`). Such a migration may be fixed, because it was never applied.

**Startup order** — Spring Boot makes database beans wait for Flyway (`jdbcClient` depended on `flywayInitializer`), and Hibernate validates only after Flyway has migrated. On an empty database, the reverse order would always fail with "missing table".

**"Applied 1 migration"** — counts the migrations applied in *this* run; `now at version v2` is the current version. A run with nothing new says `Schema "public" is up to date. No migration necessary`.

**A clean database rebuilds itself** — after `docker compose down -v`, the tests' startup applied V1 and V2 in order. This is the Phase 0 gate requirement "Flyway creates schema on a clean database".

**Reference data vs test data** — products every environment needs belong in migrations; fake customers and transactions never do (they would reach production).

**Version clashes** — two branches each adding `V3__…` break startup once merged (more than one migration with version 3). Before merging, check the number is free and renumber the one that has not run anywhere shared. Timestamp versions make clashes rarer but can produce out-of-order migrations, which Flyway rejects by default.

**Designing the table**

| Choice | Why |
|---|---|
| `BIGINT GENERATED ALWAYS AS IDENTITY` | Database-generated keys; nobody can insert their own by accident |
| `UNIQUE (product_code)` | Blueprint 4.10 — enforced by the database even if Java has a bug |
| `CHECK (currency = 'INR')` | ADR-002 — INR only in the first release |
| `NUMERIC(19,2)` + `CHECK (>= 0)` | Money is never floating point; no negative minimum |
| `TIMESTAMPTZ` | An absolute moment, maps to `Instant`; plain `TIMESTAMP` behaves like `LocalDateTime` |
| Named constraints (`uq_…`, `ck_…`) | Errors name the exact rule that was broken |

**SQL quotes** — `'single quotes'` are text values; `"double quotes"` are identifiers (column or table names).

**Transactions** — `BEGIN` starts one, `COMMIT` makes the changes permanent, `ROLLBACK` undoes everything since `BEGIN`. After an error, PostgreSQL rejects every further command (`current transaction is aborted`) until `ROLLBACK` — so several changes succeed or fail together, which is exactly what money movement needs.

**JPA, Hibernate and Spring Data JPA** — JPA is the Java standard for mapping objects to tables; Hibernate implements it; Spring Data JPA adds repositories on top (Step 5).

**`ddl-auto` values**

| Value | Effect | Northstar |
|---|---|---|
| `create` / `create-drop` | Recreates tables, losing data | Never |
| `update` | Silently adds columns and tables; never renames or removes; not reviewed or recorded | Never |
| `validate` | Compares entities with the schema; refuses to start on a mismatch | Always |
| `none` | Nothing | Safe, but no check |

**`open-in-view: false`** — otherwise Spring keeps a database connection open for the whole web request, letting queries run while the response is built, hiding slow queries and holding pool connections longer.

**Entity rules**

- Entities live in the module's `infrastructure` package (blueprint 3.4).
- An entity cannot be a record: JPA needs a no-argument constructor (`protected`) and non-final fields that Hibernate fills in.
- Explicit `@Table`/`@Column` names, so renaming a Java field never silently changes the expected column.
- `@Immutable`: Hibernate never updates these rows — products are reference data managed by migrations.
- `@JdbcTypeCode(SqlTypes.CHAR)` for `CHAR(3)`; without it Hibernate expects `VARCHAR` and validation fails.
- Getters only, no setters.

---

### 3.3 Problems I hit

**1. `Found non-empty schema(s) "public" but no schema history table`**

- **Cause:** the database already held a table that Flyway had not created, so Flyway refused to take over.
- **Fix:** `docker compose down -v` and `docker compose up --wait`; Flyway then built everything.
- **Not** `baselineOnMigrate`: baseline is for adopting Flyway on an existing (legacy) database; it would have marked the database as version 1, skipped V1 and hidden the problem. Error messages suggest *a* way out, not always the right one.

**2. `SQL State 42703 … column "Northstar Basic Savings" does not exist`**

- **Cause:** the product name was written in double quotes, which SQL treats as a column name.
- **Fix:** single quotes for text values. V2 had been rolled back and never recorded, so editing it was allowed.
- **Reading Flyway's error block:** `SQL State` (standard error code), `Message` (the reason), `Position` (character in the statement), `Location` and `Line` (where).

---

### 3.4 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 3.1 | First start with V1 | Schema history created; V1 applied; Flyway before Tomcat | ✅ Observed after resetting the database (problem 1) |
| 3.1 | `\dt`, `\d account_products` | `account_products` and `flyway_schema_history`; columns and named constraints | ✅ Observed (reported working) |
| 3.1 | `BEGIN … ROLLBACK` | `count(*)` is 0 afterwards | ✅ Observed (reported working) |
| 3.1 | Constraint violations | Errors name `ck_…_currency`, `ck_…_min_opening`, `uq_…_product_code`; `current transaction is aborted` | ✅ Observed (reported working) |
| 3.1 | `clean verify` | `Schema "public" is up to date` | ✅ Observed (reported working) |
| 3.1 | Any "upgrade recommended" warning for PostgreSQL 18.7 | None expected | ⏳ Not recorded |
| 3.2 | Read `flyway_schema_history` | One row, V1, `northstar_app`, `success = t` | ✅ Observed (reported working) |
| 3.2 | Restart | No migration necessary; still one row | ✅ Observed (reported working) |
| 3.2 | `down -v`, then `clean verify` | Tests pass; V1 installed during the test run | ✅ Observed (reported working) |
| 3.2 | Broken V2 experiment | Migration failed, rolled back; no table, not recorded | ✅ Observed (reported working) |
| 3.3 | Edit applied V1 | `Migration checksum mismatch for migration version 1`; database still `varchar(100)` | ✅ Observed: checksum mismatch |
| 3.3 | `git restore` V1 | Starts again at v1 | ✅ Observed |
| 3.3 | Apply V2 | `Successfully applied 1 migration … now at version v2` | ✅ Observed (after problem 2) |
| 3.3 | Product row and history | One product; two history rows in order | ✅ Observed: V1 then V2 |
| 3.3 | `down -v`, then `clean verify` | Both migrations applied in order | ✅ Observed |
| 3.4 | Start with JPA | Flyway first, then `Initialized JPA EntityManagerFactory` | ⏳ Order not confirmed — I predicted Hibernate first (wrong) |
| 3.4 | `@Column(name = "product_cod")` | `Schema-validation: missing column [product_cod]` | ⏳ Validate message not recorded |
| 3.4 | `Integer minOpeningAmount` | `wrong column type … found [numeric], but expecting [integer]` | ⏳ Validate message not recorded |
| 3.4 | `@Table(name = "account_product")` | `Schema-validation: missing table [account_product]` | ⏳ Validate message not recorded |
| 3.4 | No `@JdbcTypeCode(SqlTypes.CHAR)` | Wrong column type: `char`/`bpchar` found, `varchar` expected | ✅ Observed: Hibernate expected `varchar` |
| 3.4 | `ddl-auto: update` with `product_cod` | Starts; adds a new column beside `product_code`; nothing reviewed or recorded | ✅ Observed: new column created without review |

---

### 3.5 Answers to the thinking questions

**Why migrate before Hibernate validates?** On an empty database, validation would find no tables. Spring Boot runs Flyway first, then Hibernate checks the result.

**Why is `update` forbidden?** It changes the schema without review or history, never renames or removes anything (leaving orphaned columns and tables), cannot migrate data, and lets environments drift apart.

**Why never edit an applied migration?** Environments where it ran will never run it again, so their schemas would silently differ from new ones. The checksum turns that into a startup error.

**How to avoid version clashes?** Check the number is free on `main` before merging; renumber the migration that has not run anywhere shared.

---

### 3.6 Mistakes I made and what they taught me

1. **I left a table in the database from earlier experiments**, so Flyway refused to start. Lesson: the database belongs to Flyway; experiments go inside `BEGIN … ROLLBACK`.
2. **I wrote text in double quotes** in V2. Lesson: in SQL, single quotes are values, double quotes are names.
3. **I misread "applied 1 migration"** as the current version. Lesson: it counts this run's migrations; "now at version" is the state.
4. **I predicted Hibernate runs before Flyway.** The opposite is true and necessary. Lesson: check predictions against the log.
5. **I recorded what `update` did but not the `validate` messages** (marked ⏳).

---

### 3.7 Open questions

- How are large tables changed without downtime (expand-and-contract migrations)? (Phase 10–11.)
- Should migrations run at application startup or as a separate deployment step? (ADR-005 review trigger.)
- How will tests verify migrations against a throwaway database? (Phase 2, Testcontainers.)
- When does an entity need `@Version` for optimistic locking? (Phase 4 accounts, Phase 6 transfers.)

---

### 3.8 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] Why schema changes go through migrations, not `psql` or `ddl-auto=update`
- [ ] How Flyway decides what to apply, using `flyway_schema_history`
- [ ] The golden rule, the checksum, and when `repair` is acceptable
- [ ] Why a failed migration on PostgreSQL leaves nothing behind
- [ ] Why Flyway runs before Hibernate, and why database beans wait for it
- [ ] Why `baselineOnMigrate` was the wrong fix
- [ ] Reference data vs test data
- [ ] How to avoid and resolve a migration version clash
- [ ] Each column and constraint choice in `account_products`
- [ ] SQL single vs double quotes
- [ ] `BEGIN`, `COMMIT`, `ROLLBACK`, and an aborted transaction
- [ ] The `ddl-auto` values, and why Northstar uses `validate`
- [ ] Why an entity is not a record, and what `@Immutable` and `@JdbcTypeCode` do

---

## Step 4: The health check

| Field | Value |
|-------|-------|
| Branch | `feature/e00-health-check` |
| Completed | 2026-12-09 |
| Time spent | Not recorded |

### 4.1 What I built

- `pom.xml`: `spring-boot-starter-actuator`.
- Base `application.yml`:

```yaml
management:
  endpoints:
    access:
      default: none
    web:
      exposure:
        include: health
  endpoint:
    health:
      access: read-only
      show-details: never
      probes:
        enabled: true
      group:
        readiness:
          include: readinessState,db
```

- `application-local.yml`: `management.endpoint.health.show-details: always`.
- Removed the temporary `DatabaseConnectionCheck`; the `db` health indicator replaces it.
- ADR-010 (health checks and Actuator exposure); runbook and README updated.

---

### 4.2 Concepts in my own words

**Why a health endpoint** — the startup check looked at the database once and only wrote a log line. Load balancers, container platforms and monitoring need to ask "are you healthy?" at any moment, over HTTP.

**Actuator and health indicators** — Actuator adds production-ready endpoints. `/actuator/health` combines indicators: `db` (borrows a pooled connection and validates it), `diskSpace`, `ping`. Spring Boot adds `db` automatically because a `DataSource` exists.

**HTTP status follows health** — `UP` answers `200`; `DOWN` answers `503`. The response uses an Actuator-specific JSON media type.

**Reacting to failure vs crashing** — when the database went down while the app was running, the app stayed up, reported `503 DOWN`, and returned to `200 UP` by itself once the database came back. At startup, by contrast, the app cannot start without the database (Flyway must migrate first).

**Why a health request can be slow** — with the database down, HikariCP waits up to its connection timeout (30 seconds by default) before giving up.

**Health details** — details reveal the database product, the validation method, and disk size, free space and path: useful to developers and to attackers. `show-details`: `never` (base, every environment), `always` (`local` only), `when-authorized` (staff, from Phase 1).

**Liveness vs readiness**

| | Liveness — "are you alive?" | Readiness — "can you serve requests now?" |
|---|---|---|
| If DOWN | The platform restarts the instance | The load balancer stops routing traffic to it |
| Includes the database? | No | Yes (Northstar needs it for almost every request) |
| Endpoint | `/actuator/health/liveness` | `/actuator/health/readiness` |

With the database in liveness, an outage would restart every instance again and again (a **restart storm**), fixing nothing and adding load when the database recovers. During a graceful shutdown, readiness goes DOWN first so traffic can drain.

**Two locks on Actuator** — **access** decides whether an endpoint exists and what it may do (`none`, `read-only`, `unrestricted`); **exposure** decides whether it is reachable over HTTP. Northstar denies by default on both. Even when `env` was added to the exposure list by mistake, it stayed unreachable, because access was `none` — defense in depth. Spring Security will add a third lock in Phase 1.

**What one exposed endpoint leaks** — `/actuator/env/NORTHSTAR_DB_PASSWORD` showed that the property exists and that it is loaded from `.env`, even with the value masked; `show-values: always` revealed the password itself.

**Explicit beats default** — defaults can change between versions and are invisible in reviews; writing `include: health` makes the decision reviewable.

**Unknown properties are ignored silently** — a typo in a property name has no effect and gives no warning, so every security setting needs a test that proves it works (Step 4.3, Check D).

---

### 4.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 4.1 | Startup log | `Exposing 1 endpoint beneath base path '/actuator'` | ✅ Observed (reported as expected) |
| 4.1 | `GET /actuator` | Links for health only | ✅ Observed (reported as expected) |
| 4.1 | `GET /actuator/health` | `200`, Actuator JSON media type, `{"status":"UP"}` | ✅ Observed (reported as expected) |
| 4.1 | `GET /actuator/env` | `404` | ✅ Observed (reported as expected) |
| 4.1 | Database stopped while running | App stays up; `503 DOWN`, possibly after ~30 s; Hikari warnings; back to `200 UP` after restart | ✅ Observed (reported as expected) |
| 4.2 | Health with details (`local`) | Components `db`, `diskSpace`, `ping`, `livenessState`, `readinessState`; `db` shows the database product | ✅ Observed (reported as expected) |
| 4.2 | `show-details=never` from the command line | Only the status (and the group names) | ✅ Observed (reported as expected) |
| 4.2 | Liveness and readiness | Liveness: `livenessState`; readiness: `readinessState` and `db` | ✅ Observed (reported as expected) |
| 4.2 | Database stopped | Liveness `200 UP`; readiness `503 DOWN`; overall `503 DOWN` | ✅ Observed (reported as expected) |
| 4.3 | Expose `env` | Password property masked; sources show `.env` | ✅ Observed (reported as expected) |
| 4.3 | `show-values: always` | Real password visible (not recorded anywhere) | ✅ Observed (reported as expected) |
| 4.3 | Lockdown | Index lists only health; readiness `200 UP` | ✅ Observed (reported as expected) |
| 4.3 | Expose `env` again after lockdown | Still `404` — access lock holds | ✅ Observed (reported as expected) |
| 4.4 | After removing `DatabaseConnectionCheck` | App starts; no `Database connected` line; readiness `UP`; tests pass | ✅ Verified before merging |

---

### 4.4 Answers to the thinking questions

**Which behaviour helps a load balancer more — crashing or reporting?** Reporting. A crashed instance cannot recover by itself; an instance reporting `503` is taken out of rotation and put back automatically when it is healthy.

**What would an attacker learn from health details?** The database product and how connections are validated, the disk layout and path, and free space — enough to narrow an attack.

**Why must the database stay out of liveness?** A shared database outage would make the platform restart every instance repeatedly, which cannot fix the database and creates a reconnection surge when it recovers.

---

### 4.5 Mistakes I made and what they taught me

1. **I reported every check as "working as expected" without the actual output.** The results are probably right, but my learning log has expected outputs where my own evidence should be. Lesson: paste at least the status line of each `curl` — evidence is what makes a log trustworthy.

---

### 4.6 Open questions

- How will Spring Security protect Actuator, and which role may see health details? (Phase 1.)
- Should management endpoints use a separate port (`management.server.port`)? (Phase 11.)
- How should probe timeouts relate to HikariCP's connection timeout? (Phase 10–11.)
- Which metrics should Northstar publish, and how are they exposed safely? (Phase 11.)

---

### 4.7 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] Why a health endpoint is better than a one-time startup check
- [ ] What health indicators are and where `db` comes from
- [ ] How `UP`/`DOWN` map to HTTP status codes
- [ ] Why the app stays up when the database fails at runtime but cannot start without it
- [ ] Why a health request can take 30 seconds
- [ ] What `show-details` reveals and Northstar's policy for it
- [ ] Liveness vs readiness, and why the database is only in readiness
- [ ] What a restart storm is
- [ ] Access vs exposure, and why Northstar uses both
- [ ] What `env` revealed, even with values masked
- [ ] Why unknown property names are dangerous for security settings

---

## Step 5: The first REST endpoint

| Field | Value |
|-------|-------|
| Branch | `feature/e00-products-endpoint` |
| Completed | 2026-12-10 |
| Time spent | Not recorded |

### 5.1 What I built

| Layer | Package | Classes |
|---|---|---|
| Contract | `docs/api` | `products-v1.md` — written and committed before any code |
| api | `com.northstar.bank.product.api` | `ProductController`, `ProductResponse`, `ProductListResponse` |
| application | `com.northstar.bank.product.application` | `ProductCatalogService`, `ProductSummary` |
| infrastructure | `com.northstar.bank.product.infrastructure` | `AccountProductRepository` (read-only), `AccountProductEntity` (Step 3) |
| shared | `com.northstar.bank.shared.error` | `ResourceNotAvailableException`, `ApiExceptionHandler` |

Endpoints: `GET /api/v1/products` and `GET /api/v1/products/{productCode}`. Configuration: `spring.mvc.problemdetails.enabled: true` (base); `logging.level.org.hibernate.SQL: debug` (`local` only).

```json
{
  "items": [
    {
      "productCode": "NRB_SAVINGS_BASIC",
      "name": "Northstar Basic Savings",
      "currency": "INR",
      "minOpeningAmount": "1000.00"
    }
  ]
}
```

---

### 5.2 Concepts in my own words

**Contract-first** — the API contract (URLs, JSON shapes, status codes, errors) is a promise to clients; changing it breaks them. It is designed and reviewed before the code, and committed separately.

**Design decisions**

| Decision | Why |
|---|---|
| `/api/v1/products` | `/api` separates the business API from `/actuator`; `v1` is the major version; plural noun, no verbs |
| `productCode`, never the database `id` | Stable across environments (IDs were regenerated after `down -v`, the code was not) and does not reveal internal details |
| `{"items": [...]}` envelope | An object can gain fields later (`nextCursor`) without breaking clients; a bare array cannot |
| Money as `"1000.00"` with `currency` | Clients parse JSON numbers as floating point (`0.1 + 0.2`), and numbers lose their scale (`1000.00` → `1000`) |
| Only code, name, currency, amount | Everything exposed must be supported forever; `id`, `active`, `createdAt` are internal |
| Inactive or unknown → same 404 | Reveals nothing about withdrawn products |
| Empty catalogue → `200` with `[]` | The collection exists; `404` means the URL does not exist |
| Not paginated (documented exception) | Small, bounded reference data; the envelope keeps pagination possible |

**Compatibility** — adding optional fields or endpoints is fine in v1. Renaming, removing or changing a field's type is breaking: either add the new field beside the old one and deprecate, or publish `/api/v2` while v1 keeps working.

**Layer responsibilities**

| Layer | Job | Never |
|---|---|---|
| api | URLs, status codes, JSON, money formatting | Business rules; returning entities |
| application | The use case, inside a transaction | HTTP or JSON concerns |
| infrastructure | Entity and repository | Being called directly by a controller |

**Spring Data derived queries** — the repository is an interface; Spring generates the implementation at startup and reads method names as queries (`findByActiveTrueOrderByProductCodeAsc` → `WHERE active ORDER BY product_code`). Names use **Java field names**, not column names; mistakes fail at startup.

**Read-only repository** — extending `Repository<…>` instead of `JpaRepository<…>` exposes only the declared methods: no `save`, no `delete`. The application cannot change reference data.

**`@Transactional(readOnly = true)`** on the service — the application layer owns the transaction (blueprint 3.5); read-only skips Hibernate's change checks and rejects accidental writes. It works through Spring's proxy. Import Spring's annotation (`org.springframework.transaction.annotation`), not `jakarta.transaction`, which has no `readOnly`.

**Mapping inside the transaction** — the service returns `ProductSummary` records, so the controller never sees a JPA entity, and nothing tries to load lazily after the transaction has ended (`open-in-view: false`).

**DTOs** — records whose components are exactly the contract's fields. `setScale(2, RoundingMode.UNNECESSARY)` asserts two decimals (throws instead of rounding); `toPlainString()` avoids scientific notation; `List.copyOf` in a compact constructor keeps the list immutable.

**Controller annotations** — `@RestController` (return values become JSON), `@RequestMapping` (base path), `@GetMapping` (method and sub-path), `@PathVariable` (a URL segment as a parameter).

**HTTP details** — `405 Method Not Allowed` comes with an `Allow` header listing permitted methods. `Keep-Alive` / `Connection` mean the TCP connection is reused (HTTP/1.1 persistent connections).

**Transaction isolation** — an uncommitted change is visible only inside its own transaction; the application's connections did not see an uncommitted `UPDATE`. Without isolation, others could see a transfer's debit before its credit — money that seems to vanish.

**Problem Details (RFC 9457)** — one error shape for every client: `type`, `title`, `status`, `detail`, `instance`, content type `application/problem+json`. `spring.mvc.problemdetails.enabled` makes Spring's own errors use it; Spring Boot already hides stack traces and exception messages by default.

**Central error handling** — `ResourceNotAvailableException` (unchecked) plus one `@RestControllerAdvice` that turns it into a 404 with the stable `code` `RESOURCE_NOT_AVAILABLE`. They live in `shared.error` because "not available" means the same in every module; `shared` stays tiny. The exception message reaches clients, so it never echoes input or internal details.

**SQL injection is impossible with parameters** — the product code `NRB' OR '1'='1` returned a normal 404: Spring Data sends the value separately (a `?` in the SQL), so it can never become part of the SQL.

**SQL logging** — `org.hibernate.SQL: debug` only in `local`: in shared environments it is noisy and can expose personal data.

---

### 5.3 Experiments

| Mini-step | Experiment | Expected behaviour | Result |
|---|---|---|---|
| 5.2 | Start with the repository and service | Starts; Spring generates the repository and checks method names | ✅ Implied (5.3 worked) |
| 5.2 | Typo `findByActivTrue…` | Fails at startup: `No property 'activ' found …`, with a suggestion | ⏳ Not recorded |
| 5.2 | Column name `findByProduct_code…` | Fails at startup: `_` read as a nested property (`product`) | ⏳ Not recorded |
| 5.3 | `GET /api/v1/products` | `200`, `application/json`, body exactly as the contract | ✅ Observed |
| 5.3 | SQL log | One `select … where … active … order by … product_code` per request | ✅ Observed |
| 5.3 | Browser | JSON shown | ⏳ Not recorded |
| 5.3 | `POST /api/v1/products` | `405`, `Allow: GET` | ⏳ My result showed `200` — the request most likely went out as a `GET` |
| 5.3 | `GET /api/v1/productz` | `404`, Spring Boot's own error JSON | ⏳ My result showed `200` — the URL most likely lacked the `z` |
| 5.3 | Uncommitted `UPDATE … active = false` | Product still listed — isolation | ✅ Observed |
| 5.4 | Errors before Problem Details | `405`/`404` with `timestamp`, `status`, `error`, `path` | ⏳ Not recorded |
| 5.4 | Errors after Problem Details | `application/problem+json` with `type`, `title`, `status`, `detail`, `instance` | ⏳ Not recorded |
| 5.4 | `GET /api/v1/products/NRB_SAVINGS_BASIC` | `200`, single-product example | ⏳ Not recorded |
| 5.4 | `GET /api/v1/products/NRB_UNKNOWN` | `404` Problem Details with `code: RESOURCE_NOT_AVAILABLE`, matching the contract | ✅ Observed |
| 5.4 | Lower-case code | `404` (codes are case-sensitive) | ✅ Observed |
| 5.4 | `NRB' OR '1'='1` | `404`; SQL shows `?` | ✅ Observed: `404` (SQL log not recorded) |
| 5.4 | Amount as `BigDecimal` | Raw JSON `1000.00`; PowerShell reads `1000` | ⏳ Not recorded |
| 5.4 | Browser console | `1000` and `0.30000000000000004` | ⏳ Not recorded |

---

### 5.4 Answers to the thinking questions

**Why return `ProductSummary`, not the entity?** Layer boundaries (the controller never depends on persistence) and safety (no lazy loading after the transaction ends with `open-in-view: false`).

**What if `jakarta.transaction.Transactional` were imported?** No `readOnly` option exists there, so the read-only hint and its protection would be lost.

**Why is isolation essential for a bank?** Partial work (a debit without its credit) must never be visible to anyone; only committed, complete changes are.

---

### 5.5 Mistakes I made and what they taught me

1. **My first answers on the contract were incomplete** — "JSON is best practice" missed extensibility; "security" missed stability; v2 was about breaking clients, not about problems. Lesson: for every design choice, name the concrete failure it prevents.
2. **Two error checks returned `200`** because the request differed from the instructions (method or URL). Lesson: copy commands exactly, and read the status line first.
3. **Several checks are marked ⏳**, including the money-as-number proof.

---

### 5.6 Open questions

- Unexpected exceptions still use Spring Boot's default error body. Add a catch-all `INTERNAL_ERROR` handler that logs the exception and returns a `traceId` (with observability, Phase 11, or earlier).
- Spring Framework 7 has built-in API versioning; is it better than a path prefix for Northstar?
- Generate an OpenAPI document from the code and keep it in sync (blueprint 6.10).
- Are products public, or only for authenticated customers? (Phase 1.)
- How are controllers tested without a running server? (Phase 2: MockMvc.)

---

### 5.7 Explain-back check

Tick only when you can explain it out loud without notes.

- [ ] Why the contract is written and reviewed before the code
- [ ] Each design decision in the products contract, and the failure it prevents
- [ ] Two reasons money is a JSON string
- [ ] Which API changes are breaking, and how to handle them
- [ ] What each layer does and must never do
- [ ] How Spring Data turns a method name into SQL, and why names are Java field names
- [ ] Why the repository extends `Repository`, not `JpaRepository`
- [ ] What `@Transactional(readOnly = true)` does, and which import to use
- [ ] Why the service maps to `ProductSummary` inside the transaction
- [ ] What `setScale(2, UNNECESSARY)` and `toPlainString()` protect against
- [ ] Transaction isolation, with the debit/credit example
- [ ] Problem Details, the stable `code`, and why the detail never echoes input
- [ ] Why the SQL injection attempt failed

---

## Step 6: The Phase 0 gate

| Field | Value |
|-------|-------|
| Branch | `docs/e00-phase0-gate` |
| Completed | 2026-12-10 |
| Release | `v0.1.0` |

### 6.1 The clean-clone check

**Why** — my own folder hides helpers a new teammate does not have (`.env`, `target/`, IDE settings, a migrated database). The honest test is to clone into a new folder and follow only the README.

**Two Docker traps**

- `name: northstar` makes every folder share one container and volume, so the old database had to be removed first (`docker compose down -v`) or the clone would reuse it.
- `POSTGRES_PASSWORD` is applied only when an empty volume is first initialized; changing `.env` later changes nothing. After the check, the clone's volume was removed so my original password works again.

**Result** — all G0 build, start, migration, health and endpoint checks self-reported as passing; no README gaps reported; output not recorded.

### 6.2 Index refresh

**Index** — a separate sorted structure (usually a B-tree) pointing to rows, so PostgreSQL can jump to matching rows (index scan) instead of reading every row (sequential scan). It speeds reads but costs time on every write and disk space — so index only for known queries and validate with `EXPLAIN (ANALYZE, BUFFERS)` (blueprint 4.10).

**Automatic indexes** — every primary key and every `UNIQUE` constraint gets one (`account_products_pkey`, `uq_account_products_product_code`).

**`EXPLAIN`** — shows the planned access path with estimated costs; `ANALYZE` runs the query and adds actual time and rows; `BUFFERS` adds pages read.

**The planner chooses by estimated cost** — on a one-row table, a sequential scan is cheaper than an index, so an existing index is ignored.

| Experiment (inside `BEGIN … ROLLBACK`) | Expected | Result |
|---|---|---|
| `\d account_products` | Two indexes: primary key and `uq_account_products_product_code` | ⏳ Not recorded |
| Lookup by code on one row | `Seq Scan` | ⏳ Not recorded |
| 100,000 synthetic rows, lookup by code | `Index Scan`, well under 1 ms | ⏳ Not recorded |
| Same rows, lookup by name | `Seq Scan`, about 99,999 rows removed by filter | ⏳ Not recorded |
| `CREATE INDEX` on name, same lookup | `Index Scan`, much faster | ⏳ Not recorded |
| `ROLLBACK` | Rows and index gone — even schema changes roll back | ⏳ Not recorded |

**Design answers**

- Not every column gets an index: each index slows every write, takes space, and helps only queries that use it.
- "An account's transactions, newest first" needs a composite index `(account_id, created_at DESC)`.
- An index on `active` is not worth it when almost every product is active: it would not narrow the search.

### 6.3 The G0 quiz and written explanations

| Part | Result |
|---|---|
| Quiz (15 questions, pass mark 12) | ✅ 13/15 — passed |
| Written: dependency injection, bean lifecycle, configuration properties, database transaction | ✅ Completed (self-reported); text not recorded here |

### 6.4 Gate result

**Passed.** Code requirements are met (self-reported) and the G0 quiz scored 13/15 against a pass mark of 12. The open actions (A2–A4) and the retrospective are in `docs/phase-reviews/phase-0-review.md`.

---

## Assignment 4 summary

| Step | Delivered |
|---|---|
| 1 | PostgreSQL 18.7 in Docker Compose, localhost-only on 5433, password in `.env` |
| 2 | JDBC connection, password imported from `.env`, JVM in UTC (ADR-009), runbook |
| 3 | Flyway V1/V2, `account_products` with named constraints, JPA entity, `ddl-auto=validate` (ADR-005) |
| 4 | Actuator health with liveness/readiness, deny-by-default exposure (ADR-010) |
| 5 | Contract-first `GET /api/v1/products` and `/{productCode}`, Problem Details |
| 6 | Clean-clone check, index refresh, G0 gate passed (quiz 13/15), `v0.1.0` |