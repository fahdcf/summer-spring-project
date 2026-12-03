# B2B Vista API

The Java 21 application serves the catalogue, onboarding, cart, orders and platform commission APIs. Spring Security validates Clerk tokens, and PostgreSQL stores business data through JPA and Flyway migrations.

See the [root README](../README.md) for local configuration. API documentation is available at `/v3/api-docs` and `/swagger-ui/index.html` after startup. Use `/actuator/health` to check the running service.

From this directory, run `mvn verify`. The checkout integration tests use a disposable PostgreSQL container by default. A separate test database can be supplied using the `B2BVISTA_TEST_DATABASE_*` variables listed in the root README. Those tests write fixture organizations, products and orders.

The [ordering section](../ARCHITECTURE.md#ordering-and-fulfillment) describes how cart locks, snapshots, role checks, commission and status changes fit together.
