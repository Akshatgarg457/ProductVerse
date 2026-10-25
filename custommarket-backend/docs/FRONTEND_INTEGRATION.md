# Frontend Integration Guide

Everything in this document was read from the controllers, DTOs and configuration in this
repository, and the request/response examples marked *verified* were captured from a live run
of the backend. Endpoint paths are exact — there are no invented routes.

---

## 1. Base URL

| Environment | Backend base URL | Notes |
| --- | --- | --- |
| Local development | `http://localhost:8080` | Started with `./mvnw.cmd spring-boot:run` |
| Production | supplied by the host | **Not hardcoded anywhere in this repository** |

Every route below is relative to that base URL and every route is prefixed with `/api`.

There is no context path (`server.servlet.context-path` is unset), so the full URL of, for
example, the login route is `http://localhost:8080/api/auth/login`.

The frontend must build its own URLs from a `VITE_API_BASE_URL`-style environment variable
(see [section 9](#9-frontend-environment-variables)).

---

## 2. Development frontend origin

The React dev server (Vite default) runs on **`http://localhost:5173`**, and that origin is the
built-in development default for CORS. Nothing has to be set to develop locally.

If the dev server runs on another port, export `CORS_ALLOWED_ORIGINS` before starting the
backend — see the next section.

---

## 3. CORS configuration

CORS is defined in `config/CorsConfig.java` and wired into Spring Security in
`config/SecurityConfig.java` via `.cors(cors -> cors.configurationSource(corsConfigurationSource))`.
Registering the source explicitly puts the `CorsFilter` **ahead of the authorization filter and
ahead of `JwtAuthenticationFilter`**, so browser preflight requests are answered without a JWT
instead of being rejected as anonymous.

### Allowed origins

Origins come from the `cors.allowed-origins` property, which defaults to the development origin
and can be overridden by an environment variable:

```properties
cors.allowed-origins=${CORS_ALLOWED_ORIGINS:http://localhost:5173}
```

Comma-separated, no trailing slash, scheme included:

```bash
# one origin
export CORS_ALLOWED_ORIGINS="http://localhost:5173"

# several origins
export CORS_ALLOWED_ORIGINS="http://localhost:5173,https://shop.example.com"
```

An `Origin` that is not on the list is rejected with **`403` and no `Access-Control-Allow-Origin`
header**, so the browser blocks the response. Requests with **no** `Origin` header are not CORS
requests at all and pass through untouched — server-to-server calls, curl and the test suite are
unaffected by this configuration.

### What the preflight response looks like (verified)

`OPTIONS /api/categories` with `Origin: http://localhost:5173`,
`Access-Control-Request-Method: POST`, `Access-Control-Request-Headers: authorization,content-type`:

```
HTTP/1.1 200
Access-Control-Allow-Origin: http://localhost:5173
Access-Control-Allow-Methods: GET,POST,PUT,PATCH,DELETE,OPTIONS
Access-Control-Allow-Headers: authorization, content-type
Access-Control-Max-Age: 3600
Vary: Origin
Vary: Access-Control-Request-Method
Vary: Access-Control-Request-Headers
Content-Length: 0
```

| Setting | Value |
| --- | --- |
| Allowed methods | `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS` |
| Allowed request headers | `Authorization`, `Content-Type`, `Accept` |
| `Access-Control-Allow-Credentials` | **not sent** (`allowCredentials=false`) |
| `Access-Control-Expose-Headers` | **not sent** — no response header is exposed beyond the CORS-safelisted set |
| Preflight cache | 3600 s |
| Applies to | `/**` |

### Credentials

`allowCredentials` is deliberately `false`. Authentication is a bearer token in the
`Authorization` header; the API is stateless and never reads or sets cookies. Because credentials
are off, it is also structurally impossible to combine a wildcard origin with a credentialed
request — the two never appear together.

**Consequence for the frontend:** do not use `fetch(..., { credentials: 'include' })` or
`axios`' `withCredentials: true`. They are unnecessary here and would make the browser reject the
response, since the server does not send `Access-Control-Allow-Credentials`. Store the JWT in
memory or `localStorage` and send it as a header.

### Request headers the frontend must send

| Header | Value |
| --- | --- |
| `Content-Type` | `application/json` for every request with a body |
| `Authorization` | `Bearer <token>` for authenticated routes |

Only `Authorization`, `Content-Type` and `Accept` are pre-approved. A custom header (for example
`X-Request-Id`) will fail preflight until it is added to `CorsConfig`.

---

## 4. JWT authentication

Tokens are HS256-signed JWTs produced by `security/JwtService.java`.

- Subject: the **username** (not the email, not the user id).
- Lifetime: `jwt.expiration` = `86400000` ms = **24 hours**. There is no refresh token and no
  revocation list — an issued token stays valid until it expires.
- Signing secret: `jwt.secret`, supplied by `JWT_SECRET`. The repository default is a
  development-only value; the `prod` profile has **no** default and refuses to start without it
  (verified: startup fails with `Could not resolve placeholder 'JWT_SECRET'`).

Send it exactly like this:

```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

`security/JwtAuthenticationFilter.java` reads that header on every request, resolves the user
through `CustomUserDetailsService` and populates the security context. A missing, malformed or
expired token simply leaves the request anonymous — the filter never rejects it — so a protected
route then answers `401` and an admin route answers `401` as well.

Roles are `USER` and `ADMIN` (`model/Role.java`). Authorisation is enforced in two places, and the
two produce **different messages** for `403`:

| Where | Trigger | Body |
| --- | --- | --- |
| `SecurityConfig` URL rules | e.g. `POST /api/categories` as `USER` | `{"message":"Forbidden"}` |
| `@PreAuthorize` on a controller method | e.g. `POST /api/products` as `USER` | `{"message":"Access Denied"}` |

Both are `403`. Match on the status code, not the message.

### Public vs authenticated routes

Public (no token):

- `POST /api/auth/register`, `POST /api/auth/login`
- all `GET /api/categories*`
- all `GET /api/products*`, `GET /api/products/{productId}/variants`
- all `GET /api/marketplace/**`
- `GET /api/products/{productId}/votes/count`, `GET /api/designs/{designId}/votes/count`,
  `GET /api/designs/{designId}/likes/count`

Everything else requires a token; the `/api/admin/**` group additionally requires `ADMIN`.

---

## 5. Registration and login

### `POST /api/auth/register` — public

Request (`dto/RegisterRequest.java`):

```json
{
  "name": "Front End",
  "email": "fe@example.com",
  "username": "feuser",
  "password": "supersecret1"
}
```

| Field | Rules |
| --- | --- |
| `name` | required, ≤ 100 chars |
| `email` | required, valid email, ≤ 255 chars |
| `username` | required, 3–50 chars |
| `password` | required, 8–72 chars |

There is **no `role` field** — every self-registered account is a `USER`. Admin accounts are
created in the database.

Response `201 Created` (verified):

```json
{
  "token": null,
  "userId": 1,
  "name": "Front End",
  "username": "feuser",
  "email": "fe@example.com",
  "role": "USER"
}
```

> **Important:** registration does **not** return a usable token. `AuthService.register` leaves
> `token` null. The frontend must call `/api/auth/login` immediately after a successful
> registration to obtain one.

### `POST /api/auth/login` — public

Request (`dto/LoginRequest.java`) — note the field name is `emailOrUsername`, it accepts either:

```json
{ "emailOrUsername": "feuser", "password": "supersecret1" }
```

Response `200 OK` (verified, token truncated):

```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "userId": 1,
  "name": "Front End",
  "username": "feuser",
  "email": "fe@example.com",
  "role": "USER"
}
```

The token is ~175 characters. Bad credentials produce `401 {"message":"Invalid credentials"}`.

### `GET /api/users/me` — authenticated

Response (verified):

```json
{
  "id": 1,
  "name": "Front End",
  "email": "fe@example.com",
  "username": "feuser",
  "profileImage": null,
  "role": "USER",
  "createdAt": "2026-10-05T15:16:41.052057",
  "updatedAt": "2026-10-05T15:16:41.052057"
}
```

`UserResponse` never contains a password hash. `PUT /api/users/me` takes
`{ name, username, profileImage }` (email is not editable), `PUT /api/users/me/password` takes
`{ currentPassword, newPassword }` and returns `204`.

Timestamps are ISO-8601 `LocalDateTime` **without** a timezone or `Z` suffix.

---

## 6. Error responses

All errors are `application/json`. There are exactly two shapes.

### Shape A — single message

```json
{ "message": "Category not found" }
```

Used for 401, 403, 404, 405, 409, 500 and any other non-validation failure.

### Shape B — validation, flat field → message map

```json
{
  "name": "Name is required",
  "email": "Email must be valid",
  "password": "Password is required"
}
```

`400 Bad Request` from `@Valid` body failures only. There is **no `message` key** in this shape —
iterate the keys to render per-field errors next to the inputs.

### Status codes actually produced (all verified against a live run)

| Status | When | Body |
| --- | --- | --- |
| `400` | Bean-validation failure on a request body | Shape B, field → message |
| `400` | Body missing or not parseable JSON | `{"message":"Malformed or missing request body"}` |
| `400` | Path/query parameter of the wrong type, e.g. `GET /api/categories/abc` | `{"message":"Invalid value for parameter 'id'"}` |
| `400` | Bad `sort` value on `GET /api/marketplace/products` | `{"message":"Invalid sort option. Allowed values: price_asc, price_desc, name_asc, name_desc"}` |
| `401` | No token / invalid token / expired token on a protected route | `{"message":"Unauthorized"}` |
| `401` | Wrong password or unknown account on login | `{"message":"Invalid credentials"}` |
| `403` | Authenticated but not allowed — URL rule | `{"message":"Forbidden"}` |
| `403` | Authenticated but not allowed — `@PreAuthorize` | `{"message":"Access Denied"}` |
| `403` | Request carries an `Origin` that is not on the allow list | empty body, no CORS header |
| `404` | Existing resource not found, or not owned by the caller | `{"message":"Category not found"}`, `{"message":"Design not found"}`, … (service-defined) |
| `404` | No route matches the path | `{"message":"Not Found"}` |
| `405` | Route exists but not for that HTTP verb | `{"message":"Method Not Allowed"}` |
| `409` | Duplicate email / username / category name | `{"message":"Email is already registered"}` |
| `500` | Any unhandled server-side failure | `{"message":"Internal server error"}` |

`204 No Content` (empty body) is returned by `DELETE /api/categories/{id}`,
`DELETE /api/products/{id}`, `DELETE /api/designs/{id}`, `DELETE /api/cart/items/{itemId}`,
`DELETE /api/cart`, the unlike/unvote routes, `PUT /api/users/me/password` and
`DELETE /api/comments/{commentId}`.

### What is never returned

`exception/GlobalExceptionHandler.java` ends with a catch-all `@ExceptionHandler(Exception.class)`
so that nothing falls through to the container's `/error` body. That fallback is the one place in a
Spring Boot app that renders a stack trace and the raw exception message, and its raw message can
contain SQL text and internal file paths. As a result no response can contain:

- stack traces (`trace` key)
- the exception class name (`exception` key)
- SQL statements or JDBC URLs
- internal file paths
- secrets or provider credentials — an unexpected failure is always reported as
  `{"message":"Internal server error"}` and logged server-side instead

`spring.web.error.include-stacktrace`, `include-message`, `include-exception` and
`include-binding-errors` are additionally pinned to their safe values in
`application.properties` as defence in depth. Note that Boot 4 renamed these keys: the old
`server.error.*` prefix is deprecated at *error* level and is **ignored**, not bound.

`403` responses to a disallowed `Origin` still carry **no** CORS header, which is intentional —
but error responses to an *allowed* origin do carry `Access-Control-Allow-Origin`, so the browser
lets the frontend read the error body (verified: `GET /api/users/me` without a token returns
`401` **with** `Access-Control-Allow-Origin: http://localhost:5173`).

### Ownership errors are reported as 404

Callers are identified only from the JWT, never from a request parameter. When a user asks for
another user's design, cart, order or payment, the service does not find it *for that user* and the
API returns `404`, not `403`. The frontend should not expect `403` for "not yours".

---

## 7. Pagination

Only **one** endpoint is paginated: `GET /api/admin/users` (admin only).

```
GET /api/admin/users?page=0&size=10
```

`page` is **zero-based**, default `0`; `size` defaults to `10`. The response is a Spring Data
`Page<UserResponse>`:

```json
{
  "content": [ { "id": 1, "name": "…", "role": "USER", "…": "…" } ],
  "page": { "size": 10, "number": 0, "totalElements": 42, "totalPages": 5 }
}
```

Read the rows from `content` and the counters from `page`.

Every other list endpoint (`/api/products`, `/api/categories`, `/api/orders`, `/api/cart`,
`/api/marketplace/**`, `/api/designs/**`, `/api/admin/orders`, …) returns a **plain JSON array**
with no pagination, no limit and no total. Client-side paging is required for those.

---

## 8. Endpoint groups

Legend: 🔓 public · 🔑 any authenticated user · 🛡️ `ADMIN` only.

### Auth — `/api/auth`

| Method | Path | Access |
| --- | --- | --- |
| POST | `/api/auth/register` | 🔓 |
| POST | `/api/auth/login` | 🔓 |

### Current user — `/api/users`

| Method | Path | Access | Returns |
| --- | --- | --- | --- |
| GET | `/api/users/me` | 🔑 | `UserResponse` |
| PUT | `/api/users/me` | 🔑 | `UserResponse` |
| PUT | `/api/users/me/password` | 🔑 | `204` |

### Categories — `/api/categories`

| Method | Path | Access | Returns |
| --- | --- | --- | --- |
| GET | `/api/categories` | 🔓 | `CategoryResponse[]` (all, including inactive) |
| GET | `/api/categories/active` | 🔓 | `CategoryResponse[]` (active only) |
| GET | `/api/categories/{id}` | 🔓 | `CategoryResponse` |
| POST | `/api/categories` | 🛡️ | `201 CategoryResponse` |
| PUT | `/api/categories/{id}` | 🛡️ | `CategoryResponse` |
| DELETE | `/api/categories/{id}` | 🛡️ | `204` (deactivates, does not delete the row) |

`CategoryResponse`: `id, name, description, imageUrl, active, createdAt, updatedAt`.
Prefer `/api/categories/active` for storefront navigation.

### Products — `/api/products`

| Method | Path | Access | Returns |
| --- | --- | --- | --- |
| GET | `/api/products` | 🔓 | `ProductResponse[]` (active only) |
| GET | `/api/products/search?name=` | 🔓 | `ProductResponse[]` — `name` is required |
| GET | `/api/products/category/{categoryId}` | 🔓 | `ProductResponse[]` |
| GET | `/api/products/{id}` | 🔓 | `ProductResponse` |
| GET | `/api/products/{productId}/designs` | 🔓 | `DesignResponse[]` |
| POST | `/api/products` | 🛡️ | `ProductResponse` |
| PUT | `/api/products/{id}` | 🛡️ | `ProductResponse` |
| DELETE | `/api/products/{id}` | 🛡️ | `204` (deactivates) |

`ProductResponse`: `id, name, description, basePrice, imageUrl, customizable, active, categoryId,
categoryName, createdAt, updatedAt`.

### Product variants — `/api/products/{productId}/variants`

| Method | Path | Access | Returns |
| --- | --- | --- | --- |
| GET | `/api/products/{productId}/variants` | 🔓 | `ProductVariantResponse[]` |
| POST | `/api/products/{productId}/variants` | 🛡️ | `ProductVariantResponse` |
| PUT | `/api/products/{productId}/variants/{variantId}` | 🛡️ | `ProductVariantResponse` |

`ProductVariantResponse`: `id, productId, color, size, price, stock, imageUrl, createdAt,
updatedAt`. A cart item references a **variant id**.

### Marketplace — `/api/marketplace` (all 🔓 GET)

| Path | Returns / query parameters |
| --- | --- |
| `/api/marketplace/products` | `ProductResponse[]`; optional `categoryId`, `search`, `minPrice`, `maxPrice`, `sort` |
| `/api/marketplace/products/search?name=` | `ProductResponse[]`; `name` required |
| `/api/marketplace/products/top` | `VoteRankingResponse[]` |
| `/api/marketplace/products/{id}` | `ProductResponse` |
| `/api/marketplace/products/{id}/variants` | `ProductVariantResponse[]` |
| `/api/marketplace/categories/{categoryId}/products` | `ProductResponse[]` |
| `/api/marketplace/designs` | `DesignResponse[]`; optional `productId` |
| `/api/marketplace/voting` | `VoteRankingResponse[]` |
| `/api/marketplace/voting/{productId}` | `VoteRankingResponse` |

`sort` accepts exactly `price_asc`, `price_desc`, `name_asc`, `name_desc`. Omitting it sorts by
id; any other value is a `400`. Filtering and sorting happen in memory over active products —
there is no server-side paging here.

`VoteRankingResponse`: `targetType, targetId, targetName, voteCount`.

Use the `/api/marketplace/**` group for the public storefront — it never exposes inactive
products. Use `/api/products/**` for the admin catalogue.

### Designs — `/api/designs`

| Method | Path | Access | Returns |
| --- | --- | --- | --- |
| POST | `/api/designs` | 🔑 | `DesignResponse` |
| GET | `/api/designs/my` | 🔑 | `DesignResponse[]` (caller's own, private + community) |
| GET | `/api/designs/my/{id}` | 🔑 | `DesignResponse` |
| GET | `/api/designs/public` | 🔑 | `DesignResponse[]` (community-visible) |
| GET | `/api/designs/{id}` | 🔑 | `DesignResponse` |
| PUT | `/api/designs/{id}` | 🔑 owner | `DesignResponse` |
| PATCH | `/api/designs/{id}/publish` | 🔑 owner | `DesignResponse` (visibility → `COMMUNITY`) |
| PATCH | `/api/designs/{id}/private` | 🔑 owner | `DesignResponse` (visibility → `PRIVATE`) |
| DELETE | `/api/designs/{id}` | 🔑 owner | `204` |

There is **no** bare `GET /api/designs` — use `/my` or `/public`.

`DesignResponse`: `id, name, designData, thumbnailUrl, visibility, userId, username, productId,
productName, originalDesignId, createdAt, updatedAt`. `visibility` is `PRIVATE` or `COMMUNITY`.
`designData` is an opaque string (the canvas serialisation) up to 65 535 characters.

### Community — likes, comments, remixes

| Method | Path | Access |
| --- | --- | --- |
| POST | `/api/designs/{designId}/likes` | 🔑 |
| DELETE | `/api/designs/{designId}/likes` | 🔑 |
| GET | `/api/designs/{designId}/likes` | 🔑 → `LikeResponse[]` |
| GET | `/api/designs/{designId}/likes/count` | 🔓 → bare number, e.g. `7` |
| POST | `/api/designs/{designId}/comments` | 🔑 body `{ "content": "…" }` |
| GET | `/api/designs/{designId}/comments` | 🔑 → `CommentResponse[]` |
| PUT | `/api/comments/{commentId}` | 🔑 author |
| DELETE | `/api/comments/{commentId}` | 🔑 author → `204` |
| POST | `/api/designs/{designId}/remix` | 🔑 body `{ "name": "…" }` (optional) → `DesignResponse` |
| GET | `/api/designs/{designId}/remixes` | 🔑 → `RemixResponse[]` |

Note that these routes have **no class-level prefix** — the paths above are complete.

### Voting

| Method | Path | Access |
| --- | --- | --- |
| POST | `/api/products/{productId}/votes` | 🔑 → `ProductVoteResponse` |
| DELETE | `/api/products/{productId}/votes` | 🔑 → `204` |
| GET | `/api/products/{productId}/votes/count` | 🔓 → bare number |
| POST | `/api/designs/{designId}/votes` | 🔑 → `ProductVoteResponse` |
| DELETE | `/api/designs/{designId}/votes` | 🔑 → `204` |
| GET | `/api/designs/{designId}/votes/count` | 🔓 → bare number |

Voting and liking are toggles: `POST` to add, `DELETE` to remove, one per user per target. The
`count` routes return a raw JSON number, not an object.

### Cart — `/api/cart`

| Method | Path | Access | Body / returns |
| --- | --- | --- | --- |
| GET | `/api/cart` | 🔑 | `CartResponse` |
| POST | `/api/cart/items` | 🔑 | `{ "variantId": 1, "quantity": 2, "designId": 7? }` → `201 CartItemResponse` (400 if quantity exceeds variant stock) |
| PUT | `/api/cart/items/{itemId}` | 🔑 | `{ "quantity": 3 }` → `CartItemResponse` |
| DELETE | `/api/cart/items/{itemId}` | 🔑 | `204` |
| DELETE | `/api/cart` | 🔑 | `204` (clears the cart) |

`CartResponse`: `id, userId, items[], totalPrice`. `CartItemResponse`: `id, productId,
productName, designId, quantity, price, subtotal, createdAt`. The cart is created on demand — the
first `GET` returns an empty cart rather than `404`.

> `designId` on `POST /api/cart/items` is optional and attaches a saved design to the line item
> (customized purchase). The design must exist (404 otherwise), be owned by the caller or
> `COMMUNITY` (other users' private designs also return 404), and belong to the same product as
> the variant (`400 "Design does not belong to this product"`). Entries key on
> `(cart, product, design)` so repeat adds merge and re-price to the newest variant; checkout
> copies the design onto the resulting order item.

> `quantity` is validated against the variant's `stock`: `POST` fails with
> `400 "Insufficient stock: only N available for this variant"` when the requested amount — or the
> merged total after a repeat add — exceeds it. Stock is not decremented at purchase yet, and
> `PUT /api/cart/items/{itemId}` and checkout cannot revalidate it because cart and order rows do
> not store the variant; that enforcement is pending the `cart_items.variant_id` schema change.

> `CartItemResponse` echoes the product but **not** the `variantId` that was sent. Keep the
> variant in local state if the UI needs to highlight the selected size/colour.

### Checkout and orders

| Method | Path | Access | Body / returns |
| --- | --- | --- | --- |
| POST | `/api/checkout` | 🔑 | `{ "shippingAddress": "…" }` → `201 OrderResponse` |
| GET | `/api/orders` | 🔑 | `OrderResponse[]` (caller's own) |
| GET | `/api/orders/{orderId}` | 🔑 owner | `OrderResponse` |
| PATCH | `/api/orders/{orderId}/cancel` | 🔑 owner | `OrderResponse` |
| GET | `/api/admin/orders` | 🛡️ | `OrderResponse[]`; optional `?status=` |
| GET | `/api/admin/orders/{orderId}` | 🛡️ | `OrderResponse` |
| PATCH | `/api/admin/orders/{orderId}/status` | 🛡️ | `{ "status": "SHIPPED" }` → `OrderResponse` |

`OrderResponse`: `id, userId, status, paymentStatus, totalAmount, shippingAddress, items[],
createdAt`. `OrderItemResponse` mirrors `CartItemResponse`.

`status` is one of `PENDING`, `CONFIRMED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED`.
An invalid value is a `400`. Checkout consumes the cart and prices each line from the variant at
order time.

### Payments

| Method | Path | Access | Body / returns |
| --- | --- | --- | --- |
| POST | `/api/payments/initiate/{orderId}` | 🔑 | `{ "paymentMethod": "UPI" }` → `201 PaymentResponse` |
| POST | `/api/payments/{paymentId}/verify` | 🔑 | `PaymentResponse` |
| GET | `/api/payments/{paymentId}` | 🔑 owner | `PaymentResponse` |
| GET | `/api/payments/order/{orderId}` | 🔑 owner | `PaymentResponse` |
| GET | `/api/payments/history` | 🔑 | `PaymentResponse[]` (caller's own) |

`PaymentResponse`: `id, orderId, transactionId, amount, paymentMethod, status, paidAt,
createdAt`. `paymentMethod` is `CARD`, `UPI`, `NET_BANKING` or `COD`; `status` is `PENDING`,
`PAID`, `FAILED` or `REFUNDED`.

> **The payment gateway is a simulator.** `gateway/MockPaymentGateway.java` mints
> `MOCK-PAY-<uuid>` references and `verify` always succeeds with a `MOCK-TXN-<uuid>` transaction
> id. No money moves and no external provider is called. The two-step
> initiate → verify flow mirrors a real gateway so the UI can be built now, but **this must not be
> presented to users as real payment processing**, and a real `PaymentGateway` implementation has
> to replace the mock before production.

### Admin dashboard and analytics

| Method | Path | Access | Returns |
| --- | --- | --- | --- |
| GET | `/api/admin/dashboard/summary` | 🛡️ | `AdminDashboardResponse` |
| GET | `/api/admin/users?page=0&size=10` | 🛡️ | `Page<UserResponse>` — see [section 7](#7-pagination) |
| GET | `/api/admin/analytics/community` | 🛡️ | `CommunityAnalyticsResponse` |
| GET | `/api/admin/analytics/marketplace` | 🛡️ | `MarketplaceAnalyticsResponse` |
| GET | `/api/admin/analytics/overview` | 🛡️ | `AnalyticsOverviewResponse` |

`AdminDashboardResponse`: `totalUsers, totalProducts, totalCategories, totalDesigns, totalOrders,
pendingOrders, confirmedOrders, processingOrders, shippedOrders, deliveredOrders, cancelledOrders,
totalPaidAmount, recentOrders[]`. `CommunityAnalyticsResponse` carries
`DesignEngagementResponse[]` (`designId, designName, creatorId, creatorUsername, likeCount,
commentCount, remixCount`).

### Chatbot — `/api/chatbot`

| Method | Path | Access |
| --- | --- | --- |
| POST | `/api/chatbot/message` | 🔑 body `{ "message": "…" }` (≤ 1000 chars) |

Response is always `200`:

```json
{ "reply": "…", "available": true }
```

`available` is `false` when the provider is not configured or the call failed, and `reply` then
holds a ready-to-display fallback sentence — **the endpoint never returns an error for a provider
problem**, so check `available` rather than the status code. See `docs/CHATBOT.md`.

### AI image generation — `/api/ai-image`

| Method | Path | Access |
| --- | --- | --- |
| POST | `/api/ai-image/generate` | 🔑 body `{ "prompt": "…" (≤ 500 chars), "width"?, "height"? (64–1024) }` |

Response is always `200`:

```json
{ "imageUrl": "https://image.pollinations.ai/prompt/…", "available": true }
```

`available` is `false` (with `imageUrl` absent) when the image provider fails, times out, or is
exhausted — same graceful-degradation contract as the chatbot. `imageUrl` is a public URL the
browser can load directly; it is suitable for `Product.imageUrl` / `Design.thumbnailUrl`
(≤ 2048 chars). Client-side validation errors return the standard flat field map (`prompt`,
`width`, `height`). See `docs/AI_IMAGE.md`.

---

## 9. Frontend environment variables

The backend reads its own configuration from the process environment; nothing below is a backend
file to edit.

### Backend process

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `CORS_ALLOWED_ORIGINS` | no (dev) / **yes (prod)** | `http://localhost:5173` | Comma-separated browser origins allowed to call the API |
| `JWT_SECRET` | no (dev) / **yes (prod)** | development value | Base64 HMAC signing key, ≥ 32 bytes after decoding |
| `DB_URL` | no (dev) / **yes (prod)** | `jdbc:mysql://localhost:3306/custommarket_db` | JDBC URL |
| `DB_USERNAME` | no (dev) / **yes (prod)** | local dev user | Database user |
| `DB_PASSWORD` | no (dev) / **yes (prod)** | local dev password | Database password |
| `CHATBOT_API_KEY` | no | empty (chatbot disabled) | AI provider key |
| `CHATBOT_API_URL` | no | empty | AI provider endpoint |
| `CHATBOT_MODEL` | no | empty | AI provider model name |
| `IMAGE_API_URL` | no | `https://image.pollinations.ai/prompt/` | Image-generation endpoint base |
| `IMAGE_API_KEY` | no | empty | Image provider key (not needed for the free tier) |
| `IMAGE_MODEL` | no | empty | Image provider model (provider-specific) |
| `SPRING_PROFILES_ACTIVE` | for production | — | Set to `prod` to require every value above |

`application-prod.properties` intentionally has **no defaults**: activating the `prod` profile
without `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` and `CORS_ALLOWED_ORIGINS` fails at
startup instead of silently running with development settings.

No real credential is committed anywhere in this repository — the checked-in database user and
password are the local development values only, and the checked-in JWT secret is a
development-only placeholder.

### React app

| Variable | Example | Purpose |
| --- | --- | --- |
| `VITE_API_BASE_URL` | `http://localhost:8080` | Base URL prefixed to every `/api/...` path |

That is the only one strictly required. Optionally `VITE_CHATBOT_ENABLED` if the UI should hide
the assistant widget instead of relying on the `available` flag in the response.

A minimal axios setup:

```js
const api = axios.create({ baseURL: import.meta.env.VITE_API_BASE_URL });

api.interceptors.request.use((config) => {
  const token = getToken();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});
```

Do **not** set `withCredentials` (see [section 3](#3-cors-configuration)).

---

## 10. Known backend limitations

Things the frontend has to work around. None of them are fixed by this task — they are recorded so
the React client can be written against reality.

1. **`POST /api/auth/register` returns `token: null`.** Registration and login are two round trips.
2. **No refresh token, no logout endpoint, no token revocation.** A token is valid for its full
   24 h. "Log out" is a client-side operation: drop the token. Changing a password does not
   invalidate tokens already issued.
3. **No pagination on any list except `GET /api/admin/users`.** Catalogue, order history, cart,
   designs, comments and marketplace results all come back as one array.
4. **`CartItemResponse` omits `variantId`** even though `CartItemRequest` requires one, so the
   selected variant cannot be recovered from a cart read.
5. **`AdminController.java` and `AnalyticsController.java` are empty placeholder classes** with no
   mappings. The admin endpoints live in `AdminDashboardController`, `AdminUserController`,
   `AdminAnalyticsController` and `OrderController`.
6. **Payments are simulated.** `MockPaymentGateway` always verifies successfully. There is no
   webhook, no refund flow beyond the `REFUNDED` enum value, and no real provider integration.
7. **`DELETE` on categories and products deactivates rather than deletes** (`active=false`). Rows
   remain, so a deleted product id can still appear in historical orders.
8. **Email is not editable** — `PUT /api/users/me` accepts `name`, `username` and `profileImage`
   only. There is no email-verification or password-reset flow.
9. **The chatbot is disabled unless `CHATBOT_API_KEY`, `CHATBOT_API_URL` and `CHATBOT_MODEL` are
   all set**, and it degrades to `available: false` rather than an error.
10. **`spring.jpa.hibernate.ddl-auto=update`**, including in the `prod` profile. There is no
    migration tool, so schema changes are applied by Hibernate at startup and are not versioned.
11. **Ownership violations surface as `404`, not `403`** (see [section 6](#6-error-responses)).
12. **No rate limiting and no request-id/logging correlation header**, so `X-Request-Id` style
    tracing cannot be sent from the browser until it is added to the CORS allowed headers.
13. **`ResourceNotFoundException` exists but is unused** — services signal missing rows with
    `ResponseStatusException(NOT_FOUND, …)`.
