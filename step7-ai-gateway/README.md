# STEP 7 — AI Gateway and Observability

**Series**: Savings Account Assistant — Step 7 (extension)
step1 → step2 → step3 → step4-rag → step5-mcp → step6-agent-orchestration → **`step7-ai-gateway`**

Every module so far assumed a single, trusted caller hitting `/savings/ask`
directly. This step wraps the Step 4 agent (tools + RAG + three-way router)
behind an **AI Gateway** — API-key authentication, per-key rate limiting, and
per-tier model routing — and adds real **Observability**: Spring AI's
built-in Micrometer instrumentation, exposed through Spring Boot Actuator.

## Concepts introduced here

### AI Gateway
An AI gateway is a proxy layer sitting between callers and your LLM-backed
capability, handling cross-cutting concerns that have nothing to do with
*what the assistant does* and everything to do with *how it's safely and
reliably exposed*:

| Concern | Where it lives in this project |
|---|---|
| Authentication | `GatewayService.authenticate()` — validates `X-API-Key` against configured keys |
| Rate limiting | `RateLimitingService` — a per-key sliding window (5 or 20 requests/minute, by tier) |
| Model routing | `GatewayService` reads each key's configured model and passes it through to `AgentService` |
| Usage tracking | `GatewayMetricsService` — request counts, latency, token usage, per key |

**This is a second, independent kind of routing** from the TOOL/RAG/DIRECT
decision introduced in Module 3. That router decides *which capability*
answers a question. The gateway's model routing decides *which model tier*
a caller gets, based on who they are — a completely different axis, handled
at a different layer. Keeping these separate (rather than merging them into
one giant decision) is itself a design lesson.

### Observability
Spring AI auto-instruments `ChatClient`, `ChatModel`, `EmbeddingModel`, and
`VectorStore` calls as Micrometer observations the moment
`spring-boot-starter-actuator` is on the classpath — no manual span-wrapping
code required anywhere in `AgentService`. This project exposes that data two
ways:

1. **`/actuator/metrics`** and **`/actuator/prometheus`** — real, scrapeable
   metrics (call counts, latencies, token usage) suitable for a production
   Grafana dashboard.
2. **`/gateway/stats`** — a simple in-memory, human-readable snapshot per
   API key, added purely so a classroom can see numbers change without
   standing up a full Prometheus + Grafana stack.

**Security note carried over directly from Spring AI's own documentation**:
this project turns on `include-prompt`, `include-completion`, and
`include-input` observability flags so full request/response content is
visible in traces/logs — deliberately, for learning. In any real system
handling actual customer data, leave these OFF; they export raw
conversation content into your observability backend.

## Architecture

```
                         X-API-Key: demo-standard-key  (or demo-premium-key)
                                       |
                                       v
        +---------------------------------------------------------------+
        |  GET /gateway/ask                                                |
        |       |                                                          |
        |       v                                                          |
        |  GatewayService.ask(apiKey, question)                            |
        |       |                                                          |
        |       +-- 1. authenticate(apiKey)          -- valid key?         |
        |       +-- 2. checkRateLimit(apiKey)         -- under quota?      |
        |       +-- 3. resolve model for this key's tier                   |
        |       |        STANDARD -> llama3.2   PREMIUM -> llama3.1        |
        |       +-- 4. AgentService.ask(question, model)                   |
        |       |        (same TOOL/RAG/DIRECT router as Module 4,        |
        |       |         now model-parameterized)                        |
        |       +-- 5. GatewayMetricsService.recordRequest(...)            |
        |       |        -> Micrometer counters/timers -> /actuator/*      |
        |       |        -> in-memory snapshot -> /gateway/stats           |
        +---------------------------------------------------------------+
```

## The demo API keys

| API key | Tier | Model | Rate limit |
|---|---|---|---|
| `demo-standard-key` | STANDARD | llama3.2 | 5 requests/minute |
| `demo-premium-key` | PREMIUM | llama3.1 | 20 requests/minute |

Configured in `application.yml` under `gateway.api-keys` — in a real system
this would come from a database or secrets manager, never plain YAML.

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally, with **both** chat models pulled (this module is
  the first to need two chat models, one per tier) plus the embedding model:
  ```bash
  ollama pull llama3.2
  ollama pull llama3.1
  ollama pull nomic-embed-text
  ```

## Run it

```bash
mvn spring-boot:run
```

## Test it

### 1. Ingest the knowledge base (same as Step 4)

```bash
curl -X POST http://localhost:8080/gateway/ingest
```

### 2. Call the gateway with a valid key

```bash
curl -H "X-API-Key: demo-standard-key"  "http://localhost:8080/gateway/ask?question=What+is+the+balance+of+SAV-1001%3F"
```
```json
{
  "question": "What is the balance of SAV-1001?",
  "answer": "Account SAV-1001 (Alice Johnson) has a balance of $15,000.75",
  "route": "TOOL",
  "model": "llama3.2",
  "tier": "STANDARD",
  "latencyMs": 842,
  "totalTokens": 187
}
```

Try the premium key on the same question and confirm `model` changes to
`llama3.1`:
```bash
curl -H "X-API-Key: demo-premium-key" "http://localhost:8080/gateway/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"
```

### 3. Test authentication failure

```bash
curl -H "X-API-Key: not-a-real-key" "http://localhost:8080/gateway/ask?question=Hello"
```
Expect `401 Unauthorized`.

### 4. Test rate limiting  [power shell]

1..7 | ForEach-Object {
    curl.exe -s -o NUL -w "%{http_code}`n" `
      -H "X-API-Key: demo-standard-key" `
      "http://localhost:8080/gateway/ask?question=What+is+a+savings+account%3F"
}

The standard key allows 5/minute — expect the 6th and 7th calls to return
`429 Too Many Requests`.

### 5. Check the observability endpoints

```bash

curl http://localhost:8080/actuator/metrics/gateway.requests.total
curl http://localhost:8080/actuator/prometheus | findstr gateway_
```

## Project layout

```
step7-ai-gateway/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step7Application.java
    │   ├── gateway/
    │   │   ├── GatewayProperties.java
    │   │   ├── GatewayService.java
    │   │   ├── RateLimitingService.java
    │   │   ├── GatewayMetricsService.java
    │   │   ├── ApiKeyInvalidException.java
    │   │   └── RateLimitExceededException.java
    │   ├── tools/
    │   │   ├── AccountTools.java        (copied unchanged from Step 4)
    │   │   └── RagTools.java            (copied unchanged from Step 4)
    │   ├── config/VectorStoreConfig.java (copied unchanged from Step 4)
    │   ├── service/
    │   │   ├── AgentService.java        (Step 4's router, now model-parameterized)
    │   │   └── IngestionService.java    (copied unchanged from Step 4)
    │   └── controller/GatewayController.java
    └── resources/
        ├── application.yml
        └── docs/                        (copied unchanged from Step 4)
```

## Notes / troubleshooting

- **`ChatOptions.builder().model(...)` doesn't compile**: this is the
  provider-agnostic way to override a model per request in Spring AI. If it
  doesn't resolve on your exact version, check
  `org.springframework.ai.chat.prompt.ChatOptions`, or fall back to the
  Ollama-specific `OllamaOptions.builder().model(...)`.
- **`response.getMetadata().getUsage().getTotalTokens()` doesn't compile**:
  the token-usage accessor shape is fairly stable across Spring AI versions
  but has had minor naming differences in some milestone builds — check your
  IDE's auto-complete on `response.getMetadata().getUsage()`.
- **This rate limiter is in-memory, per-instance**: fine for one Spring Boot
  process (this whole course), but would NOT correctly enforce a shared limit
  across multiple instances of this app running behind a load balancer — a
  real multi-instance deployment needs a shared store (Redis, etc.) instead.
- **Sensitive data in traces**: the `include-prompt`/`include-completion`/
  `include-input` flags in `application.yml` are ON here for learning
  purposes — turn them OFF for any environment handling real user data.
- **API keys in plain YAML**: fine for this classroom project; never do this
  in a real system — use a secrets manager or database-backed key store with
  hashed keys.
