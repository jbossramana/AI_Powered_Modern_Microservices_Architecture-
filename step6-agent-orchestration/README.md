# STEP 6 — Agent Orchestration with LangGraph4j

**Series**: Savings Account Assistant — Step 6 (extension)
step1 → step2 → step3 → step4-rag → step5-mcp → **`step6-agent-orchestration`**

Steps 3-5 all used the identical routing idea (TOOL / RAG / DIRECT), but
implemented it as a hand-written `if`/`switch` inside a Java method
(`AgentService.ask()`). This step expresses **the exact same decision** as an
explicit **graph** — nodes, edges, a conditional branch — using
[LangGraph4j](https://langgraph4j.github.io), a Java port of LangGraph's
graph-based orchestration model.

**Nothing about the routing logic changes.** Same router prompt, same three
outcomes, same tools, same knowledge base (copied straight from Step 4). Only
*how it's expressed in code* changes — from an if/switch to a graph
definition. That's the whole point of this step: to show the same idea two
ways, so you can judge for yourself when the extra structure of a graph
framework is worth it over a plain method.

## Concept introduced: graph-based orchestration

| Steps 3-5 (if/switch)                          | Step 6 (LangGraph4j)                                  |
|--------------------------------------------------|----------------------------------------------------------|
| One Java method with branching logic             | A `StateGraph` of named **nodes**, each a self-contained unit |
| Local variables (`route`, `answer`)              | A shared, typed **state** object (`SavingsState`) passed between nodes |
| `if (route.equals("TOOL")) { ... }`              | **Conditional edges** — `addConditionalEdges("router", ..., Map.of("TOOL", "account_tool", ...))` |
| Flow is implicit — you read the method top to bottom | Flow is **explicit and visualizable** — the graph shape itself documents the flow |

## The graph

```
              START
                │
                ▼
             "router" ──────────────┬─────────────┬─────────────┐
                                    │              │             │
                              route=TOOL     route=RAG    route=DIRECT
                                    │              │             │
                                    ▼              ▼             ▼
                            "account_tool"     "rag"        "direct"
                                    │              │             │
                                    └──────────────┴─────────────┘
                                                   │
                                                   ▼
                                                  END
```

- **`router`** — same routing prompt as Steps 3-5, now a `NodeAction` that
  writes its decision into `SavingsState`'s `route` field instead of
  returning a local variable.
- **`account_tool`** — reached only when `route == "TOOL"`; registers
  `AccountTools` (unchanged from Step 4) and lets the model call
  `getAccountBalance` / `getAccountType` / `getTransactionHistory`.
- **`rag`** — reached only when `route == "RAG"`; registers `RagTools`
  (unchanged from Step 4) for knowledge-base search.
- **`direct`** — reached only when `route == "DIRECT"`; no tools, just a
  direct answer.

All three converge back to `END`.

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

### 1. Ingest the knowledge base first (same as Step 4)

```bash
curl -X POST http://localhost:8080/savings/ingest
```

### 2. Try all three routes

```bash
curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
curl "http://localhost:8080/savings/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"
curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"
```

Each response includes the **route the graph actually took**, so you can
directly confirm the conditional edge fired correctly:
```json
{
  "question": "What is the balance of SAV-1001?",
  "route": "TOOL",
  "answer": "Account SAV-1001 (Alice Johnson) has a balance of $15,000.75"
}
```

## Project layout

```
step6-agent-orchestration/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step6Application.java
    │   ├── state/SavingsState.java
    │   ├── nodes/
    │   │   ├── RouterNode.java
    │   │   ├── AccountToolNode.java
    │   │   ├── RagNode.java
    │   │   └── DirectNode.java
    │   ├── tools/
    │   │   ├── AccountTools.java        (copied unchanged from Step 4)
    │   │   └── RagTools.java            (copied unchanged from Step 4)
    │   ├── config/
    │   │   ├── ChatClientConfig.java
    │   │   ├── VectorStoreConfig.java   (copied unchanged from Step 4)
    │   │   └── GraphConfig.java         ← the new piece
    │   ├── service/IngestionService.java (copied unchanged from Step 4)
    │   └── controller/SavingsController.java
    └── resources/
        ├── application.yml
        └── docs/
            ├── savings-account-policy.txt  (copied unchanged from Step 4)
            └── savings-account-faq.txt     (copied unchanged from Step 4)
```

## When is this actually worth it over Step 4's if/switch?

Being honest about the tradeoff, the same way the earlier tool-calling vs.
direct-call discussion in this series was:

- **For exactly this example (3 routes, no loops, no retries)**: a graph is
  arguably overkill — Step 4's if/switch is shorter, easier to debug with a
  standard debugger, and has no extra dependency.
- **Where a graph framework starts earning its complexity**: when nodes need
  to loop back (e.g., "if the tool call fails, retry via a different node up
  to 3 times"), when you have many more than 3 branches, when multiple nodes
  need to run in parallel and merge results, or when you want to
  **visualize** the flow as a diagram for non-engineers to review. None of
  Steps 3-5's logic needed any of that — which is honestly the point: Step 6
  exists to show you the pattern on a simple, familiar example, so you
  recognize it when a real use case actually needs the extra machinery.

## Notes / troubleshooting

- **LangGraph4j is a much smaller, faster-moving library than Spring AI** —
  method names (`node_async`, `edge_async`, `addConditionalEdges`,
  `Channels.base`, and the exact type returned by `.stream()`) have more
  chance of differing from what's shown here depending on your exact
  `langgraph4j-core` version. If something doesn't compile, check
  https://langgraph4j.github.io for the current API — this is flagged
  directly in `GraphConfig.java` and `SavingsController.java` as well.
- **`output.state()` doesn't compile**: some LangGraph4j versions name this
  accessor differently (e.g. `getState()`) on whatever type `.stream()`
  yields. Check your IDE's auto-complete on the loop variable.
- **RAG route returns "no relevant information found"**: same as Step 4 —
  confirm you called `/savings/ingest` first.
  
  
  Client
   |
   | GET /savings/ask?question=What is the balance of SAV-1001?
   |
   v
SavingsController
   |
   | stream({question})
   |
   v
Initial SavingsState
-----------------------------
question = "What is the balance of SAV-1001?"
route    = ""
answer   = ""
-----------------------------
   |
   v
RouterNode
   |
   | sets route = "TOOL"
   |
   v
SavingsState
-----------------------------
question = "What is the balance of SAV-1001?"
route    = "TOOL"
answer   = ""
-----------------------------
   |
   | Conditional Edge: state.route()
   |
   v
AccountToolNode
   |
   | sets answer = "Balance is ₹42,350"
   |
   v
Final SavingsState
-----------------------------
question = "What is the balance of SAV-1001?"
route    = "TOOL"
answer   = "Balance is ₹42,350"
-----------------------------
   |
   v
END
   |
   v
Controller returns:
{
  "question": "What is the balance of SAV-1001?",
  "route": "TOOL",
  "answer": "Balance is ₹42,350"
}

