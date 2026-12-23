# ADR-012: Synthetic identities, password storage and capability authorities

| Field | Value |
|-------|-------|
| Status | Superseded in part by [ADR-014](ADR-014-persistent-identities.md) - identities are now stored in the databse; the password-storage and capability decisions still apply |
| Date | 2026-12-21 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 5.3 (authority model), 5.4 Stage A (test users), 5.2 (credential safety); ADR-011; Learning Log 05, Step 3 |

## Context

The G1 gate needs a customer and a staff identity, a staff endpoint that only the intended permission can use, and passwords that are never stored or returned in plain text. Until now the only identity was Spring Boot's generated `user`: no capabilities, and a password printed in the log on every start.

The repository must contain no secrets. Identities are synthetic and local; persistent identities follow in Step 5.

## Options considered

**Where the synthetic passwords come from**

1. Plain or `{noop}` passwords in code or YAML — secrets in the repository. Rejected.
2. Committed bcrypt hashes — hashes of short synthetic passwords can be cracked offline, and the raw values still have to be shared somehow.
3. **Raw synthetic passwords in the uncommitted `.env`, hashed once at startup** — same mechanism as the database password; only hashes are kept in memory.

**What access rules check**

1. Roles (`hasRole`) — simple, but rules break when roles are merged, split or renamed, and a role grants everything a job title implies.
2. **Capability authorities (`resource:action:scope`), with roles as bundles** (blueprint 5.3) — every rule names exactly the action it protects.

## Decision

**Identities** (in-memory, `identity.infrastructure.DemoIdentityConfig`):

| Username | Who | Role | Capabilities |
|---|---|---|---|
| `asha.customer` | Synthetic customer | `ROLE_CUSTOMER` | `customer:profile:read:self` |
| `ravi.operations` | Synthetic staff member | `ROLE_OPERATIONS_MAKER` | `product:catalogue:read:all` |

**Passwords**

- Supplied as `NORTHSTAR_DEMO_CUSTOMER_PASSWORD` and `NORTHSTAR_DEMO_STAFF_PASSWORD` from `.env`; validated at startup (not blank, at least 12 characters). The app does not start without them.
- Hashed with `PasswordEncoderFactories.createDelegatingPasswordEncoder()`: an adaptive one-way function (bcrypt today) with a random salt per password, stored as `{id}hash` so the algorithm can be changed later without resetting anyone.
- `DemoUserProperties.toString()` is redacted, so the configuration object can never print a password.

**Authorities**

- All role and capability names are constants in `identity.api.Authorities`; a typo is a compile error, not a silent `403`.
- **Access rules check capabilities, never roles.**
- New rule (ADR-011 chain, above `denyAll`): `GET /api/v1/operations/products` requires `product:catalogue:read:all`.

## Consequences

**Positive**

- Spring Boot's generated user and its logged password are gone.
- Rules survive role changes; granting a permission to another role changes no rule and no controller.
- The two identities and their capabilities are reviewed in code like any other security decision.

**Negative**

- Each developer's `.env` holds the synthetic passwords in plain text — acceptable only because they are synthetic, local and used nowhere else.
- Spring Boot's startup failure report prints a rejected property value (e.g. a too-short password).
- In-memory identities cannot be disabled or locked, and passwords are not upgraded on login. (Step 5.)
- The staff endpoint is protected by its URL rule only; the use case itself is not. (Step 4.)

## Review triggers

- Step 4: method security on application services.
- Step 5: database-backed identities replace this configuration.
- Any new role, or any capability granted to an additional role.

## Update (2026-12-22)

The in-memory identites (`DemoIdentityConfig`, `DemoUserProperties`) were replaced by database-backed identities and a startup seeder (ADR-014, Learning Log 05, Step 5). Unchanged: passwords from `.env`, hashing with the delegating encoder, capability constants, and rules that check capabilities, not roles.