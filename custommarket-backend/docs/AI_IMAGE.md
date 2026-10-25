# CustomMarket AI Image Generation

## 1. What it is

An optional, authenticated endpoint that turns a text prompt into a generated image URL.
It powers two features:

- **Admin product management** — an AI panel inside the product form fills the existing
  Image URL field after explicit approval.
- **Design Studio** — the full-width AI generator turns a prompt plus product, style,
  placement, composition and background choices into print artwork. After approval the
  artwork is inserted into the Fabric.js canvas where it can be moved, resized, rotated
  and edited like any other image, saved through the existing design flow, and rendered
  as a decal in the synchronized 3D preview.

It never writes to the database by itself: generated URLs are only persisted when a user
approves them and saves through the existing product/design flows.

## 2. Architecture

```
ImageGenController (POST /api/ai-image/generate)
        |
ImageGenService               <- graceful degradation: never crashes, never fakes an image
        |
ImageGenProvider (interface)  <- com.custommarket.backend.ai.ImageGenProvider
        |
HttpImageGenProvider          <- GET {url}/{prompt}?width=&height= (keyless or Bearer key)
        |
External image API (env-configured)
```

- Mirrors the chatbot design: `ImageGenProvider` is the only seam; replacing the provider
  for deployment requires no controller or service changes.
- Default provider is the free keyless tier of `image.pollinations.ai` (verified
  2026-10-19: returns `image/jpeg`, `Access-Control-Allow-Origin: *`). No account or
  credit card needed; the service rate-limits anonymous users (HTTP 429), which the
  backend surfaces as a controlled `available: false` response.
- The backend downloads the generated image once to validate it (status, `image/*`
  content type, ≤ 8 MB) before returning the public URL. It detects the real format from
  magic bytes (`png` / `jpeg` / `webp` / `gif`) and checks actual alpha support (PNG
  color type/`tRNS`, WebP `VP8X` alpha flag or `ALPH` chunk) rather than trusting the
  request. The image itself is not stored — the project keeps the existing URL-string
  image model (`Product.imageUrl`, `Design.thumbnailUrl`), so **no database schema change
  was needed**.
- The final provider prompt is composed server-side by `ImagePromptComposer` from the
  user's instruction plus product, style, placement, composition and background. It
  requests standalone flat print artwork (explicitly forbidding shirts, mockups,
  photographs, rooms, paper, frames, mannequins and people) and caps the composed prompt
  at 900 characters on a word boundary. The UI never assembles the provider prompt.
- A keyed provider (e.g. Gemini image models) can replace Pollinations via env vars; the
  provider appends `&model=` and sends `Authorization: Bearer` only when configured.
  When background is `transparent` it also appends `&transparent=true`; not every model
  honours it, so the response reports what was actually returned.

## 3. Environment variables

| Variable        | Required | Default                                    |
|-----------------|----------|--------------------------------------------|
| `IMAGE_API_URL` | no       | `https://image.pollinations.ai/prompt/`    |
| `IMAGE_API_KEY` | no       | empty (free tier needs no key)             |
| `IMAGE_MODEL`   | no       | empty (provider default model)             |

Optional tuning in `application.properties`: `image.connect-timeout-seconds=10`,
`image.read-timeout-seconds=90`, `image.max-image-bytes=8388608`.

Spring Boot reads OS environment variables (not `.env` files). Never commit real keys.

## 4. API

`POST /api/ai-image/generate` — requires authentication (any logged-in user).

Request:

```json
{
  "prompt": "a cybernetic dragon coiled around a moon",
  "width": 1024,
  "height": 1024,
  "style": "anime",
  "productName": "Classic Tee",
  "placement": "front",
  "composition": "centered",
  "background": "transparent"
}
```

`prompt` is required (≤ 500 chars). `width`/`height` are optional (64–1024, default
1024). The remaining fields are optional context and are validated by length only:
`style` ≤ 40, `productName` ≤ 80, `placement` ≤ 40 (`front`, `back`, `full-front`,
`sleeve`), `composition` ≤ 40 (`centered`, `badge`, `full`), `background` ≤ 20
(`transparent`, `white`, `dark`). Unknown values fall back to neutral defaults.

Success:

```json
{
  "imageUrl": "https://image.pollinations.ai/prompt/…",
  "available": true,
  "format": "jpeg",
  "hasAlpha": false,
  "transparentRequested": true,
  "reason": null,
  "retryAfterSeconds": null
}
```

`format` and `hasAlpha` describe the bytes actually received, not the request. A
`transparentRequested: true` with `hasAlpha: false` means the provider ignored the
transparency request; the UI says so explicitly rather than implying alpha.

Provider failure / quota exhausted / timeout:

```json
{ "available": false, "hasAlpha": false, "transparentRequested": false,
  "reason": "rate_limited", "retryAfterSeconds": 45 }
```

`reason` is one of `unavailable`, `rate_limited`, `timeout`, `invalid_response`,
`provider_error`. HTTP 402/429 map to `rate_limited` with the provider's `Retry-After`
when present (otherwise the documented 45 s free-tier window); timeouts report 45 s.
The UI uses these values to disable Generate and show a countdown. There is no automatic
retry loop.

Validation errors (HTTP 400, flat field map from `GlobalExceptionHandler`):
`prompt` blank or > 500 chars, `width`/`height` outside 64–1024, any context field over
its limit, malformed body.

## 5. Frontend behavior

The Design Studio renders `AiDesignGenerator` full-width below the editor cards:

- **Composer** — 500-character prompt with live counter, example prompts, seven style
  presets (Anime, Minimalist, Streetwear, Vintage, Cyberpunk, Typography, Abstract),
  composition and background controls, and read-only context chips for the selected
  product and print side. Product-aware changes are shared with the manual editor and
  the 3D preview.
- **Generate flow** — loading progress, then an artwork preview with metadata chips
  (`format`, alpha/transparent state), plus explicit **Add to canvas**, **Regenerate**
  and **Discard** actions. Nothing enters the canvas until the user approves. A short
  session gallery keeps up to eight prior results so an earlier candidate can be
  re-applied.
- **Cooldowns** — after success or a rate limit the button is disabled with a countdown
  derived from `retryAfterSeconds` (45 s default); timeouts 15 s, provider errors 8 s,
  network errors 5 s. There are no automatic retries.
- **Errors** — 401 (expired session), 402/429 (rate limit), timeout, unavailable
  provider, invalid response and network failures each get a specific, actionable
  message rather than a generic failure.
- **Transparency** — if the provider returns an opaque image after transparency was
  requested, the result states that transparency is unavailable for this provider and
  shows a checkerboard preview only for confirmed alpha. No fake transparency.
- **Samples** — four bundled static SVGs (`public/ai-samples/sample-*.svg`) are available
  when the provider is offline. They are always labeled “Demo sample — not AI-generated”
  in the preview, gallery and canvas layer name. A sample is never presented as a fresh
  AI result.
- **Approval** — the studio downloads the provider image once and embeds it as a data
  URL (WebP/PNG, max 900 px, ≤ 46,000 chars) so the canvas is not tainted and the design
  does not depend on a temporary provider URL. Approved artwork becomes a normal,
  editable Fabric layer; the canvas drives both saving and the 3D decal texture.
- **Admin** — approving sets the form's Image URL field; the normal product Save persists
  it (2048-char limit enforced client-side with a clear message).

## 6. Privacy and security

- Requires authentication; anonymous access returns 401.
- Only the prompt text, dimensions and the style/placement/composition/background hints
  are sent to the provider — no user data.
- The response contains only the generated URL and the metadata documented in §4;
  keys/provider configuration are never returned.
- No prompt or image logging anywhere in the module.
- The frontend never calls the provider directly and never sees any provider key; all
  requests go through this authenticated backend endpoint.

## 7. Known limitations

- The default Pollinations free tier currently returns **JPEG without an alpha channel**
  and ignores `transparent=true`; transparency-dependent workflows must use an
  alpha-capable provider. The API already reports `hasAlpha` so the UI can state this
  honestly.
- The free tier allows roughly one image per 45 seconds per IP. Bursts return HTTP 402
  (`FREE_LIMIT`) or 429; the UI communicates the wait instead of retrying automatically.
- Provider URLs are treated as temporary; approved studio artwork is embedded into the
  design as a data URL, while the admin flow still stores the URL string by design.
