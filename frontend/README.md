# B2B Vista frontend

The Next.js App Router defines public pages and localized establishment and supplier portals under `app/[locale]`. Checkout and order screens use RTK Query for the REST API. Locale-specific layouts preserve French, English and Arabic, including Arabic right-to-left direction.

See the [root README](../README.md) for the API, Clerk and PostgreSQL setup. Copy `.env.example` to `.env.local`, then run `npm ci` and `npm run dev` with Node.js 24.15 or later in the Node 24 line.

- `NEXT_PUBLIC_API_URL` is how a browser reaches the API.
- `SERVER_API_URL` is optional for local development. In Compose, it points to the API container for server-rendered product details.
- Clerk's public key is compiled into the browser bundle. Load the secret key only into the server runtime.
- Use `npm test`, `npx tsc --noEmit`, `npm run lint` and `npm run build`. The root README describes the Playwright fixtures.
