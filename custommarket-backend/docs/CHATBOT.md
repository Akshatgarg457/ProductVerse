# CustomMarket AI Consumer Support Chatbot

## 1. What it is

An optional, authenticated support assistant that answers questions about **using** the
CustomMarket platform (account navigation, categories, customization workflow, design
publishing, community features, voting, cart, checkout, order/payment status meanings).

It is **not** an AI product-design generator, and it cannot access the database, place
orders, change payments, or modify accounts.

## 2. Architecture

```
ChatbotController (POST /api/chatbot/message)
        |
ChatbotService                <- graceful degradation: never crashes, never fakes AI output
        |
AIProvider (interface)        <- com.custommarket.backend.ai.AIProvider
        |
HttpAIProvider                <- OpenAI-compatible /chat/completions client (replaceable)
        |
External AI API (env-configured)
```

- `AIProvider` is the only seam: swapping the provider implementation requires no changes
  to the controller or service.
- `HttpAIProvider` speaks the widely supported OpenAI chat-completions format, so it works
  with OpenAI, OpenRouter, Groq, Together, Ollama, and other compatible endpoints.
- A controlled system prompt (in `HttpAIProvider.SYSTEM_PROMPT`, not user-suppliable)
  restricts the assistant to CustomMarket support topics and forbids claiming that any
  order/payment/refund/account change occurred.
- No chat history is persisted. Each request is independent (single user message +
  system instruction).

## 3. Environment variables

| Variable           | Required for AI | Example                                        |
|--------------------|-----------------|------------------------------------------------|
| `CHATBOT_API_KEY`  | yes             | `sk-...`                                       |
| `CHATBOT_API_URL`  | yes             | `https://api.openai.com/v1/chat/completions`   |
| `CHATBOT_MODEL`    | yes             | `gpt-4o-mini`, `llama-3.1-8b-instruct`, ...    |

Optional tuning (defaults in `application.properties`):
`chatbot.connect-timeout-seconds=5`, `chatbot.read-timeout-seconds=30`.

Never commit real keys. Use environment variables or a local untracked override.

### 3.1 Quick setup with Groq (free tier, verified 2026-10-18)

Groq is the simplest no-cost option: no credit card required and its API is
OpenAI-compatible, so `HttpAIProvider` works unchanged.

1. Create an account at `console.groq.com` and generate an API key
   (API Keys → Create API Key).
2. Set the environment variables before starting the backend:

```
CHATBOT_API_KEY=gsk_...                                          # your Groq key
CHATBOT_API_URL=https://api.groq.com/openai/v1/chat/completions
CHATBOT_MODEL=llama-3.1-8b-instant
```

Current production text models include `llama-3.1-8b-instant`,
`llama-3.3-70b-versatile`, `openai/gpt-oss-120b` and `openai/gpt-oss-20b`
(check `console.groq.com/docs/models` — model IDs are retired periodically).

Free-tier limits (per org, model-dependent; see `console.groq.com/docs/rate-limits`):
~30 requests/minute, ~1,000 requests/day, ~8,000 tokens/minute. Exceeding them
returns HTTP 429, which the chatbot surfaces as a controlled `available: false`
response (see §5) — it never crashes and never fakes output.

Note: Spring Boot reads operating-system environment variables; it does not load
`.env` files automatically. Set the variables in your shell or hosting dashboard,
or use an untracked local launcher script.

A local alternative is Ollama (`CHATBOT_API_URL=http://localhost:11434/v1/chat/completions`,
any non-blank key), also OpenAI-compatible.

## 4. Running without provider credentials

Leave all three variables unset (the defaults are empty). The application starts normally;
`POST /api/chatbot/message` then responds with:

```json
{
  "reply": "The AI support assistant is not configured yet. Please try again later or contact human support.",
  "available": false
}
```

This is an explicit unavailable response — no fake AI output is ever produced.

## 5. API

`POST /api/chatbot/message` — requires authentication (any logged-in user; JWT in
`Authorization: Bearer` header).

Request:

```json
{ "message": "What does order status PROCESSING mean?" }
```

Success (AI available):

```json
{
  "reply": "PROCESSING means the seller is preparing your order for shipment...",
  "available": true
}
```

AI temporarily failing (provider timeout / error):

```json
{
  "reply": "The AI support assistant is temporarily unavailable. Please try again in a few minutes.",
  "available": false
}
```

Validation errors (HTTP 400, existing `GlobalExceptionHandler` format):

```json
{ "message": "Message must not be empty" }
```

Rules: message is required, non-blank, max 1000 characters; missing/malformed JSON body
returns 400 `Malformed or missing request body`.

## 6. Privacy and security limitations

- Requires authentication; anonymous access returns 401.
- Only the user's message text and the fixed system instruction are sent to the provider —
  no user IDs, emails, names, order data, or design content leave the application.
- The response contract contains only `reply` and `available`; API keys and URLs are never
  returned to clients or written into responses.
- The model has no tool, SQL, or backend access; it cannot execute operations.
- Provider failures degrade to a controlled `available: false` response.
- The assistant is informational only: it cannot verify or mutate orders/payments/accounts,
  and is instructed never to claim it did.
- No conversation memory: users must not rely on the assistant remembering prior messages.
