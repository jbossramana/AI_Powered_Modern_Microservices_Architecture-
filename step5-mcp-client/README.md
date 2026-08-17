# STEP 5b — MCP Client

**Series**: Savings Account Assistant — Step 5 of 5 (client half)
step1 → step2 → step3 → step4-rag → step5-mcp-server + **`step5-mcp-client`**

The other half of Step 5. This project has the chat model and the router
logic — the exact same three-way router from Step 4 — but instead of calling
local `@Component` tool beans, it calls tools **discovered over the network**
from the separate `step5-mcp-server` project.

**Run `step5-mcp-server` first** (see its README) — this client has nothing
to call otherwise.

## Concept introduced: MCP client + per-route tool filtering

Spring AI's MCP Client Boot Starter auto-configures two things at startup,
purely from `application.yml`'s `savings-server` connection:

1. **`List<McpSyncClient>`** — a ready-to-use client per connection. The
   direct-call endpoints (`/savings/tools`, `/savings/balance/{id}`) use this
   to call a named tool exactly, no LLM involved — same pattern as the
   generic `mcp-client-demo` project earlier in this conversation.
2. **`SyncMcpToolCallbackProvider`** — wraps *every* tool discovered from
   *every* connection into one set of `ToolCallback`s.

Step 4 registered exactly the right local tool bean per route (`AccountTools`
for `TOOL`, `RagTools` for `RAG`). Since the remote provider returns all
three tools together, `AgentService.filterTools()` filters that combined set
down to just the names relevant to each route before registering them on the
`ChatClient` call — same effective behavior as Step 4, adapted for the fact
that tools now arrive as one bundle over MCP rather than as separate local
beans.

## Architecture

```
                              MCP protocol (Streamable HTTP, POST /mcp)
step5-mcp-client (8082) ◀─────────────────────────────────────────────▶ step5-mcp-server (8081)

  HTTP request → /savings/ask
                     │
                     ▼
              AgentService.ask(question)
                     │
                     ▼
              1. routeQuestion(question) ──────────────────▶ Ollama (routing call, local chat model)
                     │
                     ├── TOOL   ──▶ filterTools(account names) ──▶ ChatClient.toolCallbacks(...) ──▶ Ollama ──▶ MCP call ──▶ get_account_balance / get_transaction_history
                     ├── RAG    ──▶ filterTools(rag names)     ──▶ ChatClient.toolCallbacks(...) ──▶ Ollama ──▶ MCP call ──▶ search_knowledge_base
                     └── DIRECT ──▶ ChatClient (no tools)      ──▶ Ollama
```

## Prerequisites

- JDK 21+
- Maven
- **`step5-mcp-server` already running** on port 8081 (with
  `nomic-embed-text` pulled, per its README)
- Ollama running locally with a chat model:
  ```bash
  ollama pull llama3.2
  ```

## Run it

```bash
mvn spring-boot:run
```

Watch the startup logs for confirmation it connected to `savings-server` and
discovered its tools.

## Test it

### 1. Confirm the connection and discovered tools

```bash
curl http://localhost:8082/savings/tools
```
Should list `get_account_balance`, `get_transaction_history`, and
`search_knowledge_base`.

### 2. Call a remote tool directly (no LLM)

```bash
curl http://localhost:8082/savings/balance/SAV-1001
```

### 3. The full agent flow — all three routes

**TOOL:**
```bash
curl "http://localhost:8082/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
```

**RAG:**
```bash
curl "http://localhost:8082/savings/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"
```
Expected: an answer mentioning **4.2%**, retrieved from `step5-mcp-server`'s
knowledge base over MCP — not from local files in this project (this project
has none).

**DIRECT:**
```bash
curl "http://localhost:8082/savings/ask?question=What+is+a+savings+account%3F"
```

### On Windows

Direct-call endpoints are plain GETs — no JSON body to quote:
```powershell
Invoke-WebRequest -Uri "http://localhost:8082/savings/balance/SAV-1001"
Invoke-WebRequest -Uri "http://localhost:8082/savings/ask?question=What%20is%20a%20savings%20account%3F"
```

## Project layout

```
step5-mcp-client/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── McpClientApplication.java
    │   ├── config/ChatClientConfig.java
    │   ├── service/AgentService.java
    │   └── controller/SavingsController.java
    └── resources/
        └── application.yml
```

## Series recap — what changed at each step

| Step | What was added |
|------|-----------------|
| 1 | Plain chat, Spring AI and LangChain4j side by side |
| 2 | `@Tool`-annotated account lookups, always available; model decides whether to use one |
| 3 | Explicit router (`TOOL`/`DIRECT`) as its own LLM call, before tools are even offered |
| 4 | Real RAG via embedded `SimpleVectorStore`; router extended to three-way (`TOOL`/`RAG`/`DIRECT`) |
| 5 | Same three-way router and same three capabilities, split across two processes via MCP |

## Notes / troubleshooting

- **`SyncMcpToolCallbackProvider` / `CallToolRequest` imports not resolving**:
  same caveats as `step5-mcp-server`'s README and the earlier generic
  `mcp-client-demo` project — these MCP class names/packages have shifted
  across Spring AI 2.0.x patch builds. Check your IDE's suggestions.
- **`/ask` never calls a tool**: same model-reliability issue seen throughout
  this series — enable `org.springframework.ai: DEBUG` logging, and consider
  `llama3.1:8b` if `llama3.2:3b` proves unreliable at tool calling.
- **Connection refused / empty tool list**: `step5-mcp-server` isn't running
  yet on port 8081, or its own Ollama embedding model isn't reachable. Start
  the server first, confirm `/savings/tools` shows all three, then try `/ask`.
