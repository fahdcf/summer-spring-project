# B2B Vista MVP plan and delivery

The starting point was portfolio commit `1ddbca2`, derived from the internship branch at `2db9203`. The local Sprint 1 and Sprint 3 specifications, C4 model, schema design and ADR-001 through ADR-004 informed the scope. The original team had implemented onboarding, the catalogue, marketplace UI and an establishment cart. Order data structures already existed. Checkout, order reads and transitions, commission administration, and the navigation to those areas were incomplete.

## Phase 1 — Transactional checkout

- [x] Audit the backend and frontend, established roles, data migrations and the checkout tickets before editing.
- [x] Serialize cart writes and checkout, read quantities and prices from the stored cart, recheck product availability, and snapshot the delivery and financial data.
- [x] Create one order per supplier, store the idempotency key, record the initial events, and clear the cart atomically.
- [x] Verify the write path in PostgreSQL, including stale requests, unavailable items, replay and concurrent checkouts. Preserve older SQL inserts with a generated order reference.

## Phase 2 — Buyer and supplier fulfillment

- [x] Add scoped order lists, details, cancellation, supplier transitions and an audit history. Verify cross-tenant reads and staff write restrictions.
- [x] Connect checkout, saved address editing and the two orders portals with localized loading, empty and error states. Link the dashboards to the live routes.
- [x] Record commission at order creation, update its status on delivery or cancellation, and configure future rates through the platform-admin portal. Verify that a rate change leaves past commissions intact.

## Phase 3 — Operational MVP

- [x] Open anonymous marketplace reads, exclude unavailable suppliers, and show stored product names for older entries without translations.
- [x] Correct Clerk webhook verification, scope the browser cache to the sign-in session, and keep environment secrets out of frontend image builds.
- [x] Document the demo, runtime configuration, architecture and the boundary between the internship work and post-internship commits.
- [x] Exercise the Java, PostgreSQL and frontend test suites and the browser smoke test. Provisioning Clerk development test accounts is required for the authenticated browser scenario.

## Verification scope

The full Maven verification passed 304 tests, including PostgreSQL 16 Testcontainers. Checkout coverage includes a purchase split between two suppliers, replay, concurrent submissions, stale and invalid carts, order history, authorization, commission rates and historical snapshots. The eight Vitest tests passed, including a retry across remount and a missing delivery address. TypeScript, ESLint and the production Next.js build passed. The anonymous Playwright test passed for the Arabic marketplace and a seeded product detail page against a running Spring Boot API and PostgreSQL. The authenticated browser test was skipped.

The authenticated Playwright checkout scenario needs a Clerk development establishment owner and published product fixtures. Payments and supplier settlement happen offline. Email notifications, CSV exports and administrative order overrides are outside the demonstrated purchase and fulfillment workflow.
