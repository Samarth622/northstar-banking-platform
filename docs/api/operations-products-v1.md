# API contract: staff product catalogue (v1)

| Field | Value |
|-------|-------|
| Module | `product` |
| Status | Accepted — implemented in Assignment 5, Step 3 |
| Base path | `/api/v1/operations` (staff endpoints, blueprint 6.3) |
| Access | Authority `product:catalogue:read:all` (staff). Anonymous: `401`; authenticated without the authority: `403` |

## `GET /api/v1/operations/products`

Lists **all** savings products, active and withdrawn, ordered by `productCode` ascending. Not paginated: same reasoning as the public catalogue ([products-v1](products-v1.md)).

**Response `200 OK`**

```json
{
  "items": [
    {
      "productCode": "NRB_SAVINGS_BASIC",
      "name": "Northstar Basic Savings",
      "currency": "INR",
      "minOpeningAmount": "1000.00",
      "active": true
    },
    {
      "productCode": "NRB_SAVINGS_CLASSIC",
      "name": "Northstar Classic Savings",
      "currency": "INR",
      "minOpeningAmount": "5000.00",
      "active": false
    }
  ]
}
```

**Response `401`** (`AUTHENTICATION_REQUIRED`) and **`403`** (`ACCESS_DENIED`): see [error-codes](error-codes.md).

## Fields

Same as [products-v1](products-v1.md#fields), plus:

| Field | Type | Meaning |
|---|---|---|
| `active` | boolean | `false` for withdrawn products, which the public catalogue never shows |

**Deliberately not exposed:** `id` (internal), `createdAt` (not needed yet; can be added later without breaking clients).

## Compatibility rules for v1

Same as [products-v1](products-v1.md#compatibility-rules-for-v1).