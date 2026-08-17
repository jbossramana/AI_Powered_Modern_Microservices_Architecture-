# STEP 4 — RAG (Embedded Vector Store, 3-Way Routing)

**Series**: Savings Account Assistant — Step 4 of 5
step1-simple-chat → step2-tool-calling → step3-agent → `step4-rag` → step5-mcp

Same account tools as Step 3, plus a real knowledge base: two savings-account
policy/FAQ documents, embedded with Ollama and searchable via an in-memory
vector store. The router from Step 3 is extended from a two-way decision to
a **three-way** decision: `TOOL` / `RAG` / `DIRECT`.

## Concepts introduced here

- **`SimpleVectorStore`** — Spring AI's embedded, in-JVM vector store. No
  Postgres/pgvector/Docker needed; it persists to a local JSON file
  (`vector-store.json`) so restarts don't require re-ingesting.
- **Ollama embeddings** (`nomic-embed-text`) — a second, separate model from
  the chat model, used only to turn text into vectors for similarity search.
- **Three-way routing** — the same router pattern from Step 3, scaled from
  2 options to 3. Each route registers *only* the tools relevant to it.

## Architecture

```
                 ┌──────────────────────────────────────────────────────────┐
  HTTP request → │  Spring Boot (port 8080)                                    │
                 │                                                              │
                 │  POST /savings/ingest  ──▶ IngestionService                  │
                 │       (loads docs/*.txt, chunks, embeds via Ollama,          │
                 │        stores in SimpleVectorStore, saves to disk)          │
                 │                                                              │
                 │  GET /savings/ask                                            │
                 │       │                                                      │
                 │       ▼                                                      │
                 │  AgentService.routeQuestion(question) ───────────────────────┼──▶ Ollama (routing call)
                 │       │                                                      │
                 │       ├── TOOL   ──▶ ChatClient.tools(AccountTools)  ────────┼──▶ Ollama ──▶ AccountTools
                 │       ├── RAG    ──▶ ChatClient.tools(RagTools)      ────────┼──▶ Ollama ──▶ RagTools ──▶ SimpleVectorStore
                 │       └── DIRECT ──▶ ChatClient (no tools)           ────────┼──▶ Ollama
                 └──────────────────────────────────────────────────────────┘
```

## The knowledge base

Two documents under `src/main/resources/docs/`:
- `savings-account-policy.txt` — minimum balances, interest rates, withdrawal limits
- `savings-account-faq.txt` — how to open/close an account, debit cards, nominations

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally, with both models pulled:
  ```bash
  ollama pull llama3.2
  ollama pull nomic-embed-text
  ```

## Run it

```bash
mvn spring-boot:run
```

## Test it

### 1. Ingest the knowledge base first

```bash
curl -X POST http://localhost:8080/savings/ingest
```
```json
{"status":"ok","chunksIngested":2}
```

### 2. Try all three routes

**TOOL** (real account data):
```bash
curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
```

**RAG** (policy/FAQ knowledge):
```bash
curl "http://localhost:8080/savings/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"
```
Expected: an answer mentioning **4.2%**, pulled from `savings-account-policy.txt`.

**DIRECT** (general knowledge, no lookup):
```bash
curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"
```

### Seeing the routing decision

```yaml
logging:
  level:
    org.springframework.ai: DEBUG
```
Watch for the router's raw output (`TOOL`/`RAG`/`DIRECT`) and, for TOOL/RAG
routes, whether a tool call actually happened.

## Project layout

```
step4-rag/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step4Application.java
    │   ├── config/VectorStoreConfig.java
    │   ├── tools/
    │   │   ├── AccountTools.java
    │   │   └── RagTools.java
    │   ├── service/
    │   │   ├── AgentService.java
    │   │   └── IngestionService.java
    │   └── controller/SavingsController.java
    └── resources/
        ├── application.yml
        └── docs/
            ├── savings-account-policy.txt
            └── savings-account-faq.txt
```

## What's next

**Step 5 (`step5-mcp-server` + `step5-mcp-client`)** splits this single
project into two: a server exposing all three tools (account balance,
transaction history, knowledge base search) over the **Model Context
Protocol**, and a separate client project containing the router/agent logic,
calling those tools remotely instead of as local Spring beans. The routing
logic itself doesn't change — only *where* the tools live and *how* they're
called.

## Notes / troubleshooting

- **RAG route returns "no relevant information found"**: confirm you called
  `/savings/ingest` first — nothing is embedded until you do.
- **Changed the embedding model?** Delete `vector-store.json` and re-ingest —
  old embeddings won't match a new model's vector dimensions.
- **Router sends a policy question down TOOL, or vice versa**: tighten the
  wording/examples in `routeQuestion()`'s prompt — same class of issue as
  Step 3's two-way router, just with one more category to get right.
