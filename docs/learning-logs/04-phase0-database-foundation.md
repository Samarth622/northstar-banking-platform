# Learning Log 04 — Phase 0, Assignment 4: Database foundation

| Field | Value |
|-------|-------|
| Phase | 0 — Engineering workspace and Java refresh |
| Started | 2026-12-07 |
| Status | In progress — Step 1 of 6 complete |


## Assignment 4 roadmap

| Step | What it delivers | Status |
|---|---|---|
| 1 | PostgreSQL in Docker | ✅ Done |
| 2 | Spring Boot connected to the database, password kept out of the repository | Not started |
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