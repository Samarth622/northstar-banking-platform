# ADR-014: Persistent identities with roles as bundles of capabilities

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-12-22 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 5.3, 5.4 (Stage B); ADR-005 (Flyway), ADR-012 (synthetic identities), ADR-013; Learning Log 05, Step 5 |

## Context

Identities were in memory (ADR-012): rebuilt on every start, impossible to disable or lock, and their capabilities were Java code. G1 requires that a disabled or locked identity cannot authenticate, and Step 3 established that granting a capability to another role must not need a code change.

Passwords must never be in the repository — not in code, YAML or migrations.

## Options considered

1. **Spring Security's `JdbcUserDetailsManager` with its standard schema** — quick, but per-user authorities without roles, its own naming, outside JPA validation.
2. **Own tables, authorities granted per user** — simple, but every role change means touching every user.
3. **Own tables, roles as bundles of capabilities** (blueprint 5.3) — capabilities change per role, as data.

## Decision

Option 3, owned by the `identity` module:

| Table | Holds |
|---|---|
| `identity_users` | Username, password hash, `enabled`, `locked`, `created_at` |
| `identity_roles` | Role codes (`CUSTOMER`, `OPERATIONS_MAKER`, …) |
| `identity_role_capabilities` | Capabilities per role |
| `identity_user_roles` | Roles per user |

Authorities at login: `ROLE_<code>` for each role, plus every capability of those roles.

**Constraints (the database protects itself)**

- `password_hash` must have the `{id}` prefix; `{noop}` is refused.
- Usernames: lowercase, 3–64 characters, `[a-z][a-z0-9._-]`; unique; matched exactly.
- Role codes and capabilities have fixed formats.
- Identities are disabled, never deleted: no cascading deletes.

**Data**

- Tables: Flyway `V4`. Roles and capabilities: Flyway `V5` (reference data, every environment).
- Synthetic identities: seeded at startup only when `northstar.identity.seed.enabled=true` (`local`, `test`), with passwords from `.env`. Idempotent: creates missing identities and re-hashes a changed password; never changes `enabled` or `locked`.

**Status:** `enabled = false` or `locked = true` → authentication fails before the password is checked.

## Consequences

**Positive**

- Identities survive restarts; disabling or locking is a data change.
- Granting a capability to a role is one row, no code change.
- A raw or `{noop}` password cannot be stored, whatever writes to the table.

**Negative**

- Four tables and a join for every login (small; indexed).
- No automatic lockout after failed attempts yet (Phase 10), no audit of identity changes yet (Phase 8), no hash upgrade at login yet.
- Seeding logic exists only for development and tests and must never be enabled in production.

## Review triggers

- Phase 3: customer self-registration creates identities.
- Phase 8: audit of identity and role changes.
- Phase 10: lockout after repeated failed logins; password hash upgrades.