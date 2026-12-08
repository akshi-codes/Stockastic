# TR-US-001 contract-faithful fixtures

These files are test-only fixtures for the Trading eligibility guard. They are not
production seed data and contain no real user, credential, KYC, provider, or account
information.

Identity fixtures:

- `identity-eligible.json`: `INVESTOR`, `ACTIVE`, `APPROVED`, `tradingEligible=true`.
- `identity-account-ineligible.json`: `INVESTOR`, `INACTIVE`, and `tradingEligible=false`.
- `identity-kyc-not-approved.json`: `INVESTOR`, `ACTIVE`, `NOT_SUBMITTED`, and `tradingEligible=false`.

Market Data fixtures:

- `stock-active-supported-tradable.json`: eligible stock decision.
- `stock-inactive.json`: inactive stock rejection.
- `stock-unsupported.json`: unsupported stock rejection.
- `stock-non-tradable.json`: non-tradable stock rejection.
- `stock-missing.json`: normalized missing-stock decision for the approved non-disclosing not-found mapping.

The fixture names are stable scenario keys for contract-faithful doubles. A double must
return only the selected fixture, preserve the requested logical ID, and allow tests to
assert Identity-before-Market-Data ordering, safe error mapping, correlation propagation,
and no side effects. The missing-stock fixture maps to `404 STOCK_NOT_FOUND` only when
the approved Market Data contract requires that behavior.
