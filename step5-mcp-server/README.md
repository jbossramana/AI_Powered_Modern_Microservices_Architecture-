# STEP 5a — MCP Server

**Series**: Savings Account Assistant — Step 5 of 5 (server half)
step1 → step2 → step3 → step4-rag → **`step5-mcp-server`** + step5-mcp-client

This project takes Step 4's tools (account balance, transaction history,
knowledge base search) and exposes them over the **Model Context Protocol
(MCP)** instead of registering them as local `@Tool`s on a `ChatClient` in the
same app. The router/agent logic that decides *when* to use them now lives in
the separate `step5-mcp-client` project — **run that alongside this one**.

## Concept introduced: MCP server

Up through Step 4, tools and the agent that used them lived in the same
Spring Boot process. This step splits that apart:

- **This project** (`step5-mcp-server`, port 8081) exposes three tools over
  the network via MCP — it has no chat model, no router, no REST API of its
  own. It's a pure capability provider.
- **`step5-mcp-client`** (port 8082, separate project) has the chat model,
  the router, and calls these tools remotely.

The `@McpTool` annotation (instead of Step 4's `@Tool`) is what makes a
method visible to *any* connecting MCP client — Claude Desktop, another
Spring AI app, or `step5-mcp-client` specifically — rather than only to a
`ChatClient` running in the same process.

## The three tools

| Tool name                | What it does                                                        |
|---------------------------|------------------------------------------------------------------------|
| `get_account_balance`      | Simulated lookup — same static data as Steps 2-4 (SAV-1001/1002/1003)  |
| `get_transaction_history`  | Simulated lookup — same static data as Steps 3-4                      |
| `search_knowledge_base`    | Real similarity search — same ingested policy/FAQ docs as Step 4      |

## Architecture

```
                              MCP protocol (Streamable HTTP, POST /mcp)
step5-mcp-client (8082) ◀─────────────────────────────────────────────▶ step5-mcp-server (8081)
  - Ollama chat model                                                     - get_account_balance
  - router (TOOL/RAG/DIRECT)                                              - get_transaction_history
  - McpSyncClient / ChatClient                                            - search_knowledge_base
                                                                           - Ollama embeddings (nomic-embed-text)
                                                                           - SimpleVectorStore (embedded)
```

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally with the embedding model pulled:
  ```bash
  ollama pull nomic-embed-text
  ```
  (No chat model needed on this side — that's in `step5-mcp-client`.)

## Run it

```bash
mvn spring-boot:run
```

On first startup, `RagIngestionRunner` automatically ingests the two policy/FAQ
`.txt` files into the vector store (`vector-store.json`). Skips re-ingestion
on later restarts if that file already exists — delete it to force a re-ingest.

## Testing this server standalone

This project has no REST controllers of its own — only MCP tools. Run
`step5-mcp-client` alongside it (see that project's README) to actually call
these tools, or use the curl/PowerShell Streamable HTTP approach documented
there.

## Project layout

```
step5-mcp-server/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── McpServerApplication.java
    │   ├── config/VectorStoreConfig.java
    │   ├── runner/RagIngestionRunner.java
    │   └── tools/
    │       ├── AccountTools.java
    │       └── RagTools.java
    └── resources/
        ├── application.yml
        └── docs/
            ├── savings-account-policy.txt
            └── savings-account-faq.txt
```

## Notes / troubleshooting

- **`@McpTool` import not resolving**: this annotation's package has moved
  during Spring AI 2.0's MCP consolidation — different patch versions ship it
  under `org.springframework.ai.mcp.annotation` or
  `org.springframework.ai.mcp.server.annotation`. Check your IDE's suggestions
  or `mvn dependency:tree | grep mcp`.
- **Changing the port**: edit `server.port` in `application.yml` — if you do,
  update the corresponding `url` in `step5-mcp-client`'s `application.yml`.
- **Adding a fourth tool**: add another `@Component` with an `@McpTool`
  method, same pattern as the two existing classes — no other wiring needed.
