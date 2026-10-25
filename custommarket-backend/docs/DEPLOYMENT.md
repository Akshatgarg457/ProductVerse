# CustomMarket Deployment Configuration Guide

Readiness checklist only — nothing in this repository has been deployed and no
hosting settings have been changed. Every credential below stays in environment
variables or the hosting platform's secret store; never in source, logs, Git, or
Vite variables.

## 1. Backend environment variables

Spring Boot binds these via `${VAR:default}` placeholders in
`src/main/resources/application.properties`. It reads real OS/hosting environment
variables — it does **not** load `.env` files.

| Variable                | Required | Notes                                                                                                    |
|-------------------------|----------|----------------------------------------------------------------------------------------------------------|
| `DB_URL`                | yes      | Managed MySQL JDBC URL, e.g. `jdbc:mysql://host:3306/custommarket_db`                                     |
| `DB_USERNAME`           | yes      | Database user with least-privilege rights on the app schema                                               |
| `DB_PASSWORD`           | yes      | Database password (use the host's secret store, not a plain env file where avoidable)                     |
| `JWT_SECRET`            | yes      | At least 32 bytes; generate with `openssl rand -base64 48`; rotate if ever exposed                         |
| `CORS_ALLOWED_ORIGINS`  | yes      | Comma-separated allowed origins — **must include the production frontend origin** (see §3)                |
| `CHATBOT_API_KEY`       | optional | Required only to enable the AI chatbot (see `docs/CHATBOT.md` §3.1)                                       |
| `CHATBOT_API_URL`       | optional | e.g. `https://api.groq.com/openai/v1/chat/completions`                                                    |
| `CHATBOT_MODEL`         | optional | e.g. `llama-3.1-8b-instant`                                                                               |
| `IMAGE_API_URL`         | optional | AI image endpoint; defaults to the free keyless `https://image.pollinations.ai/prompt/` (see `docs/AI_IMAGE.md`) |
| `IMAGE_API_KEY`         | optional | Only if the chosen image provider requires a key                                                          |
| `IMAGE_MODEL`           | optional | Provider-specific image model id                                                                          |

Unset `CHATBOT_*` variables are safe: the app starts and the chatbot endpoint
returns the controlled `available: false` response.

Notes:

- `ddl-auto=update` is a development convenience. For a real production database,
  prefer reviewed migrations or `validate` — decide before the first real deploy.
- `spring.jpa.show-sql=true` and `format_sql=true` should be disabled in
  production (log noise only, but pointless overhead).
- Do not set the frontend origin to `*`: the backend sends credentials-aware CORS
  headers based on the origin list.

## 2. Frontend build-time API base URL

`src/services/api.js` reads `import.meta.env.VITE_API_BASE_URL` (falls back to
`http://localhost:8080`). Vite inlines `VITE_*` variables **at build time**, so:

- Set `VITE_API_BASE_URL=https://<your-backend-host>` in the build environment
  (hosting dashboard or CI) before running `npm run build`.
- A value set after the build has no effect; rebuilding is required to change it.
- Never put secrets in any `VITE_*` variable — everything prefixed `VITE_` is
  embedded into the shipped JavaScript bundle and is public by definition.

## 3. CORS: production frontend origin

The backend allows exactly the origins listed in `CORS_ALLOWED_ORIGINS`
(default `http://localhost:5173`). Before go-live:

1. Confirm the final frontend origin (scheme + host + port), e.g.
   `https://custommarket.example.com`.
2. Set `CORS_ALLOWED_ORIGINS` on the backend to include **both** the production
   origin and any staging origin used for pre-launch testing, e.g.
   `https://custommarket.example.com,https://staging.custommarket.example.com`.
3. If the frontend calls the backend through a same-origin reverse proxy path
   instead, CORS is not needed for that path — pick one approach and keep the
   origin list minimal.

Browser preflight failures (`blocked by CORS policy` in the console) almost
always mean the exact origin string — including the port — is missing from the
list.

## 4. Static assets and third-party licenses

- `public/models/shirt.glb` — T-shirt preview model for the Design Studio 3D view.
  Source: [“T Shirt” by Nour on Poly Pizza](https://poly.pizza/m/oZOt671DyI), licensed
  [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/). The required attribution is
  rendered in the 3D viewer footer (`ProductPreview3D.jsx`); keep it visible in any
  deployment. The model has UVs, which the artwork decal and product color rely on.
- `public/ai-samples/sample-*.svg` — bundled static fallback samples for the AI generator
  when the image provider is unavailable. They are original project assets, not
  AI-generated, and are labeled as such in the UI.
- These files ship with the normal `npm run build` output; no extra CDN or runtime
  download is required for the 3D preview.

## 5. Deployment checklist (for when deployment is approved)

- [ ] Managed MySQL provisioned; schema created by Hibernate on first boot or by reviewed migration
- [ ] `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` / `JWT_SECRET` / `CORS_ALLOWED_ORIGINS` set in backend host secrets
- [ ] (Optional) `CHATBOT_API_KEY` / `CHATBOT_API_URL` / `CHATBOT_MODEL` set to enable the chatbot
- [ ] Backend jar built with `./mvnw clean package` and deployed
- [ ] Frontend built with `VITE_API_BASE_URL` pointing at the backend's public URL
- [ ] `npm run build` output deployed to static hosting
- [ ] Smoke test: register/login from the production origin, one authenticated request (e.g. profile load), chatbot endpoint responds (configured → `available: true`, unconfigured → `available: false`)
- [ ] Smoke test the Design Studio 3D preview (WebGL available, model loads, CC BY 3.0 attribution visible) and one AI generation request with `reason` handling
