# B2B Vista

B2B Vista is a marketplace for food-service establishments and their suppliers. Suppliers publish products, establishments submit purchases across suppliers, and each supplier fulfills its own orders. The application has French, English and Arabic interfaces with RTL support.

## What you can demonstrate

1. Sign in to the supplier portal, finish onboarding and publish a product with a price and a category.
2. Open the public marketplace in a signed-out browser and confirm the product and its detail page are visible.
3. In a separate session, sign in as an establishment, add products to the cart and review the supplier subtotals. Use a second supplier to see the split.
4. Open checkout, save a delivery address as an owner or manager, optionally add notes, and confirm. The cart clears and the new orders appear in the establishment portal.
5. Cancel a pending order as an establishment owner or manager. For a different order, use the assigned supplier portal to confirm, prepare, ship and deliver it. The establishment can follow the audit history.
6. A platform administrator can set the commission rate for future orders and review commissions by date, supplier, currency and status.

Buyers pay suppliers outside B2B Vista. The recorded commission does not increase the buyer's total. The demonstration uses a development Clerk instance and an isolated PostgreSQL database.

## Run locally

Use Java 21, Node.js 24.15 or later in the Node 24 line, Docker Compose and a Clerk development instance.

1. Copy `.env.example` to `.env` and `frontend/.env.example` to `frontend/.env.local`.
2. In the root file, set the Clerk issuer and JWK set URLs and the backend secret key. In the frontend file, set the development publishable and secret keys. Keep the Clerk URLs, keys and accounts in the same development instance.
3. Run `docker compose --env-file .env --env-file frontend/.env.local up --build --wait` from the root. Open [the frontend](http://localhost:3000) or [API health](http://localhost:8080/actuator/health).
4. Set `DATABASE_PORT` in the root file if another database already uses port 5432. If you change `FRONTEND_PORT` or `BACKEND_PORT`, update `APP_FRONTEND_ORIGIN` and `NEXT_PUBLIC_API_URL` to match.

For a hot-reload frontend, start just `postgres backend` with Compose and run `npm ci` followed by `npm run dev` from `frontend/`. If using an existing local PostgreSQL instead, create an empty development database and run `mvn spring-boot:run` from `backend/` with the matching datasource variables.

Storage in stub mode needs no Cloudinary credentials and uses placeholder image URLs. To demonstrate real images, use `STORAGE_STUB=false`, `STORAGE_IMAGE_MODE=cloudinary` and your Cloudinary credentials. To receive Clerk user-deletion events in an environment reachable by Clerk, configure `CLERK_WEBHOOK_SECRET` and subscribe to `user.deleted` at `/api/webhooks/clerk/users`.

### Administrator

Migration V003 creates a platform-admin row with a placeholder Clerk user ID. To open the commissions page, create a dedicated Clerk development account and bind the row once in that environment using the user ID from Clerk. Then visit `/en/admin/commission`.

```sql
UPDATE users
SET clerk_user_id = '<Clerk development user ID>'
WHERE role = 'SUPERADMIN'
  AND clerk_user_id = 'seed_superadmin_replace_with_real_clerk_user_id';
```

## Verification

- From `backend/`, use `mvn verify` to run the Java suite, PostgreSQL Testcontainers tests and package the application. `CheckoutIntegrationTest` also accepts `B2BVISTA_TEST_DATABASE_URL`, `B2BVISTA_TEST_DATABASE_USER` and `B2BVISTA_TEST_DATABASE_PASSWORD` for an isolated local test database.
- From `frontend/`, run `npm test`, `npx tsc --noEmit`, `npm run lint` and `npm run build`.
- Run `npx playwright test checkout.spec.ts` from `frontend/` with the app and API running. The authenticated test expects a test establishment owner with a saved delivery address, an empty cart and a configured password. Set `PLAYWRIGHT_TEST_ESTABLISHMENT_EMAIL`, `PLAYWRIGHT_TEST_PASSWORD` and `PLAYWRIGHT_CHECKOUT_PRODUCT_ID`. Optionally set `PLAYWRIGHT_CHECKOUT_SECOND_PRODUCT_ID` to a published product from a different supplier, in the same currency. Use a test database because the test creates and cancels orders. Set `PLAYWRIGHT_PUBLIC_ONLY=1` for the anonymous scenario and `PLAYWRIGHT_BASE_URL` to reuse an already running frontend.
- The default CI runs Java, PostgreSQL, frontend, container and anonymous Chromium checks. Credential-backed browser runs are manual and use a Clerk development instance.

See [the architecture notes](ARCHITECTURE.md) and [the MVP plan and verification](MVP-PLAN.md).

## Internship and later development

The internship team built the initial Clerk onboarding, catalogue, marketplace and cart. Contributors recorded in the source branch include Fahd Chafai, Ayoub Anlouf, Saad Hamdouch, Tarik and amineMesqini. Fahd's work includes onboarding validation and locale preferences, catalogue migrations and category APIs, and the multi-supplier cart and address work from US-25 through US-27.

The portfolio snapshot begins at `1ddbca2`, derived from the team's `Fahd` branch at `2db9203`. Subsequent commits add checkout, purchase tracking, supplier fulfillment, commission administration, and verification. They are post-internship work.
