# STEP 1 — Simple Chat (Spring AI vs LangChain4j)

**Series**: Savings Account Assistant — Step 1 of 5
`step1-simple-chat` → step2-tool-calling → step3-agent → step4-rag → step5-mcp

The starting point of the whole series: no tools, no RAG, no agent — just a
question sent to a local Ollama model, and an answer back. This project shows
the **same task done in both Spring AI and LangChain4j**, side by side, so you
can compare how each framework structures the same basic call before the
series moves on to more advanced features (Spring AI only, from Step 2 on).

## Concepts introduced here

- **`ChatClient` (Spring AI)** — a fluent, Spring-native client, auto-configured
  from `application.yml`. No manual wiring of the model connection.
- **`ChatLanguageModel` (LangChain4j)** — a framework-agnostic interface, built
  manually as a `@Bean` here (LangChain4j isn't Spring-native, so there's no
  equivalent auto-configuration from YAML in this setup).
- Both talk to the exact same local Ollama server and model — this is purely
  about the two Java library APIs, not about the model itself.

## Architecture

```
                 ┌─────────────────────────┐
  HTTP request → │  Spring Boot (port 8080) │
                 │                           │
                 │  /springai/ask  ──────────┼──▶ Spring AI ChatClient ──▶ Ollama (llama3.2)
                 │  /langchain4j/ask ────────┼──▶ LangChain4j ChatLanguageModel ──▶ Ollama (llama3.2)
                 └─────────────────────────┘
```

Both endpoints hit the same Ollama instance independently — there's no shared
state between them, they're just two different client libraries doing the
same job.

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally with a chat model pulled:
  ```bash
  ollama pull llama3.2
  ```

## Run it

```bash
mvn spring-boot:run
```

## Test it

```bash
curl "http://localhost:8080/springai/ask?question=What+is+a+savings+account%3F"
curl "http://localhost:8080/langchain4j/ask?question=What+is+a+savings+account%3F"
```

Both should return a similar plain-language explanation — the point of this
step is that the *answer* isn't the interesting part yet; the *code shape* is.

On Windows PowerShell:
```powershell
Invoke-WebRequest -Uri "http://localhost:8080/springai/ask?question=What%20is%20a%20savings%20account%3F"
Invoke-WebRequest -Uri "http://localhost:8080/langchain4j/ask?question=What%20is%20a%20savings%20account%3F"
```

## Project layout

```
step1-simple-chat/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step1Application.java
    │   ├── springai/SpringAiChatController.java
    │   └── langchain4j/
    │       ├── LangChain4jConfig.java
    │       └── LangChain4jChatController.java
    └── resources/
        └── application.yml
```

## What's next

**Step 2 (`step2-tool-calling`)** takes the Spring AI side of this project and
adds real tool-calling: the model gets access to simulated savings-account
data (balance, account type) it can call as functions, instead of just
answering from its own training data. From Step 2 onward, the series
continues in Spring AI only — see that project's README for why.

## Notes / troubleshooting

- **Different answers from the two endpoints**: expected — even with an
  identical prompt, LLM output isn't fully deterministic, and the two client
  libraries may format the system+user prompt slightly differently under the
  hood. Focus on comparing the Java code, not grading the two answers against
  each other.
- **`langchain4j-ollama` version mismatch**: if `1.0.1` doesn't resolve or
  behaves unexpectedly, check https://mvnrepository.com/artifact/dev.langchain4j/langchain4j-ollama
  for the latest stable version and bump `langchain4j.version` in `pom.xml`.
