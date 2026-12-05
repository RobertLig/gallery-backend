# Gallery Backend

Quarkus REST API for the Artistry Gallery application. The backend and frontend are maintained as separate projects and Git repositories.

## Features

- Google OAuth authentication with JWT and refresh token cookies
- User management with roles (USER, ADMIN), phone numbers, and locale
- Painting CRUD with photo management via Supabase S3
- Auction system (1-hour auctions, bidding)
- Shopping cart functionality
- Stripe checkout integration (cards, BLIK, Przelewy24)
- i18n support (English/Polish) based on Accept-Language header
- Exception mappers with translated error messages

## Local Development

### Prerequisites

- Java 21
- Maven
- Docker (for Dev Services)

### Running in Development

```bash
mvn quarkus:dev
```

The dev profile uses Quarkus Dev Services for:
- PostgreSQL (automatically started in Docker)
- Localstack (S3-compatible storage for testing)

Dev mode applies the Flyway migrations at startup and validates the Hibernate schema. This also creates the database-backed API rate-limit table used by Google sign-in.

### Local Environment Variables

Create a `.env` file in the project root (gitignored):

```bash
# Google OAuth
GOOGLE_CLIENT_ID=995827113545-eljgj7lpk0jannjvieacsgc932r1kh9h.apps.googleusercontent.com

# Admin configuration
ADMIN_EMAIL=your-admin-email@gmail.com

# CORS
CORS_ORIGINS=http://localhost:3000
FRONTEND_BASE_URL=http://localhost:3000

# Database (Dev Services uses defaults, these are for custom setup)
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/gallery
QUARKUS_DATASOURCE_USERNAME=quarkus
QUARKUS_DATASOURCE_PASSWORD=quarkus

# S3 (Dev Services uses Localstack, these are for custom setup)
SUPABASE_S3_BUCKET=gallery-bucket
SUPABASE_S3_ENDPOINT=http://localhost:4566
SUPABASE_S3_REGION=us-east-1
SUPABASE_S3_ACCESS_KEY_ID=test
SUPABASE_S3_SECRET_ACCESS_KEY=test

# Stripe (test mode)
STRIPE_SECRET_KEY=sk_test_...
STRIPE_WEBHOOK_SECRET=whsec_...

# Collection address
COLLECTION_ADDRESS="Your address here"

# JWT (dev mode generates keys in target/)
JWT_SIGNING_KEY_LOCATION=target/jwt-private.pem
JWT_VERIFY_PUBLIC_KEY_LOCATION=target/jwt-public.pem
```

### Generate JWT Keys for Local Development

```bash
mkdir -p target
openssl genpkey -algorithm RSA -out target/jwt-private.pem -pkeyopt rsa_keygen_bits:2048
openssl pkey -in target/jwt-private.pem -pubout -out target/jwt-public.pem
```

## Production Deployment (Render)

### Environment Variables

Set these in your Render dashboard:

```bash
# CORS (replace with your Cloudflare Pages URL)
CORS_ORIGINS=https://your-site.pages.dev
FRONTEND_BASE_URL=https://your-site.pages.dev

# Google OAuth
GOOGLE_CLIENT_ID=995827113545-eljgj7lpk0jannjvieacsgc932r1kh9h.apps.googleusercontent.com

# Admin configuration
ADMIN_EMAIL=your-admin-email@gmail.com

# Neon PostgreSQL
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://your-neon-host/your-database
QUARKUS_DATASOURCE_USERNAME=your-username
QUARKUS_DATASOURCE_PASSWORD=your-password

# Supabase S3
SUPABASE_S3_BUCKET=gallery-bucket
SUPABASE_S3_ENDPOINT=https://your-project.supabase.co
SUPABASE_S3_REGION=us-east-1
SUPABASE_S3_ACCESS_KEY_ID=your-access-key
SUPABASE_S3_SECRET_ACCESS_KEY=your-secret-key

# Stripe (production keys)
STRIPE_SECRET_KEY=sk_live_...
STRIPE_WEBHOOK_SECRET=whsec_...

# Collection address
COLLECTION_ADDRESS="Your address here"

# JWT keys (uploaded as secret files)
JWT_SIGNING_KEY_LOCATION=/etc/secrets/jwt-private.pem
JWT_VERIFY_PUBLIC_KEY_LOCATION=/etc/secrets/jwt-public.pem
```

### Secret Files

Upload these files in Render's secret files section:

1. `jwt-private.pem` - Your RSA private key for signing JWTs
2. `jwt-public.pem` - Your RSA public key for verifying JWTs

### Generate Production JWT Keys

```bash
openssl genpkey -algorithm RSA -out jwt-private.pem -pkeyopt rsa_keygen_bits:2048
openssl pkey -in jwt-private.pem -pubout -out jwt-public.pem
```

### Google OAuth Configuration

Add your production frontend URL to Google OAuth console:
- Authorized JavaScript origins: `https://your-site.pages.dev`
- Authorized redirect URIs: `https://your-site.pages.dev`

### Stripe Configuration

1. Create a Stripe account and enable Polish Złoty (PLN)
2. Enable payment methods: Cards, BLIK, Przelewy24
3. Set webhook endpoint: `https://your-render-app.onrender.com/api/v1/payments/stripe/webhook`
4. Subscribe to events:
   - `checkout.session.completed`
   - `checkout.session.expired`
   - `checkout.session.async_payment_succeeded`
   - `checkout.session.async_payment_failed`

### Supabase Configuration

1. Create a private bucket for painting photos
2. Configure CORS policy to allow your frontend origin
3. Allow `GET` and `PUT` requests with `Content-Type` header

In local development, Quarkus Dev Services creates the `gallery-local` bucket. At startup, the backend configures its CORS rules from `CORS_ORIGINS` (default `http://localhost:3000`) so browser photo uploads work without manually configuring LocalStack.

Painting text is stored in English and Polish. The admin Studio can request an editable translation for title, description, and medium through MyMemory; translations are optional and the English text remains the fallback when Polish is empty. Set `MYMEMORY_API_URL` only when using an alternate compatible translation endpoint.

## API Endpoints

### Authentication
- `POST /api/v1/auth/google` - Exchange Google ID token for JWT
- `POST /api/v1/auth/refresh` - Refresh access token
- `POST /api/v1/auth/logout` - Logout

### Users
- `GET /api/v1/users/me` - Get current user profile
- `PATCH /api/v1/users/me` - Update user profile (phone)
- `DELETE /api/v1/users/me` - Delete the authenticated user's account
- `GET /api/v1/users/me/export` - Download a JSON export of the authenticated user's profile, orders, bids, and cart
- `GET /api/v1/contact` - Get admin contact info (authenticated only)

### Paintings
- `GET /api/v1/paintings` - List paintings (public, paginated)
- `GET /api/v1/paintings/{id}` - Get painting details (public)
- `POST /api/v1/admin/paintings` - Create painting (admin only)
- `PATCH /api/v1/admin/paintings/{id}` - Update painting (admin only)
- `DELETE /api/v1/admin/paintings/{id}` - Delete painting (admin only)
- `POST /api/v1/admin/paintings/{id}/photos/upload-intent` - Request photo upload (admin only)
- `POST /api/v1/admin/paintings/{id}/photos/{photoId}/complete` - Complete photo upload (admin only)

### Auctions
- `GET /api/v1/auctions` - List active auctions (public)
- `GET /api/v1/auctions/{id}` - Get auction details (public)
- `POST /api/v1/admin/paintings/{id}/auction` - Start auction (admin only)
- `POST /api/v1/auctions/{id}/bids` - Place bid (authenticated)
- `POST /api/v1/auctions/{id}/checkout` - Checkout winning bid (authenticated)

### Cart
- `GET /api/v1/cart` - Get cart (authenticated)
- `POST /api/v1/cart/items` - Add painting to cart (authenticated)
- `DELETE /api/v1/cart/items/{paintingId}` - Remove from cart (authenticated)
- `POST /api/v1/checkout/cart` - Checkout cart (authenticated)

### Orders
- `GET /api/v1/checkout/orders` - Get order history (authenticated)
- `GET /api/v1/checkout/orders/{id}` - Get order details (authenticated owner)
- `GET /api/v1/checkout/orders/{id}/collection-details` - Get collection address (paid orders)
- `GET /api/v1/admin/orders` - List all orders (admin only)
- `GET /api/v1/admin/audit` - List admin action audit entries (admin only)
- `POST /api/v1/admin/orders/{id}/pickup/ready` - Mark a paid order ready for collection (admin only)
- `POST /api/v1/admin/orders/{id}/pickup/collected` - Mark a ready order collected (admin only)
- `POST /api/v1/admin/orders/{id}/refund` - Request a full refund for a paid, not-yet-collected order (admin only)

### Operational endpoints

- `GET /q/health/live` and `GET /q/health/ready` - Quarkus liveness and readiness probes; readiness checks PostgreSQL connectivity.
- `GET /q/openapi` and `/q/swagger-ui` - OpenAPI document and interactive API documentation.

### Payments
- `POST /api/v1/payments/stripe/webhook` - Stripe webhook handler

## Testing

```bash
mvn test
```

## Project Structure

```
src/main/java/com/robert/gallery/
  api/             REST resources and DTOs
  api/error/       Exception mappers and error format
  auth/            Google OAuth, JWT, refresh tokens
  config/          Security and application configuration
  domain/          Entities, enums, domain logic
  i18n/            Accept-Language resolution
  mapper/          Entity-to-DTO mapping
  repository/      Panache repositories
  service/         Business logic and transactions
  storage/         S3 presigning and cleanup
src/main/resources/
  db/migration/    Flyway migrations
  i18n/            English and Polish messages
src/test/java/     Integration and unit tests
```

## Initial API

- `GET /api/v1/health` — public liveness check.
- `POST /api/v1/auth/google` — exchange a Google ID token for a short-lived access JWT and an HttpOnly refresh cookie.
- `POST /api/v1/auth/refresh` and `POST /api/v1/auth/logout` — rotate or revoke the refresh session.
- `GET/PATCH /api/v1/users/me` — read the authenticated user's profile or update their optional phone number.
- `DELETE /api/v1/users/me` — delete the authenticated user's account; deletion is blocked for accounts with auction commitments or pending payments.
- `GET /api/v1/users/me/export` — download a private JSON export of the signed-in user's profile, order history, bids, and cart. The response is marked `Cache-Control: no-store`.
- `GET /api/v1/contact` — authenticated users can get the configured gallery phone number and collection-only policy.
- `GET /api/v1/cart`, `POST /api/v1/cart/items`, and `DELETE /api/v1/cart/items/{paintingId}` — authenticated shopping-cart operations.
- `POST /api/v1/checkout/cart` — create a Stripe Checkout session for available cart items.
- `POST /api/v1/auctions/{id}/checkout` — winning bidder creates a Stripe Checkout session after the auction ends.
- `GET /api/v1/checkout/orders/{id}` — authenticated owner checks payment status.
- `GET /api/v1/checkout/orders` — authenticated buyer's paginated order history.
- `GET /api/v1/admin/orders` — admin-only paginated order list with buyer contact details.
- `POST /api/v1/admin/orders/{id}/pickup/ready` and `/api/v1/admin/orders/{id}/pickup/collected` — admin-only pickup lifecycle updates for paid orders; buyers see `pickupStatus` in their order responses and history.
- `POST /api/v1/admin/orders/{id}/refund` — requests a full Stripe refund only before collection. Orders move to `REFUND_PENDING` until Stripe confirms success, then `REFUNDED`; a scheduled reconciler checks pending refunds. The request is idempotent and contains no client-supplied amount.
- `GET /api/v1/admin/audit` — paginated admin-only audit history of painting, photo, auction, pickup, and refund actions. Entries avoid recording order values or buyer contact details; actor references are anonymized if the admin account is removed.

Health probes are available at `/q/health/live` and `/q/health/ready`. The readiness response includes a PostgreSQL connectivity check. OpenAPI is available at `/q/openapi` and Swagger UI at `/q/swagger-ui`. Production console logs use JSON format.

Sign-in, bidding, and checkout requests have PostgreSQL-backed fixed-window limits shared across app instances: defaults are 10 Google login attempts per 10 minutes, 30 bids per minute, and 5 checkout attempts per minute per source IP and endpoint group. Override them with `AUTH_RATE_LIMIT_REQUESTS`, `AUTH_RATE_LIMIT_WINDOW_SECONDS`, `BID_RATE_LIMIT_REQUESTS`, `BID_RATE_LIMIT_WINDOW_SECONDS`, `CHECKOUT_RATE_LIMIT_REQUESTS`, and `CHECKOUT_RATE_LIMIT_WINDOW_SECONDS`. Production uses forwarded client addresses; ensure the app is reachable only through Render's trusted proxy, which must overwrite/append forwarded address headers, or the effective client key may be incorrect.
- `GET /api/v1/checkout/orders/{id}/collection-details` — paid order owner or admin retrieves the collection address.
- `GET /api/v1/checkout/orders/pending` and `POST /api/v1/checkout/orders/{id}/session` — list pending orders and safely retry session creation.
- `POST /api/v1/payments/stripe/webhook` — Stripe-signed payment and expiration events.
- `GET /api/v1/paintings` and `GET /api/v1/paintings/{id}` — public, paginated catalog (drafts excluded).
- `/api/v1/admin/paintings` — admin-only painting CRUD, filtering, and photo management.
- `GET /api/v1/auctions` and `GET /api/v1/auctions/{id}` — public active-auction list and auction details.
- `POST /api/v1/admin/paintings/{id}/auction` — admin starts a one-hour auction at the painting's listed price.
- `POST /api/v1/auctions/{id}/bids` — authenticated users place bids above the current price.
- Errors use a stable JSON shape and messages follow `Accept-Language` (`en` or `pl`).

Set `GOOGLE_CLIENT_ID` to the same OAuth client ID used by the frontend and `ADMIN_EMAIL` to the verified Google account that should receive the `ADMIN` role. New users otherwise receive `USER`. The server validates Google ID tokens against Google's signing keys and the configured audience. Access tokens last 15 minutes; refresh tokens are random, rotated on use, and stored only as SHA-256 hashes.

Production refresh cookies use `SameSite=None; Secure` by default so the Cloudflare Pages frontend can call the Render API with credentials. Set `CORS_ORIGINS` to the exact frontend origin. Production also requires the configured JWT signing and verification key files.

Painting prices are stored as integer minor units (`priceMinor`) in the single configured `GALLERY_CURRENCY` (default `PLN`). The API returns both `priceMinor` and the ISO currency code. Catalog filters include `q`, `medium`, `minPrice`, `maxPrice`, `minYear`, `maxYear`, `status`, `sort`, `page`, and `size`; sorting options are `recent`, `oldest`, `price-asc`, and `price-desc`.

Only admins can request photo uploads. The API creates an upload intent and returns a five-minute presigned PUT URL for JPEG, PNG, or WebP files up to 5 MB (5,000,000 bytes). The browser uploads directly to the private S3 bucket, then calls the photo completion endpoint. Public painting responses use 15-minute presigned GET URLs. Each painting supports up to 10 ordered photos; photos are deleted from S3 when removed, and painting deletion cleans up all associated objects. Configure the Supabase bucket's CORS policy to allow the frontend origin and browser `GET`/`PUT` requests with the `Content-Type` header.

Auctions last exactly one hour and start at the painting's listed price. The API serializes bids per auction and only accepts a bid above the current amount; the active state is determined from the server's UTC clock. An active auction prevents that painting from being edited or deleted. After an auction with bids ends, the painting is held for its winner for 24 hours; an unpaid painting becomes available for relisting when this deadline passes.

The shopping cart is persistent per authenticated user, contains unique painting entries, and is not a reservation until checkout. Adding a painting requires it to be available and not in an active auction. If a painting later becomes unavailable, it remains in the cart marked `purchasable: false`; the cart total includes only currently purchasable items. Removing a painting is idempotent.

Checkout uses Stripe-hosted payment pages, with PLN amounts sent from server-side price snapshots. Configure `STRIPE_SECRET_KEY` and `STRIPE_WEBHOOK_SECRET` in `.env` and production secrets; never expose them to the frontend. Set the Stripe webhook endpoint to `/api/v1/payments/stripe/webhook` and subscribe to `checkout.session.completed`, `checkout.session.expired`, `checkout.session.async_payment_succeeded`, and `checkout.session.async_payment_failed`. The Checkout Session offers card, BLIK, and Przelewy24 when enabled for the Stripe account. Cart checkout sessions last 31 minutes (Stripe requires at least 30 minutes); auction winners must complete payment within 24 hours after auction end. Paintings are reserved until Stripe confirms payment or session expiry, then become sold or available. When an asynchronous payment method reports that payment is pending, inventory remains reserved for up to 48 hours while Stripe completes or fails processing. A scheduled reconciler queries Stripe for expired sessions if webhooks are delayed. Return URLs point to `/checkout/success` (or the auction's corresponding success path); the frontend must check order status through the authenticated API and must not treat a redirect as proof of payment.

All orders are marked `fulfillmentMode: "PICKUP"`; shipping is not offered. Set `ADMIN_EMAIL` to your Google account and add your phone number to your own profile. Authenticated buyers can retrieve it from `GET /api/v1/contact` to arrange collection. Anonymous visitors cannot access the private contact number. Set `COLLECTION_ADDRESS` as a private environment variable. The address is returned only to an order owner after payment confirmation or to an admin; it is never included in public painting or checkout responses.

Users, including the gallery administrator, can delete their own account with `DELETE /api/v1/users/me`. The operation is rejected while the user has a pending payment or one of their bids is in an active auction or its 24-hour winner payment period. Deletion removes refresh sessions and cart entries, while preserving historical checkout records and bids without their user association. User avatars currently reference Google profile URLs; the backend does not store user-uploaded files.

Stripe charges transaction fees for completed payments; test mode is free. Production checkout requires a verified Stripe account and enabled payment methods. Stripe payouts can be settled to an eligible PKO Bank Polski account.

For local development, create a throwaway RSA key pair under ignored `target/` before starting Quarkus:

```bash
mkdir -p target
openssl genpkey -algorithm RSA -out target/jwt-private.pem -pkeyopt rsa_keygen_bits:2048
openssl pkey -in target/jwt-private.pem -pubout -out target/jwt-public.pem
```

The dev profile signs and verifies access JWTs with this key pair. Keep these local keys out of Git; use separate production secret files in Render.

## Planned backend layout

```text
src/main/java/com/robert/gallery/
  api/             REST resources and request/response contracts
  api/error/       API error format, domain exceptions, exception mappers
  auth/            Google sign-in, access JWT, refresh-cookie lifecycle
  config/          application/security configuration
  domain/          entities, enums, and domain rules
  i18n/            Accept-Language resolution and message lookup
  mapper/          entity-to-DTO mapping
  repository/      Panache persistence queries
  service/         use cases and transaction boundaries
  storage/         Supabase S3 presigning and object cleanup
src/main/resources/
  db/migration/    versioned Flyway migrations
  i18n/            English and Polish server messages
src/test/java/     endpoint, service, and persistence tests
```
