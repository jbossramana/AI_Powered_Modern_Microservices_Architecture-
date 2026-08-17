# STEP 2 — Tool Calling

**Series**: Savings Account Assistant — Step 2 of 5
step1-simple-chat → `step2-tool-calling` → step3-agent → step4-rag → step5-mcp

Starting here, the series continues in **Spring AI only** (see Step 1's
README for why). This step adds the model's ability to call real functions —
simulated savings-account lookups — instead of only answering from what it
already "knows."

## Concept introduced: `@Tool`

A savings-account balance is real, changing data — no LLM's training data
will ever contain it. `AccountTools` exposes two Java methods, annotated
`@Tool`, that return simulated (static, in-memory) account data. Registering
them on a `ChatClient` call (`.tools(accountTools)`) lets the model decide,
per question, whether to call one.

**Important nuance this step demonstrates**: registering a tool doesn't
force its use. Ask a question the tools can't help with, and the model just
answers directly — nothing changes about how the request is built.

## Architecture

```
                 ┌──────────────────────────────────────────────┐
  HTTP request → │  Spring Boot (port 8080)                       │
                 │                                                 │
                 │  /savings/ask                                   │
                 │       │                                         │
                 │       ▼                                         │
                 │  ChatClient.prompt().tools(AccountTools) ────────┼──▶ Ollama (llama3.2)
                 │       │                                         │        │
                 │       │        (model decides: call tool? which one?)    │
                 │       ▼                                         │        ▼
                 │  AccountTools.getAccountBalance() / getAccountType()  ◀───┘
                 │  (simulated in-memory data — SAV-1001/1002/1003)       │
                 └──────────────────────────────────────────────┘
```

## The simulated accounts

| Account ID | Owner          | Balance    | Type    |
|------------|----------------|------------|---------|
| `SAV-1001` | Alice Johnson  | $15,000.75 | Regular |
| `SAV-1002` | Bob Smith      | $250,000.00| Premium |
| `SAV-1003` | Charlie Lee    | $500.25    | Regular |

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally with a tool-calling-capable chat model:
  ```bash
  ollama pull llama3.2
  ```

## Run it

```bash
mvn spring-boot:run
```

## Test it

**A question that should trigger a tool call:**
```bash
curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
```
Expected: an answer mentioning **$15,000.75** and Alice Johnson — proof the
model called `getAccountBalance`, not just guessed.

**A question that shouldn't need any tool:**
```bash
curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"
```
Expected: a general explanation, no tool call needed.

**A question about account type:**
```bash
curl "http://localhost:8080/savings/ask?question=Is+SAV-1002+a+premium+account%3F"
```

### Verifying a tool call actually happened

Turn on debug logging in `application.yml`:
```yaml
logging:
  level:
    org.springframework.ai: DEBUG
```
Watch the console — you'll see `Executing tool call: getAccountBalance` (or
`getAccountType`) if the model actually invoked it.

## Project layout

```
step2-tool-calling/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step2Application.java
    │   ├── tools/AccountTools.java
    │   └── controller/ChatController.java
    └── resources/
        └── application.yml
```

## What's next

**Step 3 (`step3-agent`)** takes these same tools and adds an explicit
**routing/decision step** before the model ever sees a tool — formalizing
"is this a tool question or not?" as its own step, rather than leaving it
entirely to the model's judgment on every call. It also adds a second data
capability (transaction history) to make that routing decision meaningful
across more than two options.

## Notes / troubleshooting

- **Model never calls a tool for an obviously account-specific question**:
  not every model reliably uses tools. Confirm your model supports tool
  calling: `curl http://localhost:11434/api/tags` and look for `"tools"` in
  `capabilities`. If it's there but still unreliable, try a larger model
  (`ollama pull llama3.1` is generally more consistent than `llama3.2:3b`).
- **Unknown account ID**: try `SAV-9999` — both tools return a "no account
  found" message rather than throwing an error.
