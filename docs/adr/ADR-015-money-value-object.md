# ADR-015: Money as a value object

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-12-31 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 7.2 (unit tests for money), 7.3; ADR-002; contracts `products-v1`, `operations-products-v1`; Learning Log 06, Step 1 |

## Context

Since Phase 0 the rule has been "money is never `double`". But amounts travelled as two loose values — a `BigDecimal` and a currency `String` — and the two-decimal API format was copied into two response classes. Nothing stopped adding amounts in different currencies, comparing `10` and `10.00` as different, or rounding silently.

## Decision

`com.northstar.bank.shared.money.Money` — a record of `BigDecimal amount` and `java.util.Currency currency`:

| Rule | Reason |
|---|---|
| Amount and currency are required | A number without a currency is not money |
| The amount is stored at the currency's decimal places (INR: 2) | `10` and `10.00` are the same money; generated `equals`/`hashCode` stay consistent |
| More decimal places than allowed are rejected (`RoundingMode.UNNECESSARY`) | Rounding is a business decision, made explicitly where it applies — never a side effect |
| Mixing currencies in `add`, `subtract`, comparison is rejected | `₹10 + $10` has no meaning |
| The sign is not restricted | "Must be positive" belongs to use cases (transfer amounts, ledger postings) |
| `toPlainString()`: the currency's decimal places, never scientific notation | The API's money format (contracts since Assignment 4) |

**Boundaries**

- **Database:** amount and currency stay in two columns (`NUMERIC(19,2)`, `CHAR(3)`); entities mirror the table. `Money` is created where persistence meets the application layer.
- **API:** money is shown as a two-decimal string plus a separate `currency` field, produced only by `Money.toPlainString()`.
- **Inside the application:** amounts are always `Money`, never a bare `BigDecimal`.

**Testing:** `Money` is covered by pure unit tests (`MoneyTest`), including a learning test showing why `double` is wrong.

## Consequences

**Positive**

- One place for every money rule; the compiler finds every use of money when its shape changes.
- The API format cannot drift between endpoints.

**Negative**

- Mapping code at the boundaries (entity → `Money`, `Money` → response).
- `NUMERIC(19,2)` assumes two decimal places — fine under ADR-002, revisited with it.

## Review triggers

- Interest, fees or any calculation that needs rounding: decide the rounding rule explicitly, in that use case.
- A second currency (ADR-002).