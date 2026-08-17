# Customer Chatbot — Multi-Turn Conversation Memory + a Real Chat UI

A genuine customer-facing chatbot for a savings bank, built on the
tools/RAG/router pattern from this series' earlier modules, plus the one
capability every prior module was missing: **it remembers the conversation.**
Every earlier module in this series was single-shot — one question in, one
answer out, no memory of anything said before. A real chatbot a customer
would actually use has to handle "what about my other account?" correctly,
which requires knowing what account was just discussed.

This project also ships an actual **web chat UI** (`static/index.html` +
`style.css` + `app.js`, plain HTML/CSS/JS, no build tools) — the first
module in this series you interact with in a browser instead of via `curl`.

## What's new here, specifically

| Capability | How |
|---|---|
| Multi-turn memory | `ChatMemory` (`MessageWindowChatMemory`) + `MessageChatMemoryAdvisor`, keyed by a per-browser `conversationId` |
| Follow-up-aware routing | The router reads recent conversation history before classifying, so "what about SAV-1002?" after a SAV-1001 question still routes to TOOL |
| A real chat UI | `static/` — vanilla JS, `sessionStorage`-persisted conversation ID, typing indicator, "New chat" button |
| Per-customer isolation | Each browser tab gets its own `conversationId` (a UUID), so multiple people chatting at once never see each other's history |

Everything else — `AccountTools`, `RagTools`, the embedded `SimpleVectorStore`,
the TOOL/RAG/DIRECT three-way decision — is the same established pattern
from Step 4 onward in this series, unchanged in spirit.

## An important design decision: two separate `ChatClient` beans

`ChatClientConfig` registers the memory advisor via `.defaultAdvisors(...)`,
which means it applies to **every** call made through that bean —
whether or not the caller remembers to pass a `conversationId`. Rather than
rely on "what happens if I forget the parameter" (undefined enough to be a
real risk — a shared fallback bucket across different customers would be a
serious bug), this project uses a **second, deliberately memory-free**
`ChatClient` bean (`routerChatClient`) for the router's internal
classification calls. The router still gets conversation *context* (it reads
recent history directly from `ChatMemory` and includes it as text in its own
prompt), but its own prompt/response is never saved into the customer-facing
conversation. See `ChatClientConfig`'s Javadoc for the full reasoning.

## Architecture

```
Browser (static/index.html + app.js)
   │  conversationId generated once per tab, stored in sessionStorage
   ▼
POST /chat/ask {conversationId, message}
   │
   ▼
ChatService.ask(conversationId, question)
   │
   ├─ 1. routeQuestion() — reads recent history from ChatMemory directly,
   │        classifies via routerChatClient (memory-free)
   │
   └─ 2. chatClient.prompt()...advisors(param CONVERSATION_ID)...
            │
            ├─ TOOL   → AccountTools
            ├─ RAG    → RagTools → SimpleVectorStore
            └─ DIRECT → no tools
            │
            ▼
      MessageChatMemoryAdvisor automatically saves this turn
      (both the user's message and the model's reply) into
      ChatMemory under this conversationId, for next time
```

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally:
  ```bash
  ollama pull llama3.2
  ollama pull nomic-embed-text
  ```

## Run it

```bash
mvn spring-boot:run
curl -X POST http://localhost:8080/chat/ingest
```

Then open **http://localhost:8080** in a browser — that's it, the chat UI
is served directly by Spring Boot as a static resource.

## Try a multi-turn conversation in the UI

1. "What's the balance of SAV-1001?"
2. "What about SAV-1002?" — should correctly answer about SAV-1002, not
   re-ask which account you mean, proving both the router and the answer
   call are using conversation history.
3. "What's the interest rate for that account type?" — should correctly
   reference whichever account type (Regular or Premium) was just discussed.
4. Click **New chat** — starts a fresh `conversationId`; ask "what about
   SAV-1002?" again with no prior context, and the assistant should have no
   idea what you're referring to, proving memory is genuinely scoped per
   conversation and was actually cleared, not just visually reset.

## Testing the API directly

```bash
curl -X POST http://localhost:8080/chat/ask \
  -H "Content-Type: application/json" \
  -d '{"conversationId":"demo-1","message":"What is the balance of SAV-1001?"}'

curl -X POST http://localhost:8080/chat/ask \
  -H "Content-Type: application/json" \
  -d '{"conversationId":"demo-1","message":"What about SAV-1002?"}'
```
Same `conversationId` across both calls is what makes the second question
answerable — try changing it and the follow-up should lose context.

## Project layout

```
customer-chatbot-demo/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── CustomerChatbotApplication.java
    │   ├── config/
    │   │   ├── ChatClientConfig.java   (memory wiring — the core new piece)
    │   │   └── VectorStoreConfig.java
    │   ├── chat/
    │   │   ├── ChatService.java        (conversation-aware router + answer)
    │   │   └── IngestionService.java
    │   ├── tools/
    │   │   ├── AccountTools.java
    │   │   └── RagTools.java
    │   └── controller/ChatController.java
    └── resources/
        ├── application.yml
        ├── docs/                        (policy + FAQ knowledge base)
        └── static/
            ├── index.html
            ├── style.css
            └── app.js
```

## Discussion: production considerations this demo simplifies

- **In-memory conversation storage** (`InMemoryChatMemoryRepository`, the
  default) means every conversation is lost on app restart, and won't work
  correctly across multiple app instances behind a load balancer (each
  instance would have its own, different memory). Spring AI ships
  persistent repository implementations (JDBC, Redis, Cassandra, Neo4j,
  MongoDB) — swapping to one is a `ChatMemoryRepository` bean change, not a
  `ChatService` rewrite.
- **No authentication** — `conversationId` here is just a client-generated
  UUID with nothing verifying who's actually chatting. A real deployment
  would tie `conversationId` to an authenticated session (compare to Step
  7's API-key gateway pattern, or Step 9's `CustomerContext` — either
  composes naturally with this project).
- **Unbounded memory growth in wall-clock time**: `MessageWindowChatMemory`
  caps message *count* per conversation, but nothing here expires an old,
  abandoned conversation's entry from the repository itself — a production
  system needs a TTL/eviction policy on top.
- **No streaming**: responses arrive all at once, not token-by-token. Spring
  AI's `ChatClient` supports `.stream()` in place of `.call()`, which would
  pair naturally with a small change to `app.js` to render tokens as they
  arrive — a reasonable next enhancement, not built here to keep this
  module focused on memory + UI specifically.

## Notes / troubleshooting

- **Follow-up questions lose context**: confirm the same `conversationId`
  is being sent on every request — open the browser's dev tools Network
  tab and check the request body, or check `sessionStorage.conversationId`
  in the console.
- **`MessageChatMemoryAdvisor` import doesn't resolve**: this class's exact
  package has appeared under both `org.springframework.ai.chat.client.advisor`
  and a `.memory` sub-package across different Spring AI builds — check your
  IDE's auto-import suggestions if the import in `ChatClientConfig` fails.
- **RAG route says nothing was found**: call `/chat/ingest` first — same as
  every RAG-capable module in this series.
- **Two people using the demo at once see each other's conversation**: this
  would mean the `conversationId` isolation broke — check that `app.js`'s
  `sessionStorage` logic is actually running (each browser tab/profile
  should get its own ID) and that no request is being sent without one.
