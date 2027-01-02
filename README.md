# Northstar Banking Platform

Backend platform for **Northstar Retail Bank (NRB)**, a fictional retail bank, built as a learn-before-build Java and Spring Boot capstone project.

> **Educational simulator — synthetic data only.** This is not a real bank and not a production banking system only for eduaction purpose. See the [disclaimer](#disclaimer).

## What this project is

Northstar simulates the core customer and operational journeys of a retail bank. The goal is not a large number of endpoints but getting the hard parts right:

- secure authentication and authorization, including server-side resource ownership checks;
- customer onboarding with a simulated KYC workflow;
- savings account lifecycle;
- a double-entry, append-only ledger as the financial source of truth;
- idempotent, concurrency-safe internal transfers;
- maker-checker staff operations and a complete audit trail;
- automated tests at every level, observability and repeatable local delivery.

The system starts as a **modular monolith**. Selected modules may be extracted into services later, but only where there is a justified reason.

## Project status

| Phase | Focus | Gate | Status |
|------:|-------|------|--------|
| 0 | Engineering workspace and Java refresh | G0 | Complete — passed ([review](docs/phase-reviews/phase-0-review.md)) |
| 1 | Spring Security fundamentals | G1 | Complete - conditional pass ([review](docs/phase-reviews/phase-1-review.md)) |
| 2 | JUnit, Mockito and testing foundation | G2 | In progress |
| 3 | Customer identity and simulated onboarding | G3 | Not started |
| 4 | Product catalogue and account lifecycle | G4 | Not started |
| 5 | Double-entry ledger | G5 | Not started |
| 6 | Internal transfers and transactional correctness | G6 | Not started |
| 7 | Beneficiaries, limits and simulated external rails | G7 | Not started |
| 8 | Staff operations, maker-checker and audit | G8 | Not started |
| 9 | Events, notifications and risk controls | G9 | Not started |
| 10 | Quality, performance and security hardening | G10 | Not started |
| 11 | Delivery, observability and operations | G11 | Not started |
| 12 | Selective microservice extraction | G12 | Not started |

A phase is complete only when its exit gate passes, not when the code compiles.

## Technology

Exact versions are recorded in [ADR-000](docs/adr/ADR-000-baseline-versions.md), `pom.xml`, the Maven Wrapper and `docker-compose.yml`. This README deliberately does not repeat version numbers, so it cannot drift out of date.

- Java, Spring Boot, Spring Security, Spring Data JPA / Hibernate, Bean Validation
- PostgreSQL (via Docker Compose) with Flyway migrations
- JUnit, Mockito, Spring Boot Test, Spring Security Test, Testcontainers
- Maven Wrapper, Docker Compose, OpenAPI

Redis, Kafka, Prometheus and Grafana are deliberately deferred until a concrete use case requires them.

## Prerequisites

- JDK (version per ADR-000)
- Git
- Docker Desktop (on Windows, using the WSL 2 backend)
- An API client such as Postman or Bruno

You do not need to install Maven or PostgreSQL locally: the project ships with the Maven Wrapper and runs PostgreSQL in Docker.

## Getting started

```powershell
# 1. Clone the repository
git clone https://github.com/Samarth622/northstar-banking-platform.git
cd northstar-banking-platform

# 2. Create your local secrets file with random values (names listed in .env.example)
"NORTHSTAR_DB_PASSWORD=$([guid]::NewGuid().ToString('N'))" | Set-Content -Encoding ascii .env
Add-Content -Encoding ascii .env "NORTHSTAR_DEMO_CUSTOMER_PASSWORD=$([guid]::NewGuid().ToString('N'))"
Add-Content -Encoding ascii .env "NORTHSTAR_DEMO_STAFF_PASSWORD=$([guid]::NewGuid().ToString('N'))"

# 3. Start PostgreSQL (Docker Desktop must be running)
docker compose up --wait

# 4. Build and run all tests
.\mvnw.cmd clean verify

# 5. Run the application with the local profile (http://localhost:8080)
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

On macOS/Linux use `cp` instead of `Copy-Item` and `./mvnw` instead of `.\mvnw.cmd`. Stop the application with Ctrl+C.

**Local database notes**

- PostgreSQL listens on **`localhost:5433`**, not the default 5432, so it does not clash with a locally installed PostgreSQL. It is reachable only from your own computer.
- `.env` holds your local database password and the passwords of the two synthetic identities. It is ignored by Git. **Never commit it, and never put a real password in it.**
- Create `.env` only once. The database password is applied when the database volume is first created; if you regenerate `.env` while the volume exists, keep your old `NORTHSTAR_DB_PASSWORD` (or rebuild with `docker compose down -v`, which deletes all data).
- `docker compose stop` or `docker compose down` keeps your data. `docker compose down -v` **deletes all data**.

**Running the application**

- Always start the application with a profile. Without one there are no database settings, and startup fails on purpose.
- The JVM must run in UTC ([ADR-009](docs/adr/ADR-009-application-runs-in-utc.md)). The Maven commands above already pass `-Duser.timezone=UTC`. To run the built JAR yourself:

  ```powershell
  java -Duser.timezone=UTC -jar target\northstar-banking-platform-0.0.1-SNAPSHOT.jar --spring.profiles.active=local
  ```

- **IntelliJ run configuration:** environment variable `SPRING_PROFILES_ACTIVE=local`, VM option `-Duser.timezone=UTC`, working directory = the repository root (so `.env` is found).
- At startup, Flyway applies any new database migrations and Hibernate validates the entities against the schema.
- In `local` and `test`, the two synthetic identities are created at startup from the `NORTHSTAR_DEMO_*` values in `.env` ([ADR-014](docs/adr/ADR-014-persistent-identities.md)). Changing a password in `.env` takes effect on the next start. No other environment ever gets these identities.
- **Tests:** `.\mvnw.cmd test` runs the **unit tests** only — no Docker, a few seconds. `.\mvnw.cmd verify` also runs the **integration tests** (`*IT`): the access matrix, security, login and sessions, API contracts and error handling. Integration tests currently need the Docker database running and `.env` filled in; Testcontainers replaces this later in Phase 2. How to write tests: [test conventions](docs/testing/test-conventions.md).
- `http://localhost:8080/` itself has no page; the API lives under `/api/v1` (see [API](#api)).

**Health check** ([ADR-010](docs/adr/ADR-010-health-checks-and-actuator-exposure.md))

```powershell
curl.exe -i http://localhost:8080/actuator/health             # overall status
curl.exe -i http://localhost:8080/actuator/health/liveness    # is the process alive?
curl.exe -i http://localhost:8080/actuator/health/readiness   # can it serve requests? (includes the database)
```

- `200` with `UP` means healthy; `503` with `DOWN` means not healthy. If the database is down, readiness is `DOWN` while liveness stays `UP`.
- Health endpoints are public: no login is needed.
- Health **details** (database, disk, …) are shown only to identities with the capability `platform:health:read:details` (operations staff). Everyone else, including probes, sees only the status.
- Health is the only Actuator endpoint. Every other endpoint is switched off and unreachable by design.

Connection, migration, schema-validation and health problems: see the [local database runbook](docs/runbooks/local-database-troubleshooting.md). Login, `401` and `403` problems: see the [security runbook](docs/runbooks/security-troubleshooting.md).

## Repository layout

```
northstar-banking-platform/
├── README.md
├── pom.xml             Maven build definition
├── mvnw, mvnw.cmd      Maven Wrapper scripts (Linux/macOS and Windows)
├── docker-compose.yml  Local PostgreSQL for development
├── .env.example        Template for the local, uncommitted .env file
├── .mvn/wrapper/       Maven Wrapper configuration
├── review.cmd          On-demand local code review
├── .gitignore
├── .gitattributes
├── .github/            Copilot review agent, skill and local PowerShell script
├── src/
│   ├── main/
│   │   ├── java/com/northstar/bank/   Application code (config, product, identity, shared, …)
│   │   └── resources/                 Configuration
│   │       └── db/migration/          Flyway migrations (V1__…, V2__…)
│   └── test/
│       └── java/com/northstar/bank/   Tests
└── docs/
    ├── adr/            Architecture decision records
    ├── api/            API contracts (one file per resource and version)
    ├── learning-log/   Concept notes, one file per assignment
    ├── phase-reviews/  Gate records and retrospectives, one per phase
    ├── runbooks/       Troubleshooting guides
    |── testing/        Test conventions
    └── blueprint/      Project blueprint (design reference)
```

Further modules, migrations and delivery files are added as each phase begins.

## Documentation

- [Architecture diagrams and component map](docs/blueprint/architecture-diagram.md)
- [Architecture decision records](docs/adr)
- [Learning log](docs/learning-log)
- [Runbooks](docs/runbooks)
- [Test conventions](docs/testing/test-conventions.md)
- [Phase reviews](docs/phase-reviews)
- [Project blueprint](docs/blueprint)
- [On-demand local code review](docs/deep-code-review-setup.md)

## API

Base path: `/api/v1`. Every endpoint has a contract in [docs/api](docs/api), written and reviewed before the code.

| Method | Path | Purpose | Access | Contract |
|---|---|---|---|---|
| `GET` | `/api/v1/products` | List active savings products | Public | [products-v1](docs/api/products-v1.md) |
| `GET` | `/api/v1/products/{productCode}` | Read one active product | Public | [products-v1](docs/api/products-v1.md) |
| `GET` | `/api/v1/auth/csrf` | CSRF token for the next state-changing request | Public | [auth-login-v1](docs/api/auth-login-v1.md) |
| `POST` | `/api/v1/auth/login` | Log in (form fields `username`, `password`) | Public, CSRF token | [auth-login-v1](docs/api/auth-login-v1.md) |
| `POST` | `/api/v1/auth/logout` | Log out | CSRF token | [auth-login-v1](docs/api/auth-login-v1.md) |
| `GET` | `/api/v1/auth/session` | Who the server thinks you are | Logged in | [auth-session-v1](docs/api/auth-session-v1.md) |
| `GET` | `/api/v1/operations/products` | Full catalogue, including withdrawn products (staff) | `product:catalogue:read:all` | [operations-products-v1](docs/api/operations-products-v1.md) |

```powershell
curl.exe -i http://localhost:8080/api/v1/products
curl.exe -i http://localhost:8080/api/v1/products/NRB_SAVINGS_BASIC
```

**Logging in** ([ADR-004](docs/adr/ADR-004-session-authentication-first.md)). The API uses a server-side session: log in once, then send the session cookie. State-changing requests (`POST`, `PUT`, `PATCH`, `DELETE`) — login and logout included — also need a CSRF token, which rotates at login and logout. With curl in PowerShell:

```powershell
$jar = "$env:TEMP\northstar-cookies.txt"   # holds your session ID: never share it, delete it afterwards
$password = (Select-String -Path .env -Pattern '^NORTHSTAR_DEMO_CUSTOMER_PASSWORD=').Line.Split('=', 2)[1]

# 1. CSRF token  2. log in  3. fresh token (the old one rotated)
$csrf = curl.exe -s -c $jar -b $jar http://localhost:8080/api/v1/auth/csrf | ConvertFrom-Json
curl.exe -s -i -c $jar -b $jar -H "X-CSRF-TOKEN: $($csrf.token)" --data-urlencode "username=asha.customer" --data-urlencode "password=$password" http://localhost:8080/api/v1/auth/login
$csrf = curl.exe -s -c $jar -b $jar http://localhost:8080/api/v1/auth/csrf | ConvertFrom-Json

# Use the session
curl.exe -s -i -b $jar http://localhost:8080/api/v1/auth/session

# Log out and clean up
curl.exe -s -i -c $jar -b $jar -X POST -H "X-CSRF-TOKEN: $($csrf.token)" http://localhost:8080/api/v1/auth/logout
Remove-Item $jar; Remove-Variable password, csrf
```

For the staff identity use `ravi.operations` and `NORTHSTAR_DEMO_STAFF_PASSWORD`. The password is read into a variable, so your shell history stores `$password`, not the value.

**Access rules** ([ADR-011](docs/adr/ADR-011-security-baseline-deny-by-default.md)): deny by default. Only the endpoints in the table above and the health endpoints are reachable; every other request gets `401` (not logged in) or `403` (logged in), never `404`. **A new endpoint is unreachable until its pull request adds a rule to `SecurityConfig`.** 

Every application-service method also declares its own access with `@PreAuthorize` — a capability, `isAuthenticated()`, or `permitAll()` for public use cases ([ADR-013](docs/adr/ADR-013-method-security-on-application-services.md)) — so a use case stays protected whichever controller calls it.

- Money is a decimal string with exactly two places (`"1000.00"`), always with its `currency`. Never a JSON number.
- Errors use RFC 9457 Problem Details (`application/problem+json`) with a stable `code`; every code is listed in [error-codes](docs/api/error-codes.md). `401` and `403` use the same format.
- Responses never contain JPA entities, internal database IDs, stack traces or SQL.

## Database changes

The schema is owned by **Flyway** ([ADR-005](docs/adr/ADR-005-flyway-owns-schema-migrations.md)):

- Every schema or reference-data change is a new file in `src/main/resources/db/migration`, named `V<n>__<description>.sql`.
- **Never edit or delete a migration that has been applied.** Put corrections in a new migration.
- Before merging, check that your migration number is still free on `main`.
- Never create or change tables by hand. Experiments in `psql` go inside `BEGIN; … ROLLBACK;`.
- Hibernate runs with `ddl-auto=validate`: it checks the entities against the schema and never changes it.
- To rebuild your local database from the migrations: `docker compose down -v`, then `docker compose up --wait`.

## Development workflow

- **Trunk-based development:** `main` is always releasable.
- One short-lived branch per step, named by type and epic, e.g. `feature/e00-first-config-value` or `docs/e00-skeleton-evidence`.
- Every change reaches `main` through a pull request reviewed against the blueprint's PR checklist (section 10.6). Nothing is pushed directly to `main`.
- Commit messages follow [Conventional Commits](https://www.conventionalcommits.org/): `feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`.
- Working principle for every feature: **Learn → Explain → Design → Implement → Test → Review → Document.**

## Non-negotiable guardrails

- Synthetic data only. Never real PAN, Aadhaar, account numbers, card details, OTPs or production secrets.
- Money is never represented as `double` or `float`.
- Posted ledger entries are never changed in place; corrections use reversals.
- Every transfer is idempotent and posts balanced ledger entries atomically.
- Customer ownership is checked server-side on every protected resource.
- Flyway owns the database schema; Hibernate only validates it.
- No secrets in the repository; secrets come from environment variables.

## Disclaimer

Northstar is a learning simulator. It is not a bank, payment institution, KYC provider or regulated financial service, and it does not connect to real bank accounts, payment networks or identity systems. Banking terminology is used for educational modelling only. No production banking, RBI, PCI DSS, ISO 27001 or other compliance claim is made.

## License

To be decided.
