# ADR-010: Health checks and Actuator exposure

| Field | Value |
|-------|-------|
| Status | Accepted — updated 2026-12-25: health details for holders of `platform:health:read:details` |
| Date | 2026-12-09 |
| Deciders | Samarth (project owner) |
| Related | Blueprint Phase 0 (`/actuator/health`), Phase 1 (security), Phase 11 (delivery and observability); Learning Log 04, Step 4 |

## Context

Load balancers, container platforms and monitoring need to ask the application at any moment whether it is healthy. Spring Boot Actuator provides `/actuator/health`, built from health indicators (`db`, `diskSpace`, `ping`).

Actuator also offers endpoints that are dangerous if reachable: `env` (configuration and environment variables), `beans`, `configprops`, `heapdump` (a copy of memory, possibly with secrets and customer data) and `loggers` (can change log levels). In Step 4.3, exposing `env` revealed that `NORTHSTAR_DB_PASSWORD` exists and where it is loaded from; one more line (`show-values: always`) revealed the password itself.

Platforms distinguish two questions: **liveness** ("is the process alive?" — if not, restart it) and **readiness** ("can it serve requests now?" — if not, stop routing traffic to it).

## Options considered

**Exposure**

1. Expose all endpoints — convenient for debugging; one mistake away from leaking secrets.
2. Rely on Spring Boot's defaults (only `health` exposed) — safe today, but invisible in reviews and dependent on future defaults.
3. **Deny by default with two explicit locks** — access `none` for everything except `health`, and exposure listing only `health`.

**Where the database check belongs**

1. In liveness — a database outage would restart every instance repeatedly (restart storm) without fixing anything.
2. **In readiness** — instances stay alive, stop receiving traffic while the database is unreachable, and recover by themselves.
3. In neither — traffic would be routed to instances that cannot serve it.

## Decision

- `management.endpoints.access.default: none`; `management.endpoint.health.access: read-only`.
- `management.endpoints.web.exposure.include: health`.
- `management.endpoint.health.show-details: never` in the base configuration; `always` only in the `local` profile; `when-authorized` for staff once Spring Security exists (Phase 1).
- `management.endpoint.health.probes.enabled: true`, giving `/actuator/health/liveness` and `/actuator/health/readiness` outside Kubernetes too.
- Readiness = `readinessState` + `db`. Liveness = `livenessState` only.
- The temporary `DatabaseConnectionCheck` (Step 2) is removed; the `db` health indicator replaces it.

## Consequences

**Positive**

- A database outage is reported (`503`, readiness DOWN) while the application stays alive and recovers automatically (observed in Step 4).
- No endpoint other than health exists, even if exposure is widened by mistake (verified in Step 4.3, Check D).
- Health details are hidden everywhere except developer machines.

**Negative / risks**

- The database is shared by all instances, so an outage makes every instance not ready at once. That is an honest reflection of the situation, but it means readiness alone cannot keep the service available.
- While the database is down, a health request can take up to HikariCP's connection timeout (30 seconds by default). Probe timeouts and pool timeouts must be tuned together (Phase 10–11).
- Every future endpoint (for example metrics for Prometheus in Phase 11) needs an explicit access setting, an exposure entry and security rules.

## Review triggers

- Phase 1: secure Actuator with Spring Security; switch `show-details` to `when-authorized`.
- Phase 11: metrics endpoints, a separate management port, probe and pool timeouts.
- Adding another external dependency: include it in readiness only if the application genuinely cannot serve requests without it.

## Update (2026-12-25)

The open point "restrict details to authorized users" is resolved (Learning Log 05, Step 7.1):

- `show-details: when-authorized` and `show-components: when-authorized` in every profile; the `local` override `always` is removed.
- `roles: "platform:health:read:details"`: Spring Boot matches the value against the caller's authorities, so a capability is used, not a role. Without `roles`, every authenticated user — every customer — would see the details.
- The capability is granted to `OPERATIONS_MAKER` as reference data (Flyway `V6`).
- Anonymous callers and probes see only `{"status": …}`; liveness and readiness behave the same.
- Proven by `AccessRulesTest` (anonymous and customer see no components; staff see `components.db`).