# Architecture Diagram

This guide describes the architecture that exists in the source tree today, including the main request paths, authentication, persistence, configuration, and operational boundaries. Northstar is a Java and Spring Boot modular monolith and an educational simulator; the customer accounts, transfers, ledger, and other roadmap features are not implemented yet.

## How to Read This Guide

- The first diagram shows the runtime system and the direction of the main requests and data.
- The second diagram zooms into the Java components that handle those requests.
- Solid arrows are normal calls or data movement. Dotted arrows show cross-cutting configuration, checks, or error paths.
- `API` means the HTTP interface; `application` means use-case logic; `infrastructure` means framework or persistence integration.
- Only the products and synthetic login identities are persisted business records at this stage. A login identity is not a banking customer account.

## Quick Repository Map

```text
northstar-banking-platform/
├── pom.xml                                Maven build and dependency versions
├── mvnw, mvnw.cmd                         Maven Wrapper launchers
├── docker-compose.yaml                    Local PostgreSQL service
├── .env.example                           Names of local secrets; values stay uncommitted
├── src/
│   ├── main/java/com/northstar/bank/
│   │   ├── config/                        Spring configuration, security, UTC clock
│   │   ├── identity/
│   │   │   ├── api/                       CSRF, login handlers, current-session endpoint
│   │   │   ├── application/               Current authenticated-session use case
│   │   │   └── infrastructure/            Database user lookup, roles, password encoding, seeding
│   │   ├── product/
│   │   │   ├── api/                       Public and operations product endpoints and DTOs
│   │   │   ├── application/               Product catalogue use cases and read models
│   │   │   └── infrastructure/            Product entity and repository
│   │   ├── shared/error/                  RFC 9457 error mapping and response writing
│   │   └── NorthstarBankingPlatformApplication.java
│   ├── main/resources/
│   │   ├── application*.yaml              Common, local, and test settings
│   │   └── db/migration/                  Versioned Flyway schema and reference data
│   └── test/java/                         Access, security, identity, error, and context tests
├── docs/
│   ├── adr/                               Accepted architecture decisions
│   ├── api/                               HTTP contracts and error codes
│   ├── blueprint/                         Intended product and engineering design
│   ├── learning-logs/                     Learning and implementation notes
│   ├── phase-reviews/                     Phase gates and reviews
│   └── runbooks/                          Local database and security troubleshooting
└── .github/                               Repository review support
```

The package boundaries are feature-oriented: `product` and `identity` each separate HTTP, application, and infrastructure concerns. `config` and `shared/error` provide application-wide behavior. This is one deployable application, not a set of independently deployed services.

## Application Architecture

The application exposes a JSON REST API to external clients. Spring Security protects the requests before they reach Spring MVC. Product use cases read catalogue records through Spring Data JPA; login resolves a user and that user's role capabilities from the same PostgreSQL database. Flyway manages the schema and reference data. No browser frontend or third-party service is part of the current runtime.

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph ClientLayer["Client"]
        Client["REST API client"]
    end
    subgraph AppLayer["Spring Boot application"]
        Security["Spring Security filter chain"]
        Web["Spring MVC API"]
        Products["Product controllers and use case"]
        Identity["Identity and session endpoints"]
        UserLookup["Database user lookup"]
        Encoder["Delegating password encoder"]
        Health["Actuator health probes"]
        Errors["Problem Details responses"]
    end
    subgraph PersistenceLayer["Persistence"]
        ProductRepo["Product repository"]
        IdentityRepo["Identity repositories"]
        Jpa["Spring Data JPA and Hibernate"]
        Flyway["Flyway migrations"]
        Database[("PostgreSQL 18")]
    end
    subgraph SetupLayer["Configuration and startup"]
        Settings["YAML profiles and properties"]
        LocalEnv["Local env file"]
        Seeder["Optional synthetic identity seeder"]
    end

    Client -->|"HTTP and JSON"| Security
    Security -->|"authorized request"| Web
    Web -->|"catalogue request"| Products
    Web -->|"session or CSRF request"| Identity
    Security -->|"authenticate login"| UserLookup
    Security -->|"verify stored password hash"| Encoder
    UserLookup -->|"load user and capabilities"| IdentityRepo
    Products -->|"read product data"| ProductRepo
    ProductRepo -->|"JPA query"| Jpa
    IdentityRepo -->|"JPA query"| Jpa
    Jpa -->|"SQL reads and writes"| Database
    Flyway -->|"create schema and reference rows"| Database
    Seeder -->|"seed configured demo users"| IdentityRepo
    Security -->|"public health request"| Health
    Health -->|"readiness includes database"| Database
    Security -.->|"authentication and access errors"| Errors
    Web -.->|"missing active product"| Errors
    Settings -.->|"configure components"| Security
    Settings -.->|"configure database connection"| Jpa
    Settings -.->|"controls demo seeding"| Seeder
    LocalEnv -.->|"supply local passwords"| Settings
```

### Technology Stack Summary

| Layer | Technology | Version | Purpose |
|---|---|---|---|
| Language | Java | 21 | Application source and runtime target |
| Application framework | Spring Boot | 4.2.0 | Dependency management, startup, configuration, and runtime |
| HTTP API | Spring MVC | Boot-managed | JSON controllers under `/api/v1` |
| Authentication | Spring Security | Boot-managed | Form-based API login, server-side sessions, CSRF, and authorization |
| Persistence | Spring Data JPA and Hibernate | Boot-managed | Repository queries and entity mapping; Hibernate validates the schema |
| Database | PostgreSQL | 18.7 in Docker Compose | Product catalogue and identity, role, and capability tables |
| Schema management | Flyway | Boot-managed | Applies ordered SQL migrations and reference data |
| Health | Spring Boot Actuator | Boot-managed | Public health, liveness, and readiness probes |
| Configuration | Spring YAML and environment variables | N/A | Profiles, validated application settings, and local secret injection |
| Build and tests | Maven Wrapper | Maven 3.10.1 | Repeatable builds, the Spring context test, and the security test suite |

Dependency versions are managed by the Spring Boot parent where not explicitly pinned. The exact wrapper distribution is recorded in `.mvn/wrapper/maven-wrapper.properties`.

### Data Storage & External Services

The local PostgreSQL database is named `northstar`, uses the `northstar_app` account, and is published only on `127.0.0.1:5433` by Docker Compose. The product module reads `account_products`, including the active basic savings product and a withdrawn classic product used to distinguish public from operations views. The identity module uses `identity_users`, `identity_roles`, `identity_role_capabilities`, and `identity_user_roles`; password hashes are stored, not raw passwords. Flyway creates these tables and inserts catalogue and role reference data. The local/test identity seeder creates or updates the two synthetic users from environment-provided passwords. There is no cache, message broker, external API, or separate identity provider.

### Key Architectural Decisions

- **Modular monolith:** one Spring Boot process with feature packages and clear API, application, and infrastructure responsibilities.
- **Session-based authentication:** Spring Security form-login processing returns JSON; the server keeps the security context in an HTTP session. Clients retain the session cookie and send CSRF tokens on state-changing requests.
- **Two authorization boundaries:** the URL filter chain denies unlisted requests by default, while application-service methods explicitly declare their access with `@PreAuthorize`.
- **Capabilities are permissions:** users receive role codes and the capabilities bundled with those roles; staff catalogue access checks `product:catalogue:read:all`, not a job-title role.
- **Flyway owns schema changes:** SQL migrations are the schema source of truth; Hibernate runs with `ddl-auto: validate` and does not create or alter tables.
- **UTC and validated settings:** the application provides a UTC `Clock`; typed configuration properties validate bank, currency, and transfer-limit settings at startup.

### Runtime and Startup Lifecycle

1. Spring Boot loads `application.yaml` and the selected profile. The base configuration currently sets `local` as the active profile; the test class explicitly activates `test`.
2. The local profile optionally imports `.env`, configures PostgreSQL at `localhost:5433`, allows a non-secure session cookie for local HTTP, and enables synthetic identity seeding. The test profile configures the same local database and seeding.
3. Flyway applies pending migrations from `src/main/resources/db/migration`. Hibernate then validates the mapped entities against the resulting schema.
4. When `northstar.identity.seed.enabled=true`, the application runner ensures `asha.customer` and `ravi.operations` exist and applies the configured password hashes. This setting is enabled in local and test, not in the base configuration.
5. Actuator exposes health, liveness, and readiness. Readiness includes the database check; liveness does not depend on database health.

The current automated test suite contains a Spring application-context test plus 34 focused security tests. It covers request rules, application-service method security, login and logout, CSRF, session lifecycle, disabled and locked identities, password storage, and error masking. The suite currently uses the `test` profile and the shared local PostgreSQL endpoint, so the database must be available when running it. Testcontainers is the planned replacement for this shared database dependency in Phase 2.

The application configuration requires the JVM to run in UTC. The Maven Spring Boot and Surefire plugins set `-Duser.timezone=UTC`; IDE or direct JAR launches need the equivalent setting.

### HTTP Surface and Access

The API is intended for clients such as curl, Postman, or Bruno. There is no web page or frontend in this repository.

| Method and path | Access | Behavior |
|---|---|---|
| `GET /api/v1/products` | Public | Lists active products in product-code order |
| `GET /api/v1/products/{productCode}` | Public | Returns one active product; absent or withdrawn products both return 404 |
| `GET /api/v1/operations/products` | `product:catalogue:read:all` | Lists active and withdrawn products |
| `GET /api/v1/auth/csrf` | Public | Returns the CSRF header name and a token |
| `POST /api/v1/auth/login` | Public with valid CSRF token | Accepts form fields `username` and `password`; returns a session summary |
| `POST /api/v1/auth/logout` | Valid CSRF token | Destroys the session and returns 204 |
| `GET /api/v1/auth/session` | Authenticated session | Returns the current username and sorted authorities |
| `GET /actuator/health` and `/actuator/health/**` | Public | Health, liveness, and readiness status |

Any request not explicitly handled by these rules is denied. An anonymous request to a protected endpoint gets 401; an authenticated user without the required permission gets 403. API errors use RFC 9457 Problem Details with a stable `code`, including security errors written by the security handlers.

### Main Request Journeys

**Public product list**

`GET /api/v1/products` enters the security filter chain, which permits this read-only route. Spring MVC dispatches to `ProductController`; `ProductCatalogService.listActiveProducts()` queries `AccountProductRepository`; the repository returns only active rows ordered by product code. The controller maps application read models to response DTOs. Internal database IDs and JPA entities are not returned.

**Single product lookup**

`GET /api/v1/products/{productCode}` follows the same route through `ProductController` and `ProductCatalogService`, using a repository query for the requested code and `active=true`. If that query finds no row, `ResourceNotAvailableException` is translated by `ApiExceptionHandler` into a 404 Problem Details response. A withdrawn product is indistinguishable from an unknown product to a public caller.

**Staff product catalogue**

`GET /api/v1/operations/products` requires the `product:catalogue:read:all` capability in the URL rules. `ProductOperationsController` calls `ProductCatalogService.listAllProducts()`, which independently checks the same capability and queries every product. The staff response includes the `active` flag; public product responses do not.

**Login, authenticated calls, and logout**

1. The client calls `GET /api/v1/auth/csrf` and retains the returned token and session cookie.
2. It submits `POST /api/v1/auth/login` as form data with `username`, `password`, and the CSRF header. Spring Security looks up the user through `DatabaseUserDetailsService`, which loads its roles and capabilities from PostgreSQL; the configured password encoder verifies the password hash.
3. On success, Spring Security rotates the session ID and the JSON success handler returns the current session summary. The client fetches a fresh CSRF token after login because the old token has rotated.
4. Authenticated requests send the session cookie. Unsafe methods also send the current CSRF token. `GET /api/v1/auth/session` reads the authenticated principal and returns non-factor authorities.
5. `POST /api/v1/auth/logout` with a valid CSRF token invalidates the session and clears `JSESSIONID`.

The cookie is HttpOnly and SameSite Strict, has a 15-minute idle timeout, and is Secure outside local and test profiles. Login failures intentionally return the same 401 response for unknown, disabled, locked, or incorrectly authenticated users.

### Persistence Model in the Current Source

| Table | Owning feature | Current purpose |
|---|---|---|
| `account_products` | `product` | Product code, display name, INR currency, minimum opening amount, active flag, and creation time |
| `identity_users` | `identity` | Username, encoded password hash, enabled/locked flags, and creation time |
| `identity_roles` | `identity` | Stable role codes and descriptions |
| `identity_role_capabilities` | `identity` | Capability strings assigned to each role |
| `identity_user_roles` | `identity` | Many-to-many association between users and roles |
| `flyway_schema_history` | Flyway | Migration version and application history, managed by Flyway |

Role codes are converted to `ROLE_<code>` authorities at login; capabilities are also granted as authorities. Current seeded identities are `asha.customer` with `ROLE_CUSTOMER` and `customer:profile:read:self`, and `ravi.operations` with `ROLE_OPERATIONS_MAKER` and `product:catalogue:read:all`. These synthetic login records are not full customer profiles.

### Verification and Test Boundaries

The test suite verifies architectural boundaries rather than only controller return values:

| Test area | Source | Architectural behavior verified |
|---|---|---|
| Application context | `NorthstarBankingPlatformApplicationTests` | The Spring application starts and wires the implementation with the `test` profile |
| URL authorization | `AccessRulesTest` | Anonymous, customer, operations, and capability-only callers receive the intended 401 or 403 decisions |
| Method authorization | `ProductCatalogMethodSecurityTest` | Public and staff-only service operations enforce access independently of their controllers |
| Identity and sessions | `IdentityAuthenticationTest` | Login, logout, CSRF rotation, sessions, disabled and locked identities, and password storage |
| Error handling | `UnexpectedErrorTest` | Unexpected failures do not disclose internals and return the documented internal-error shape |

The Phase 1 review records 34 automated tests, all green in the executed suite. These tests run through Maven by the same verification command used to build the application. Database replacement with Testcontainers is deferred to Phase 2; until then, architecture verification depends on a reachable local PostgreSQL instance.

### Session Login and CSRF Flow

This view shows the client-side order of operations. The client keeps the session cookie and treats CSRF tokens as opaque values; login rotates both the session ID and the CSRF token.

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph authClientZone["API client"]
        authClient["REST client"]
        authProtectedRequest["Authenticated API request"]
        authLogoutRequest["Logout request"]
    end
    subgraph authSecurityZone["Spring Security"]
        authCsrfEndpoint["CSRF endpoint"]
        authLoginEndpoint["Form login endpoint"]
        authFilter["Security filter chain"]
        authIdentityLookup["Database user lookup"]
        authPasswordCheck["Password hash verification"]
        authHttpSession["Server side HTTP session"]
        authLogoutHandler["Logout processing"]
    end
    subgraph authIdentityZone["Identity data"]
        authIdentityRepository["Identity repositories"]
        authIdentityTables[("Identity tables")]
    end
    subgraph authApiZone["Session API"]
        authLoginResponse["JSON login response"]
        authSessionEndpoint["Current session endpoint"]
    end

    authClient -->|"1. GET CSRF token"| authCsrfEndpoint
    authCsrfEndpoint -->|"token and initial cookie"| authClient
    authClient -->|"2. POST credentials and CSRF"| authLoginEndpoint
    authLoginEndpoint -->|"authenticate request"| authFilter
    authFilter -->|"load identity"| authIdentityLookup
    authIdentityLookup -->|"query user and roles"| authIdentityRepository
    authIdentityRepository -->|"read user, hash, and roles"| authIdentityTables
    authIdentityTables -->|"stored identity data"| authIdentityRepository
    authIdentityRepository -->|"return user details"| authIdentityLookup
    authIdentityLookup -->|"provide user details"| authFilter
    authFilter -->|"verify stored password hash"| authPasswordCheck
    authPasswordCheck -->|"credentials accepted"| authFilter
    authFilter -->|"rotate session ID"| authHttpSession
    authHttpSession -->|"new cookie and session state"| authLoginResponse
    authLoginResponse -->|"3. return JSON and cookie"| authClient
    authClient -->|"4. fetch a fresh CSRF token"| authCsrfEndpoint
    authClient -->|"send session cookie"| authProtectedRequest
    authProtectedRequest -->|"authenticate session"| authFilter
    authFilter -->|"allow authenticated request"| authSessionEndpoint
    authSessionEndpoint -->|"session summary"| authClient
    authClient -->|"5. POST logout with cookie and CSRF"| authLogoutRequest
    authLogoutRequest -->|"invalidate session"| authLogoutHandler
    authLogoutHandler -->|"clear session cookie"| authClient
```

### Public and Staff Product Access

Both catalogue endpoints use the product service and repository, but expose different data. The operations route is checked twice: once at the HTTP boundary and again on the application-service method.

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph productEntry["Incoming request"]
        productCaller["API caller"]
        productFilter["Security filter chain"]
        productPublicRule["Public GET products rule"]
        productStaffRule["Staff capability rule"]
    end
    subgraph productFeature["Product feature"]
        productPublicController["ProductController"]
        productOperationsController["ProductOperationsController"]
        productService["ProductCatalogService"]
        productRepository["AccountProductRepository"]
        productRows[("account_products")]
    end
    subgraph productOutcomes["Responses"]
        productPublicResponse["Active product DTOs"]
        productOperationsResponse["All product DTOs with active flag"]
        productNotFound["404 RESOURCE_NOT_AVAILABLE"]
        productUnauthorized["401 AUTHENTICATION_REQUIRED"]
        productForbidden["403 ACCESS_DENIED"]
    end

    productCaller -->|"GET products"| productFilter
    productFilter -->|"permit public read"| productPublicRule
    productPublicRule -->|"route request"| productPublicController
    productPublicController -->|"active products only"| productService
    productService -->|"query active rows"| productRepository
    productRepository -->|"read active rows"| productRows
    productRows -->|"active catalogue results"| productRepository
    productRepository -->|"return summaries"| productService
    productService -->|"map public response"| productPublicResponse
    productPublicController -.->|"unknown or inactive code"| productNotFound

    productCaller -->|"GET operations products"| productFilter
    productFilter -->|"require product:catalogue:read:all"| productStaffRule
    productStaffRule -->|"capability granted"| productOperationsController
    productStaffRule -->|"anonymous caller"| productUnauthorized
    productStaffRule -->|"authenticated without capability"| productForbidden
    productOperationsController -->|"full catalogue use case"| productService
    productService -->|"query all rows"| productRepository
    productService -->|"map operations response"| productOperationsResponse
```

### Application Startup and Database Readiness

Flyway creates or upgrades the schema before Hibernate validates the entity mappings. The identity seeder only runs when the active profile enables it; in this repository that is the local and test profile.

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph startupConfig["Configuration"]
        startupLaunch["Launch JVM in UTC"]
        startupYaml["Load base YAML and active profile"]
        startupEnv["Resolve environment and local secrets"]
    end
    subgraph startupDatabase["Database initialization"]
        startupConnect["Connect to PostgreSQL"]
        startupFlyway["Apply pending Flyway migrations"]
        startupSchema[("PostgreSQL schema")]
        startupValidate["Hibernate validates mapped entities"]
    end
    subgraph startupReady["Application readiness"]
        startupSeed["Seed synthetic identities when enabled"]
        startupReadyState["Application startup completes"]
        startupLiveness["Liveness checks process health"]
        startupReadiness["Readiness checks process and database"]
    end

    startupLaunch -->|"start Spring Boot"| startupYaml
    startupYaml -->|"bind profile settings"| startupEnv
    startupEnv -->|"datasource settings"| startupConnect
    startupConnect -->|"run migrations"| startupFlyway
    startupFlyway -->|"create or update schema"| startupSchema
    startupSchema -->|"validate mapped schema"| startupValidate
    startupValidate -->|"initialize application"| startupSeed
    startupSeed -->|"complete startup"| startupReadyState
    startupReadyState -->|"expose liveness probe"| startupLiveness
    startupReadyState -->|"expose readiness probe"| startupReadiness
    startupReadiness -->|"database health indicator"| startupSchema
```

## Component Relationships

This diagram follows the calls inside the application. Component IDs have a `c` prefix so they are distinct from the IDs in the application diagram. The PostgreSQL server is omitted here to keep the view focused on Java component relationships; it is shown in the first diagram and persistence table.

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    subgraph cPresentation["HTTP API"]
        cProductController["ProductController"]
        cOperationsController["ProductOperationsController"]
        cCsrfController["CsrfController"]
        cSessionController["SessionController"]
        cLoginSuccess["LoginSuccessHandler"]
        cLoginFailure["LoginFailureHandler"]
    end
    subgraph cApplication["Application use cases"]
        cProductService["ProductCatalogService"]
        cSessionService["CurrentSessionService"]
        cProductModels["Product read models"]
        cSessionModel["SessionSummary"]
    end
    subgraph cIdentityInfra["Identity infrastructure"]
        cUserDetails["DatabaseUserDetailsService"]
        cSeeder["SyntheticIdentitySeeder"]
        cPasswordEncoder["PasswordEncoder"]
        cIdentityRepository["Identity repositories"]
        cIdentityEntities["User and role entities"]
    end
    subgraph cDataLayer["Product data access"]
        cProductRepository["AccountProductRepository"]
        cProductEntity["AccountProductEntity"]
    end
    subgraph cCrossCutting["Security and error handling"]
        cSecurity["Security filter chain"]
        cAuthEntry["Authentication entry point"]
        cAccessDenied["Access denied handler"]
        cExceptionHandler["ApiExceptionHandler"]
        cProblems["ApiProblems"]
        cProblemWriter["ProblemDetailResponseWriter"]
    end

    cProductController -->|"active catalogue use cases"| cProductService
    cOperationsController -->|"complete catalogue use case"| cProductService
    cProductService -->|"maps entities to"| cProductModels
    cProductService -->|"queries"| cProductRepository
    cProductRepository -->|"returns mapped rows"| cProductEntity
    cSessionController -->|"reads caller session"| cSessionService
    cSessionService -->|"creates"| cSessionModel
    cLoginSuccess -->|"builds login response from"| cSessionService
    cCsrfController -.->|"gets request token from filter chain"| cSecurity
    cSecurity -->|"loads login identity"| cUserDetails
    cUserDetails -->|"loads roles and capabilities"| cIdentityRepository
    cIdentityRepository -->|"maps"| cIdentityEntities
    cSeeder -->|"ensures synthetic users and roles"| cIdentityRepository
    cSecurity -.->|"uses configured password checks"| cPasswordEncoder
    cSecurity -->|"unauthenticated request"| cAuthEntry
    cSecurity -->|"forbidden or invalid CSRF"| cAccessDenied
    cLoginFailure -->|"builds generic login failure"| cProblems
    cAuthEntry -->|"creates 401 problem"| cProblems
    cAccessDenied -->|"creates 403 problem"| cProblems
    cExceptionHandler -->|"creates 404 problem"| cProblems
    cProblems -->|"serializes response through"| cProblemWriter
    cProductController -.->|"may raise unavailable resource"| cExceptionHandler
```

### Component Inventory

| Component | Layer | Type | Responsibility |
|---|---|---|---|
| `NorthstarBankingPlatformApplication` | Bootstrap | Spring Boot application | Starts the application and scans configuration properties |
| `SecurityConfig` | Cross-cutting | Security configuration | Enables method security and configures request rules, login, logout, headers, and error handlers |
| `ProductController` | Product API | REST controller | Lists active products and retrieves one active product |
| `ProductOperationsController` | Product API | REST controller | Lists all products, including withdrawn products |
| Product response records | Product API | DTOs | Define public and operations product response shapes without exposing persistence entities |
| `CsrfController` | Identity API | REST controller | Returns the CSRF header name and token |
| `SessionController` | Identity API | REST controller | Returns the authenticated caller's session summary |
| `LoginSuccessHandler` | Identity API | Security handler | Returns a JSON session summary after successful form login |
| `LoginFailureHandler` | Identity API | Security handler | Returns a generic Problem Details response after failed login |
| `CurrentSessionService` | Identity application | Application service | Reads the authenticated principal and sorted non-factor authorities |
| `SessionSummary` | Identity application | Read model | Carries session identity data to the API mapping |
| `DatabaseUserDetailsService` | Identity infrastructure | Spring Security service | Loads an enabled identity, roles, and capabilities for authentication |
| `SyntheticIdentitySeeder` | Identity infrastructure | Application runner | Creates missing local/test demo users and refreshes hashes from configured passwords |
| `IdentityUserRepository` | Identity infrastructure | Spring Data repository | Finds identity users and eagerly loads role/capability data for login |
| `IdentityRoleRepository` | Identity infrastructure | Spring Data repository | Looks up reference roles during synthetic identity seeding |
| `IdentityUserEntity` | Identity infrastructure | JPA entity | Maps persistent identity state and its role associations |
| `IdentityRoleEntity` | Identity infrastructure | JPA entity | Maps an immutable role and its capability collection |
| `PasswordEncoderConfig` | Identity infrastructure | Configuration | Supplies Spring Security's delegating password encoder |
| `ProductCatalogService` | Product application | Application service | Applies method-level access rules and coordinates catalogue queries |
| `ProductSummary` and `ProductCatalogueEntry` | Product application | Read models | Carry public or operations product fields from persistence to API mapping |
| `AccountProductRepository` | Product infrastructure | Spring Data repository | Queries active products or the complete catalogue in stable order |
| `AccountProductEntity` | Product infrastructure | Immutable JPA entity | Maps read-only product rows from `account_products` |
| `ApiExceptionHandler` | Shared errors | MVC advice | Converts unavailable-resource exceptions into 404 Problem Details |
| `ApiProblems` | Shared errors | Factory | Builds consistent 401, 403, and 404 Problem Details with stable codes |
| `ProblemDetailResponseWriter` | Shared errors | Response writer | Serializes security Problem Details as `application/problem+json` |
| `ProblemDetailsAuthenticationEntryPoint` | Shared security | Security handler | Writes 401 authentication-required errors |
| `ProblemDetailsAccessDeniedHandler` | Shared security | Security handler | Writes 403 access-denied or invalid-CSRF errors |
| `NorthstarProperties` | Configuration | Validated properties | Binds and validates bank name, INR currency, and maximum transfer amount |
| `IdentitySeedProperties` | Configuration | Bound properties | Binds the identity seeding flag and configured demo passwords; redacts them from `toString()` |
| `ClockConfig` | Configuration | Bean configuration | Provides a UTC `Clock` for deterministic time use |
| `WelcomeLogger` | Configuration | Startup runner | Logs non-secret bank settings and startup time |
| Flyway SQL migrations | Persistence | Versioned SQL | Create product and identity schemas and seed reference rows |

## Repository Evidence and API Contracts

The diagrams and descriptions above are derived from the runtime source and configuration. Use the contracts for exact request and response shapes, and the ADRs for the reasoning behind key choices:

- Product API: [products-v1](../api/products-v1.md) and [operations-products-v1](../api/operations-products-v1.md)
- Login, logout, and CSRF: [auth-login-v1](../api/auth-login-v1.md)
- Current identity: [auth-session-v1](../api/auth-session-v1.md)
- Stable API error codes: [error-codes](../api/error-codes.md)
- Sessions: [ADR-004](../adr/ADR-004-session-authentication-first.md)
- Schema management: [ADR-005](../adr/ADR-005-flyway-owns-schema-migrations.md)
- Deny-by-default access: [ADR-011](../adr/ADR-011-security-baseline-deny-by-default.md)
- Persistent identities and capabilities: [ADR-014](../adr/ADR-014-persistent-identities.md)
- Application-service authorization: [ADR-013](../adr/ADR-013-method-security-on-application-services.md)
- Health probes: [ADR-010](../adr/ADR-010-health-checks-and-actuator-exposure.md)

## Current Scope and Explicit Non-Goals

The project roadmap describes future onboarding and KYC, customer profiles, account lifecycle, a double-entry ledger, transfers, beneficiaries, external rails, maker-checker workflows, audit, events, notifications, and selective service extraction. Those are design goals, not components shown as implemented here. The current source provides product catalogue reads, database-backed synthetic login identities, session and CSRF endpoints, capability-protected operations catalogue access, common API errors, configuration, database migrations, and health probes.

Redis, Kafka, OIDC, a frontend, production identity management, account ownership checks, financial transactions, ledger posting, rate limiting, and multi-instance shared session storage are not currently present. This document describes the code as checked in; update it when new modules or runtime dependencies are introduced.
