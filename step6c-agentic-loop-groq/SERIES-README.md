# Savings Account Assistant — A Step-by-Step Java AI Series

Nine progressive Spring Boot projects (Step 5 splits into two), each building
directly on the last, teaching one concept at a time using a single running
example: a savings-account assistant. **JDK 21**, **Spring Boot 4.x**,
**Spring AI 2.0**, local **Ollama** models throughout.

## The path

| # | Project | New concept | Depends on |
|---|---------|--------------|------------|
| 1 | `step1-simple-chat` | Plain chat — Spring AI **and** LangChain4j side by side | Ollama only |
| 2 | `step2-tool-calling` | `@Tool` — the model calls real (simulated) account data | Step 1's Spring AI half |
| 3 | `step3-agent` | Explicit **routing** — a dedicated LLM call decides TOOL vs DIRECT before anything else happens | Step 2's tools |
| 4 | `step4-rag` | Real RAG via an embedded vector store; router extended to three-way (TOOL/RAG/DIRECT) | Step 3's router, plus a second Ollama model (embeddings) |
| 5a | `step5-mcp-server` | Same three capabilities, exposed over MCP instead of as local Spring beans | Step 4's tools/RAG logic |
| 5b | `step5-mcp-client` | Same router from Step 4, now calling the Step 5a tools remotely | Step 4's router logic + Step 5a running |
| 6 | `step6-agent-orchestration` | The exact same TOOL/RAG/DIRECT decision, expressed as an explicit **LangGraph4j graph** instead of a Java if/switch | Step 4's tools, RAG, and router logic |
| 6b | `step6b-human-approval` | **Human-in-the-loop**: LangGraph4j's `interruptBefore` + checkpointing pause a withdrawal graph mid-execution and resume it later, once a human approves or rejects | Step 6's graph concepts (new project, new domain action) |
| 6c | `step6c-agentic-loop` | **A true agentic loop**: the agent autonomously decides one action at a time, in a graph with an actual cycle (not just a branch), with a hard iteration cap enforced in code | Step 6's graph concepts (new project, new domain scenario) |
| 7 | `step7-ai-gateway` | An **AI Gateway** (API-key auth, per-tier rate limiting, per-tier model routing) plus real **Observability** (Micrometer/Actuator) wrapped around Step 4's agent | Step 4's tools, RAG, and router logic |
| 8 | `step8-fraud-detection` | **Applied ML**: a real trained logistic regression model (fraud detection), wired in as a fourth router option (TOOL/RAG/**FRAUD**/DIRECT) alongside the LLM-based capabilities | Step 4's tools, RAG, and router logic |
| 9 | `step9-owasp-security` | **OWASP LLM01 (Prompt Injection) & LLM02 (Sensitive Information Disclosure)** — a deliberately vulnerable agent and a hardened agent, side by side, sharing the same poisoned knowledge base | Step 4's tools, RAG, and router logic |
| 10 | `step10-drools-llm-loan-decision` | **Drools + LLM**: a business rules engine makes the authoritative, auditable loan-eligibility decision; the LLM's only role is explaining that decision afterward, never influencing it | New domain (loan eligibility), standalone |

Each project is a **complete, standalone, separately downloadable** Maven
project — you don't need the earlier steps' code to run a later one. The
progression is about *understanding*, not a shared codebase.

**Important scope note**: only Step 1 shows both Spring AI and LangChain4j.
From Step 2 onward, the series continues in **Spring AI only** — building a
fully parallel LangChain4j version of tool-calling, agents, RAG, MCP, and
gateway/observability would roughly double this already-large series, and
Spring AI's support for all of these is what the whole progression is built
on.

## Why this order

1. You can't appreciate *why* tool-calling matters until you've seen a plain
   chat call hit its limits (Step 1 → 2).
2. You can't appreciate *why* explicit routing matters until you've seen tool
   registration work "well enough" without it, implicitly, in Step 2 (Step 2 → 3).
3. RAG is really just a second kind of tool a router can choose — Step 4
   extends Step 3's exact same pattern from 2 routes to 3, rather than
   introducing a new paradigm.
4. MCP doesn't change the *logic* at all — Step 5 takes Step 4's identical
   router and tool set and simply moves the tools to a different process,
   proving the routing/agent concept is independent of where the tools live.
5. Step 6 is a coda: it takes Step 4's exact routing logic and re-expresses
   it as an explicit graph, so you can compare "if/switch in a method" against
   "nodes and edges in a graph framework" on a use case you already understand
   inside out — rather than learning graph orchestration and the domain logic
   at the same time.
6. Step 6b answers Step 6's own honest question — "is a graph even worth it
   here?" — by finally giving it a requirement a plain if/switch genuinely
   can't handle well: a workflow that pauses for an indefinite, real-world
   amount of time (a human approving a withdrawal) and must resume correctly
   later, from a completely separate HTTP request. This is the first module
   where the graph's checkpointing isn't a nice-to-have — it's the reason
   the module works at all.
7. Step 6c completes the graph-orchestration arc: Step 6 was a one-shot
   branch, Step 6b added a pause, and Step 6c finally adds an actual CYCLE —
   an agent that decides one action at a time and loops back to decide
   again, with a hard iteration cap enforced in code. It's also the most
   honest module about a real tradeoff: Spring AI's built-in tool-calling
   already loops internally for free, so the module says plainly what a
   hand-rolled graph loop buys you (per-step visibility, a code-enforced
   safety valve) over just registering multiple tools on one call.
8. Step 7 is the production-readiness coda: it wraps Step 4's exact agent in
   a SECOND, independent routing layer (who's calling, how often, which model
   tier) and makes the whole system's behavior observable from the outside —
   neither of which changes a single line of the TOOL/RAG/DIRECT logic itself.
9. Step 8 asks a different question entirely: does this capability need an
   LLM at all? Fraud scoring is added as a fourth router option, but it's
   backed by a small trained classifier, not another prompt — proving the
   router pattern doesn't care whether what's behind it is static data, a
   document search, or real machine learning.
10. Step 9 asks the question every step before it quietly assumed away: what
   happens when the input, or the retrieved content, is actively hostile?
   It reuses Step 4's exact tools and RAG setup, but builds both a
   deliberately vulnerable version and a hardened version so the two OWASP
   LLM risks are something you watch happen and get fixed, not just read
   about.
11. Step 10 asks a question in the opposite direction from Step 8's: instead
    of "does this need an LLM at all?" it asks "should the LLM be the one
    deciding?" A business rules engine (Drools) makes the entire eligibility
    call — deterministic, auditable, changeable without touching Java — and
    the LLM's only job is narrating a decision that's already final. Same
    "never let the model be the boundary" lesson as Step 9, aimed at a
    decision instead of an authorization check.

## Domain used throughout

A savings-account assistant, with:
- **Simulated accounts**: `SAV-1001` (Alice Johnson, $15,000.75, Regular),
  `SAV-1002` (Bob Smith, $250,000.00, Premium), `SAV-1003` (Charlie Lee,
  $500.25, Regular) — plus a small transaction history per account.
- **A real knowledge base** (from Step 4 on): two short documents on savings
  account policy (minimum balances, interest rates) and FAQ (opening/closing
  an account, debit cards, nominations).

## Prerequisites (all steps)

- JDK 21+
- Maven
- **Ollama** installed and running: https://ollama.com
- Models, pulled as needed per step:
  ```bash
  ollama pull llama3.2          # chat — needed from Step 1 on
  ollama pull nomic-embed-text  # embeddings — needed from Step 4 on
  ```

## Recommended way to work through this

1. Download and run each project **in order**, reading its own README before
   starting — each one explains what's new since the last step, plus its own
   architecture diagram and test commands.
2. Actually run the `curl` commands in each README — seeing the router's
   decision and whether a tool call happened (via `org.springframework.ai:
   DEBUG` logging, mentioned in every step's README) is far more useful than
   just reading the code.
3. Steps 1-4 are single downloadable projects. Step 5 is two projects that
   must run **together** (server on 8081, client on 8082) — start the server
   first. Steps 6, 6b, 6c, 7, 8, 9, and 10 are single projects again, each
   independently continuing from Step 4's tools/RAG/router (Step 6b and 6c
   instead continue from Step 6's graph concepts, each with its own new
   domain scenario; Step 10 is a standalone new domain, loan eligibility) —
   none of them depend on Step 5 running.

## What ties every step together

The single most important idea running through Steps 3-5 is this: **an
"agent" is not the model calling tools whenever it feels like it — it's a
deliberate, visible decision (the router) about which capability to use,
made as its own step.** Step 4 doesn't reinvent that when it adds RAG — it
just gives the router a third option. Step 5 doesn't reinvent it either — it
just moves the tools behind a network call. Once you've internalized the
router pattern from Step 3, Steps 4 and 5 are mostly plumbing around the same
idea.

Step 6 asks one more question: *does this decision need to be a graph?* By
re-expressing Step 4's exact logic in LangGraph4j, it lets you compare the
two approaches directly on a use case you already understand — and its own
README is honest about when the extra structure is (and isn't) worth it.

Step 7 asks a different kind of question entirely: *who's allowed to ask,
how often, on which model, and how would you know if any of that broke in
production?* It wraps Step 4's identical agent in an AI Gateway (auth, rate
limiting, per-tier model routing) and makes the whole thing observable via
Micrometer/Actuator — without touching a single line of the TOOL/RAG/DIRECT
logic itself. If Steps 3-6 are about how an agent decides what to do, Step 7
is about how you'd actually run one safely.

Step 8 asks the most fundamental question of all: *does this even need an
LLM?* Fraud scoring becomes a fourth router option, same pattern as every
route before it — but what's behind FRAUD is a small trained classifier, not
another prompt. The router doesn't know or care about that difference, which
is exactly the point: a well-designed agent architecture treats "static
data," "document search," "remote MCP tool," and "trained ML model" as
interchangeable capabilities behind the same decision point.

Step 9 asks the question every step before it quietly assumed away: *what
happens when the input — or the retrieved content — is actively hostile?*
Every prior module trusted that questions were sincere and that ingested
documents were benign. Step 9 reuses Step 4's exact tools and RAG setup
unchanged, but builds two versions of the same agent: one where nothing
stops a poisoned document or an unauthorized request from working, and one
where authorization lives in Java (never in a prompt) and tool output is
explicitly treated as untrusted data. Same architecture as every step before
it — the only thing that changed is asking "and what if someone's trying to
break this?"
