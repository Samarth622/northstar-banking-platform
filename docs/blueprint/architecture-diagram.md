# Architecture Diagram

This blueprint guide maps the features that exist in the repository today. Northstar is a learning simulator and modular monolith; planned accounts, transfers, and ledger features are not implemented yet.

## Quick Repository Map

```text
northstar-banking-platform/
├── pom.xml                         Maven dependencies and build
├── docker-compose.yaml             Local PostgreSQL container
├── .env.example                    Names of local secrets to provide
├── src/
│   ├── main/
│   │   ├── java/com/northstar/bank/
│   │   │   ├── config/             Security, app settings, UTC clock
│   │   │   ├── identity/           Demo users and current-session API
│   │   │   ├── product/            Public and staff product catalogue
│   │   │   ├── shared/error/       Common API error responses
│   │   │   └── NorthstarBankingPlatformApplication.java
│   │   └── resources/
│   │       ├── application*.yaml  Base, local, and test settings
│   │       └── db/migration/       Versioned Flyway SQL migrations
│   └── test/java/                  Automated tests
└── docs/
    ├── adr/                        Architecture decisions
    ├── api/                        Endpoint contracts
    ├── learning-logs/              Learning notes
    ├── phase-reviews/              Phase gates and reviews
    └── runbooks/                   Operational troubleshooting
```

The Java packages are organized by feature (`product`, `identity`) and shared concerns (`config`, `shared`). Within a feature, `api` handles HTTP, `application` holds use-case logic, and `infrastructure` connects to frameworks or persistence.

## Application Architecture

The main runtime path is a REST client calling a Spring Boot API. Spring Security checks every request before Spring MVC routes it. Product use cases read PostgreSQL through Spring Data JPA; Flyway owns schema changes. There are no external APIs, caches, or message brokers in the current implementation.

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph ClientLayer["Client Layer"]
        Bruno["Bruno or another REST client"]
    end
    subgraph Runtime["Application Layer - Spring Boot"]
        Security["Spring Security filter chain"]
        Web["Spring MVC REST endpoints"]
        Features["Product and identity features"]
        DemoIdentity["In-memory demo identities"]
        ErrorFlow["API error response handling"]
        Actuator["Health endpoint"]
    end
    subgraph Persistence["Persistence Layer"]
        JPA["Spring Data JPA and Hibernate"]
        Flyway["Flyway SQL migrations"]
        PostgreSQL[("PostgreSQL")]
    end
    subgraph Configuration["Configuration"]
        Yaml["YAML profiles and validated settings"]
        Env["Local environment secrets"]
    end

    Bruno -->|"HTTP request"| Security
    Security -->|"allowed request"| Web
    Security -.->|"401 or 403"| ErrorFlow
    Web -->|"routes to use case"| Features
    Web -->|"health probe"| Actuator
    Features -->|"read catalogue"| JPA
    JPA -->|"SQL"| PostgreSQL
    Flyway -->|"create schema and seed rows"| PostgreSQL
    Yaml -.->|"sets security options"| Security
    Yaml -.->|"sets data access options"| JPA
    Env -.->|"sets database password"| PostgreSQL
    Env -.->|"sets demo passwords"| DemoIdentity
    DemoIdentity -->|"authenticates users"| Security
```

### Technology Stack Summary

| Layer | Technology | Version | Purpose |
|---|---|---|---|
| Language | Java | 21 target in Maven | Application implementation |
| Application | Spring Boot | 4.2.0 | Dependency management and application runtime |
| HTTP API | Spring MVC | Boot-managed | REST controllers and JSON responses |
| Security | Spring Security | Boot-managed | HTTP Basic authentication and endpoint authorization |
| Data access | Spring Data JPA and Hibernate | Boot-managed | Repository queries and entity mapping |
| Database | PostgreSQL | 18.7 in Docker Compose | Product catalogue persistence |
| Schema changes | Flyway | Boot-managed | Applies ordered SQL migrations |
| Configuration | Spring YAML and environment variables | N/A | Profiles, database connection, demo passwords |
| Health | Spring Boot Actuator | Boot-managed | Public health and readiness probes |
| Build | Maven Wrapper | See `.mvn/wrapper/maven-wrapper.properties` | Repeatable builds and tests |

### Data Storage & External Services

PostgreSQL stores the `account_products` catalogue. Docker Compose runs it locally and publishes it on `localhost:5433`. Flyway creates the table and inserts sample product rows; Hibernate validates the entity mapping but does not manage schema changes. Demo customer and staff identities are kept in memory, and their passwords come from local environment configuration. No external service, cache, or message broker is currently connected.

### Key Architectural Decisions

- **Modular monolith:** product and identity features live in one Spring Boot application but have separate package boundaries.
- **Fail-closed security:** explicitly permitted or authorized requests pass; all other requests are denied by the security chain.
- **Flyway owns the schema:** SQL migrations are the source of truth; Hibernate is configured to validate the schema.

### Current Request Journeys

1. **Browse products:** Bruno sends `GET /api/v1/products`; security permits it; `ProductController` calls `ProductCatalogService`; the repository reads active rows; the API returns product DTOs.
2. **Read one product:** `GET /api/v1/products/{productCode}` follows the same path. If no active product matches, the API returns a `RESOURCE_NOT_AVAILABLE` Problem Details response.
3. **Check the current identity:** `GET /api/v1/auth/session` requires valid HTTP Basic credentials; the service reads the authenticated principal and its capabilities and returns a session summary.
4. **View all products as operations staff:** `GET /api/v1/operations/products` requires the `product:catalogue:read:all` capability; it includes inactive products too.
5. **Handle access errors:** missing or invalid credentials produce 401; an authenticated user without the required capability produces 403. Security handlers return Problem Details JSON.

## Component Relationships

This view shows how the existing Spring components call each other. Solid arrows represent normal calls or data access; dotted arrows represent cross-cutting request checks or error handling.

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    subgraph cPresentation["API Layer"]
        cPublicProducts["ProductController"]
        cStaffProducts["ProductOperationsController"]
        cSession["SessionController"]
        cProductDtos["Product response records"]
        cSessionDtos["Session response records"]
    end
    subgraph cBusiness["Application Layer"]
        cCatalog["ProductCatalogService"]
        cCurrentSession["CurrentSessionService"]
        cProductModels["Product summaries"]
        cSessionModel["SessionSummary"]
    end
    subgraph cData["Data Layer"]
        cRepository["AccountProductRepository"]
        cEntity["AccountProductEntity"]
        cDatabase[("PostgreSQL account_products")]
    end
    subgraph cCrossCutting["Security and Error Handling"]
        cSecurity["SecurityConfig"]
        cDemoUsers["DemoIdentityConfig"]
        cAuthFailure["Authentication entry point"]
        cDenied["Access denied handler"]
        cApiErrors["ApiExceptionHandler"]
        cProblemFactory["ApiProblems"]
        cWriter["ProblemDetailResponseWriter"]
    end

    cPublicProducts -->|"active products"| cCatalog
    cStaffProducts -->|"full catalogue"| cCatalog
    cPublicProducts -->|"maps result"| cProductDtos
    cStaffProducts -->|"maps result"| cProductDtos
    cCatalog -->|"builds summaries"| cProductModels
    cCatalog -->|"queries"| cRepository
    cRepository -->|"loads"| cEntity
    cEntity -->|"mapped rows"| cDatabase
    cSession -->|"gets caller"| cCurrentSession
    cCurrentSession -->|"returns identity"| cSessionModel
    cSession -->|"maps result"| cSessionDtos
    cDemoUsers -->|"provides demo credentials"| cSecurity
    cSecurity -.->|"authorizes request"| cPublicProducts
    cSecurity -.->|"checks capability"| cStaffProducts
    cSecurity -.->|"requires login"| cSession
    cSecurity -->|"unauthenticated"| cAuthFailure
    cSecurity -->|"not permitted"| cDenied
    cAuthFailure -->|"creates 401"| cProblemFactory
    cDenied -->|"creates 403"| cProblemFactory
    cApiErrors -->|"creates 404"| cProblemFactory
    cPublicProducts -.->|"may raise not found"| cApiErrors
    cProblemFactory -->|"ProblemDetail"| cWriter
```

### Component Inventory

| Component | Layer | Type | Responsibility |
|---|---|---|---|
| `NorthstarBankingPlatformApplication` | Bootstrap | Spring Boot application | Starts the application and scans configuration properties |
| `ProductController` | API | REST controller | Lists active products and retrieves an active product by code |
| `ProductOperationsController` | API | REST controller | Lists all products, including withdrawn products |
| `SessionController` | API | REST controller | Exposes the current authenticated identity summary |
| Product response records | API | DTOs | Define public and operations product response shapes |
| Session response records | API | DTOs | Define the session response and internal session summary |
| `ProductCatalogService` | Application | Service | Coordinates active and complete catalogue queries |
| `CurrentSessionService` | Application | Service | Reads the authenticated principal and non-factor authorities |
| Product summaries | Application | Records | Carry product data from persistence to the API mapping |
| `AccountProductRepository` | Data access | Spring Data repository | Queries active products or the full catalogue |
| `AccountProductEntity` | Data access | JPA entity | Maps a product row to the `account_products` table |
| `SecurityConfig` | Cross-cutting | Security configuration | Defines HTTP Basic, endpoint permissions, and deny-by-default behavior |
| `DemoIdentityConfig` | Identity | Security configuration | Creates synthetic in-memory customer and staff identities |
| `DemoUserProperties` and `Authorities` | Identity | Configuration and constants | Validate injected demo passwords and centralize capability names |
| Authentication entry point | Cross-cutting | Security handler | Writes the 401 response and HTTP Basic challenge |
| Access denied handler | Cross-cutting | Security handler | Writes the 403 response |
| `ApiExceptionHandler` | Cross-cutting | MVC advice | Converts missing-resource exceptions into an API problem response |
| `ApiProblems` | Cross-cutting | Factory | Builds consistent 401, 403, and 404 Problem Details |
| `ProblemDetailResponseWriter` | Cross-cutting | Response writer | Serializes security Problem Details to the servlet response |
| `NorthstarProperties` and `ClockConfig` | Configuration | Properties and bean config | Validates business settings and supplies a UTC clock |
| `WelcomeLogger` | Configuration | Startup runner | Logs safe application settings when startup completes |
| Flyway migration scripts | Persistence | SQL migrations | Create product schema and seed active and withdrawn examples |
| `application*.yaml` | Configuration | Spring configuration | Selects common, local, and test settings |

### What Is Not Implemented Yet

The README roadmap describes future onboarding, customer accounts, a double-entry ledger, transfers, beneficiaries, staff approval workflows, and notifications. Those are goals, not components in the current source tree. Today the persisted business data is the product catalogue; the demo identities are in-memory and are not customer records.
