# ADR-002: One currency (INR) for the first release

| Field | Value |
|-------|-------|
| Status | Accepted |
| Date | 2026-12-31 |
| Deciders | Samarth (project owner) |
| Related | Blueprint 3.10 (ADR-002 reserved); ADR-015 (Money); Flyway V1 (`ck_account_products_currency`); `NorthstarProperties` |

## Context

A bank that handles several currencies needs exchange rates, conversion rules, per-currency rounding, and reporting per currency. None of that is needed to learn the core of retail banking: products, accounts, a double-entry ledger, transfers. The blueprint limits the first release to Indian rupees.

## Decision

- The first release supports **INR only**: products, accounts, ledger postings and transfers.
- The policy is enforced where data enters or is stored:
  - database `CHECK` constraints (`ck_account_products_currency` today; the same for every future money table);
  - configuration validation (`northstar.money.currency` must be `INR`);
  - product and account rules as they are built.
- **The `Money` type itself stays currency-neutral** (ADR-015). It does not hard-code INR; it rejects mixing currencies. The policy can change without rewriting the type.
- No exchange rates, no conversion, no multi-currency balances.

## Consequences

**Positive**

- No exchange-rate source, no conversion rounding, no per-currency reporting.
- Every amount in the system can be compared and summed directly.

**Negative**

- Supporting a second currency later needs: migrations that relax the `CHECK` constraints, an exchange-rate design, per-currency decimal places in storage (`NUMERIC(19,2)` assumes two), and per-currency reporting.
- Tests use another currency (USD) only to prove that mixing is rejected.

## Review triggers

- Any requirement for a product, account or payment in another currency.