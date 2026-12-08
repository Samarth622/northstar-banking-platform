# Runbook: the application cannot connect to the local database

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

**Why "password authentication failed" can mean two different things:** PostgreSQL gives the same message whether the password is wrong or the user does not exist, so an attacker cannot learn which usernames are valid (user enumeration). The server log tells the two cases apart; the client never does.

> The messages above are PostgreSQL's and the driver's standard messages. Confirm each one by running the Step 2.4 failure experiments, and update this table if your output differs.