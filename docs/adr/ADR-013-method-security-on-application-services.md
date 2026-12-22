# ADR-013: Method security on application services

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-12-22 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 3.5 (dependency rules), 5.2 (security at the application boundary), 5.5 (method security); ADR-011, ADR-012; Learning Log 05, Step 4 |

## Context

URL rules (ADR-011) protect URLs, not use cases. `ProductCatalogService.listAllProducts()` was protected only by the rule for `GET /api/v1/operations/products`; any other controller, module or job calling the method would bypass it.

Experiments in Step 4.1 showed three properties of Spring's proxy-based method security:

- Without `@EnableMethodSecurity`, `@PreAuthorize` compiles and does nothing.
- A call from inside the same class bypasses the proxy and the check (an anonymous caller learned that a withdrawn product exists).
- A method-level denial reaches `ExceptionTranslationFilter`: anonymous callers get `401`, authenticated callers `403` — because `ApiExceptionHandler` never handles security exceptions (ADR-011).

## Options considered

1. **URL rules only** — one visible list, but use cases are unprotected against new callers.
2. **Method rules only** — use cases protected, but no early rejection and no single view of the API surface.
3. **Both** — URL rules for entry points; method rules on application services (defence in depth).

## Decision

Option 3.

- `@EnableMethodSecurity` on `SecurityConfig`.
- **Every public method of an application service declares its access explicitly:**

| Use case | Annotation |
|---|---|
| Needs a capability | `@PreAuthorize("hasAuthority('" + Authorities.X + "')")` |
| Any logged-in identity | `@PreAuthorize("isAuthenticated()")` |
| Public by decision | `@PreAuthorize("permitAll()")` |

- Authority names come from `identity.api.Authorities` (constant concatenation), never typed as literals.
- Method security annotations go on application services, not on controllers.
- A protected method is never called from inside its own class; logic that must be shared moves to a separate bean.
- The URL rule and the method rule for the same capability are intentionally duplicated.

## Consequences

**Positive**

- A use case stays protected whichever caller reaches it.
- "Public" is an explicit, reviewable decision; an unannotated method is a visible defect.
- Denied calls never open a transaction: the authorization interceptor runs outside `@Transactional` by default.

**Negative**

- Proxy-based: self-invocation and objects created with `new` are not checked.
- Each capability appears twice (URL rule and method rule); both must change together.
- Until an architecture test exists (Phase 2), the "every method is annotated" rule is enforced by review only.

## Review triggers

- Phase 2: architecture test that fails the build for unannotated public application-service methods.
- Phase 3: ownership checks based on method arguments; `@PostAuthorize` together with `@Transactional` needs explicit interceptor ordering.
- Many protected methods: consider meta-annotation templates (e.g. a custom `@RequiresCapability`).