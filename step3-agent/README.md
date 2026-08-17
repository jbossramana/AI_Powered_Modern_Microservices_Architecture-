# STEP 3 — Agent (Explicit Routing)

**Series**: Savings Account Assistant — Step 3 of 5
step1-simple-chat → step2-tool-calling → `step3-agent` → step4-rag → step5-mcp

Same three tools as Step 2 (balance, account type, transaction history), but
this step introduces the piece that makes something an **agent** rather than
just "a chat client with tools attached": an explicit routing decision, made
as its own step, before any tool is even offered to the model.

## Concept introduced: explicit routing (Option B)

In Step 2, tools were *always* registered, and the model implicitly decided
whether to use one, buried inside a single call that also produced the final
answer. That works, but it's opaque — you can't easily see *why* it did or
didn't call a tool.

This step splits that into two distinct LLM calls:

1. **Router call** (`AgentService.routeToTool`) — a narrow prompt whose only
   job is to output `TOOL` or `DIRECT`. Nothing else.
2. **Answer call** — if `TOOL`, the three `AccountTools` methods are
   registered and the model can call one; if `DIRECT`, no tools are even
   offered, and the model just answers from general knowledge.

This mirrors how real agent frameworks (LangGraph, etc.) formalize
"decide, then act" as separate graph nodes, rather than one big prompt doing
everything at once.

## Architecture

```
                 ┌────────────────────────────────────────────────────┐
  HTTP request → │  Spring Boot (port 8080)                              │
                 │                                                        │
                 │  /savings/ask                                          │
                 │       │                                                │
                 │       ▼                                                │
                 │  AgentService.ask(question)                            │
                 │       │                                                │
                 │       ▼                                                │
                 │  1. routeToTool(question) ─────────────────────────────┼──▶ Ollama (routing call)
                 │       │                                                │
                 │       ├── TOOL ──▶ ChatClient.tools(AccountTools) ─────┼──▶ Ollama (answer call, tools available)
                 │       │                                                │        │
                 │       │                                       (may call a tool) │
                 │       │                                                │        ▼
                 │       │                                          AccountTools (simulated data)
                 │       │                                                │
                 │       └── DIRECT ──▶ ChatClient (no tools) ────────────┼──▶ Ollama (answer call, no tools)
                 └────────────────────────────────────────────────────┘
```

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally:
  ```bash
  ollama pull llama3.2
  ```

## Run it

```bash
mvn spring-boot:run
```

## Test it

**Should route to TOOL, then call `getAccountBalance`:**
```bash
curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
```

**Should route to TOOL, then call `getTransactionHistory`:**
```bash
curl "http://localhost:8080/savings/ask?question=Show+transaction+history+for+SAV-1002"
```

**Should route to DIRECT — no tool ever offered:**
```bash
curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"
```

### Seeing the routing decision

Enable debug logging:
```yaml
logging:
  level:
    org.springframework.ai: DEBUG
```
Watch the console — you'll see **two separate calls** to Ollama per request:
the router's raw `TOOL`/`DIRECT` output, then the actual answer call (and, if
routed to TOOL, whether a tool was actually invoked).

## Project layout

```
step3-agent/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step3Application.java
    │   ├── tools/AccountTools.java
    │   ├── service/AgentService.java
    │   └── controller/AgentController.java
    └── resources/
        └── application.yml
```

## What's next

**Step 4 (`step4-rag`)** adds a third routing option, `RAG`, backed by a real
knowledge base of savings-account policy/FAQ documents — so the same
three-way decision (`TOOL` / `RAG` / `DIRECT`) can pull from account data,
document search, or general knowledge, depending on the question.

## Notes / troubleshooting

- **Router misclassifies a question**: this is a prompt-engineering issue,
  not a code bug — tighten `routeToTool`'s prompt wording, or add a couple of
  labeled examples (few-shot) if misclassification keeps happening.
- **Extra latency vs. Step 2**: expected — every `/ask` call now makes two
  LLM round trips (routing + answering) instead of one. This is the
  cost/reliability tradeoff of making the decision explicit, discussed more
  in the top-level series notes.
