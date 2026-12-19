# API contract: products (v1)

| Field | Value |
|-------|-------|
| Module | `product` |
| Status | Accepted — implemented in Assignment 4, Step 5 |
| Base path | `/api/v1` (blueprint 6.1) |
| Access | Public, read-only: anonymous callers may use `GET` ([ADR-011](../adr/ADR-011-security-baseline-deny-by-default.md)). Any other method is denied: `401` without login, `403` with login. |

## Conventions used

- JSON bodies (`Content-Type: application/json`).
- Responses are built from DTOs, never from JPA entities.
- **Money is a decimal string with exactly two decimal places** (`"1000.00"`), always alongside its currency, matching the blueprint's transfer example (6.8). Never a JSON number, never locale-formatted (`"₹1,000.00"`).
- Products are identified by their public, stable **`productCode`**. Internal database IDs are never exposed.
- Product codes are case-sensitive.
- Errors use RFC 9457 Problem Details (`application/problem+json`) with a stable `code` (blueprint 6.9); all codes are listed in [error-codes](error-codes.md).
- Collections are wrapped in an object (`{"items": [...]}`) so fields such as pagination can be added later without breaking clients.

## `GET /api/v1/products`

Lists **active** savings products, ordered by `productCode` ascending.

**Pagination:** not paginated. The product catalogue is small, bounded reference data. This is a documented exception to the blueprint's pagination rule (6.1); if the catalogue grows, a `nextCursor` field can be added to the envelope without breaking existing clients.

**Response `200 OK`**

```json
{
  "items": [
    {
      "productCode": "NRB_SAVINGS_BASIC",
      "name": "Northstar Basic Savings",
      "currency": "INR",
      "minOpeningAmount": "1000.00"
    }
  ]
}
```

An empty catalogue returns `200 OK` with `"items": []`, never `404`.

## `GET /api/v1/products/{productCode}`

Returns one **active** product.

**Response `200 OK`**

```json
{
  "productCode": "NRB_SAVINGS_BASIC",
  "name": "Northstar Basic Savings",
  "currency": "INR",
  "minOpeningAmount": "1000.00"
}
```

**Response `404 Not Found`** — the code does not exist **or** the product is inactive. Both cases look identical, so the response reveals nothing about withdrawn products.

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "The requested product is not available.",
  "instance": "/api/v1/products/NRB_UNKNOWN",
  "code": "RESOURCE_NOT_AVAILABLE"
}
```

The `detail` text never echoes the requested code back.

## Fields

| Field | Type | Meaning |
|---|---|---|
| `productCode` | string | Stable public identifier, e.g. `NRB_SAVINGS_BASIC` |
| `name` | string | Display name |
| `currency` | string | ISO 4217 code; `INR` only in the first release (ADR-002) |
| `minOpeningAmount` | string | Minimum opening amount: decimal with exactly two places |

**Deliberately not exposed:** `id` (internal), `active` (only active products are returned), `createdAt` (internal bookkeeping).

## Compatibility rules for v1

- **Allowed in v1 (non-breaking):** adding new optional response fields; adding new endpoints.
- **Requires v2 (breaking):** removing or renaming a field, changing a field's type or format, changing the meaning of a status code.

Clients must ignore response fields they do not recognise.