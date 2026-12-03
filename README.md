# B2B Vista

B2B Vista is a team-built B2B marketplace for food-service businesses and their suppliers. Suppliers manage their catalogues. Buyers browse public offers and use a signed-in establishment portal to build a shopping cart across suppliers.

## What this version includes

- Supplier onboarding, product and category management, publication controls, and image uploads.
- A public marketplace and an authenticated buyer portal, with product listings and product details.
- A PostgreSQL-backed cart scoped to the signed-in buyer and their organization. The interface groups items and subtotals by supplier, allows quantity changes and removal, and shows the total.
- An API for managing the establishment's delivery address and a reusable address form.
- Clerk sign-in, organization-aware access rules on the Spring Boot API, and an interface in French, English and Arabic.

The cart links to a planned checkout page. This snapshot includes order-related database tables. The checkout page, order submission and tracking are pending.

## Architecture

The repository contains a Next.js 16 / TypeScript frontend and one modular Java 21 / Spring Boot 4 backend. The REST API persists data in PostgreSQL 16 through JPA. Flyway manages schema changes. Cloudinary handles image uploads when configured. A local storage stub is available for development.

See [ARCHITECTURE.md](ARCHITECTURE.md) for the catalogue domain, API boundaries and tenant rules.

## Local development

Use Java 21, Node.js 24.15 or later in the Node 24 line, npm, Docker Compose and your own Clerk development instance.

1. Copy the root `.env.example` to `.env` and `frontend/.env.example` to `frontend/.env.local`.
2. Supply the Clerk issuer and JWK Set URLs and the development keys in the appropriate files. Use `STORAGE_STUB=true` and `STORAGE_IMAGE_MODE=stub` for local catalogue image testing without Cloudinary.
3. Start the database and API from the repository root with `docker compose up --build postgres backend`.
4. From `frontend/`, run `npm ci` and then `npm run dev`. Open [http://localhost:3000](http://localhost:3000). The backend listens on port 8080 by default.

Run frontend unit tests with `npm test` from `frontend/`. From `backend/`, a focused Java test run is available with `mvn "-Dtest=CartServiceTest,EstablishmentOrganizationServiceTest,UpdatePreferredLocaleUseCaseTest,OnboardingRequestValidationTests" test`. PostgreSQL integration tests use Testcontainers and require Docker.

## Credits

B2B Vista was developed as a team project by Fahd Chafai, Ayoub Anlouf, Saad Hamdouch, Tarik and amineMesqini, as recorded in the source branch. Fahd's contributions include onboarding validation and locale preferences, catalogue migrations and category APIs, and the multi-supplier cart and establishment-address work (US-25 to US-27).

This portfolio snapshot is based on the team's `Fahd` branch at `2db9203`. It contains the application source and example configuration.
