# Learning Log 04 — Phase 0, Assignment 4: Database foundation

| Field | Value |
|-------|-------|
| Phase | 0 — Engineering workspace and Java refresh |
| Started | 2026-12-07 |
| Status | In progress — Steps 1–2 of 6 complete |


## Assignment 4 roadmap

| Step | What it delivers | Status |
|---|---|---|
| 1 | PostgreSQL in Docker | ✅ Done |
| 2 | Spring Boot connected to the database, password kept out of the repository | ✅ Done |
| 3 | First table created by a Flyway migration | Not started |
| 4 | Health check with Spring Boot Actuator | Not started |
| 5 | One sample REST endpoint with the API versioning convention | Not started |
| 6 | Phase 0 gate: clean-clone check and G0 quiz | Not started |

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