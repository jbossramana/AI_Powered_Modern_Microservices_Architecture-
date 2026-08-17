# STEP 6d — Step 6c's Agentic Loop, Reorganized as Clean Architecture

**Series**: Savings Account Assistant — Step 6d (extension of Step 6c)
step1 → step2 → step3 → step4-rag → step5-mcp → step6-agent-orchestration → step6b-human-approval → step6c-agentic-loop → **`step6d-clean-architecture`** → step7-ai-gateway → step8-fraud-detection → step9-owasp-security → step10-drools-llm-loan-decision

Same investigation scenario as Step 6c — an agent that autonomously
decides, one action at a time, which of three account-data lookups to run
before answering. What's different here isn't the behavior, it's the
**organization**: this module applies Uncle Bob Martin's Clean Architecture
to ask a pointed question Step 6c never had to face — *does the agentic
loop's actual intelligence live in LangGraph4j, or somewhere else?* — and
then proves the answer with working code, not just a diagram.

## The claim this module proves, concretely

**The business rules of the agentic loop — the iteration cap, the
action-dispatch logic, the decision to consult the reasoning port at all —
don't need LangGraph4j, Spring, or even a running LLM to exist or be
tested.** `InvestigateAccountUseCase` is provably framework-free (its
import list contains only `com.example.savings.domain.*` and
`com.example.savings.usecase.port.*` — verified directly, not asserted; see
"How to verify this yourself" below). LangGraph4j is demoted from "the
thing implementing the loop" (Step 6c) to "one of two interchangeable
delivery mechanisms for driving a loop that lives elsewhere" — and this
project ships **both** mechanisms, side by side, hitting the identical use
case, so you can compare them directly instead of taking that on faith.

## The four rings

| Ring | Package | Depends on | Contains |
|---|---|---|---|
| **Entities** | `domain/` | nothing but `java.*` | `ActionType`, `ActionDecision`, `InvestigationState` |
| **Use Cases** | `usecase/` (+ `usecase/port/`) | `domain/` only | `InvestigateAccountUseCase` and the three port interfaces it depends on |
| **Interface Adapters** | `adapter/` | `usecase/port/`, `domain/`, frameworks | Port implementations (`SpringAiReasoningAdapter`, `SimulatedAccountDataAdapter`, `SimpleRiskCheckAdapter`) and the web controller |
| **Frameworks & Drivers** | `framework/` | everything | Spring Boot bootstrap, DI wiring, and — notably — **both** graph orchestration mechanisms |

The Dependency Rule in force throughout: **arrows point inward only.**
`domain/` knows nothing above it. `usecase/` knows `domain/` and its own
port interfaces, nothing about who implements them. `adapter/` knows
`usecase/port/` (to implement it) and whatever framework it's adapting
(Spring AI, in `SpringAiReasoningAdapter`'s case). `framework/` is the only
ring allowed to know about *everything*, because it's the ring responsible
for wiring the whole thing together — see `UseCaseConfig`.

## Where LangGraph4j actually lives now — and why that placement is the point

`framework/orchestration/` contains **two** complete, independent
implementations of `InvestigationDriver`:

- **`LangGraph4jDriver`** — a real, compiled `StateGraph` with the same
  reason → act → loop-back shape as Step 6c. But open the file: each node
  is a translation to domain types, one call into
  `InvestigateAccountUseCase`, and a translation back. No prompt text, no
  iteration-cap number, no dispatch switch — all of that is gone from this
  class because it now lives in the use case.
- **`PlainLoopDriver`** — the same loop, driven by a five-line `while`
  block. No graph, no nodes, no edges, no checkpointer. It calls the exact
  same use case and produces equivalent results.

Both are wired as real Spring beans, and `InvestigationController` exposes
**both** as separate endpoints, so you can call the identical question
through each and compare.

## Architecture

```
GET /savings/investigate         GET /savings/investigate-plain
        │                                  │
        ▼                                  ▼
InvestigationController (adapter/in/web) — picks a driver, delegates
        │                                  │
        ▼                                  ▼
 LangGraph4jDriver                  PlainLoopDriver
 (framework/orchestration)          (framework/orchestration)
        │                                  │
        │         both call the SAME       │
        └──────────────┬───────────────────┘
                        ▼
         InvestigateAccountUseCase (usecase/)
         — decideNextStep() enforces the iteration cap
         — performAction() dispatches by ActionType
                        │
          ┌─────────────┼─────────────┐
          ▼             ▼             ▼
   ReasoningPort  AccountDataPort  RiskCheckPort   (usecase/port/ — interfaces)
          │             │             │
          ▼             ▼             ▼
 SpringAiReasoningAdapter  SimulatedAccountDataAdapter  SimpleRiskCheckAdapter
        (adapter/out/ai)      (adapter/out/persistence)   (adapter/out/risk)
          │
          ▼
   Spring AI ChatClient → Ollama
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

### Compare both drivers on the identical question

```bash
curl "http://localhost:8080/savings/investigate?accountId=SAV-1002&question=Give+me+a+full+picture+of+this+account+-+balance%2C+recent+activity%2C+and+whether+anything+looks+risky"

curl "http://localhost:8080/savings/investigate-plain?accountId=SAV-1002&question=Give+me+a+full+picture+of+this+account+-+balance%2C+recent+activity%2C+and+whether+anything+looks+risky"
```

Both should investigate the same account with equivalent reasoning
(`actionsTaken` may vary run to run, same LLM-reliability caveat as Step
6c, but the *mechanism* driving them is what to compare, not one specific
run's exact steps).

### How to verify the "zero framework imports" claim yourself

```bash
grep -rh "^import" src/main/java/com/example/savings/domain/
grep -rh "^import" src/main/java/com/example/savings/usecase/
```
The first should print nothing. The second should print only
`com.example.savings.domain.*` and `com.example.savings.usecase.port.*`
lines — no `org.springframework.*`, no `org.bsc.langgraph4j.*`. This is
exactly the check run while building this project, not a claim taken on
faith.

## Project layout

```
step6d-clean-architecture/
├── pom.xml
├── README.md
└── src/main/java/com/example/savings/
    ├── domain/                          ← ENTITIES (zero framework imports)
    │   ├── ActionType.java
    │   ├── ActionDecision.java
    │   └── InvestigationState.java
    ├── usecase/                         ← USE CASES (domain + own ports only)
    │   ├── InvestigateAccountUseCase.java
    │   └── port/
    │       ├── ReasoningPort.java
    │       ├── AccountDataPort.java
    │       └── RiskCheckPort.java
    ├── adapter/                         ← INTERFACE ADAPTERS
    │   ├── in/web/InvestigationController.java
    │   └── out/
    │       ├── ai/SpringAiReasoningAdapter.java
    │       ├── persistence/SimulatedAccountDataAdapter.java
    │       └── risk/SimpleRiskCheckAdapter.java
    └── framework/                       ← FRAMEWORKS & DRIVERS
        ├── SavingsCleanArchApplication.java
        ├── UseCaseConfig.java           (the DI wiring point)
        └── orchestration/
            ├── InvestigationDriver.java
            ├── LangGraph4jDriver.java   (thin graph plumbing)
            ├── LangGraph4jState.java    (framework-only state shape)
            └── PlainLoopDriver.java     (the alternative — no LangGraph4j)
```

## Discussion: was this worth it?

Being just as honest here as Step 6's README was about its own graph:

- **What this bought you**: a use case you could unit test with hand-written
  fake `ReasoningPort`/`AccountDataPort`/`RiskCheckPort` implementations,
  no Spring context, no Ollama, no LangGraph4j on the classpath — genuinely
  fast, genuinely deterministic tests of the actual decision policy
  (iteration cap, dispatch logic). It also means swapping orchestration
  engines (or, realistically, swapping Spring AI for a different LLM
  library, or swapping the simulated data adapters for real ones) touches
  only the outer rings — `InvestigateAccountUseCase` doesn't change.
- **What it cost you**: roughly double the file count of Step 6c for
  identical runtime behavior, plus a layer of translation code
  (`toDomain()`/graph-state mapping) that pure business logic doesn't
  strictly need if you're confident you'll only ever have one delivery
  mechanism. For a project that will only ever be a REST API calling
  Ollama, that ceremony may not pay for itself.
- **When it's worth it for real**: growing systems where you genuinely
  expect the delivery mechanism to change or multiply (a CLI in addition to
  a REST API; swapping vector-search or LLM providers repeatedly; a team
  where business analysts need to review decision policy without wading
  through Spring/LangGraph4j code) — the same "match the rigor to the
  stakes" principle this series has applied to Drools (Step 10), graphs
  (Step 6), and everything in between.
- **One honest compromise, named directly**: `@Component` annotations on
  the adapters (and `@Value`/`@Bean` in `UseCaseConfig`) are still Spring
  imports in the interface-adapter and framework rings — which is exactly
  where Clean Architecture expects framework awareness to live. The
  strict purity test in this module is scoped to `domain/` and `usecase/`
  only, which is the boundary that actually matters.

## Notes / troubleshooting

- **Same LangGraph4j version-sensitivity caveat as Steps 6, 6b, and 6c** —
  check https://langgraph4j.github.io if `node_async`, `edge_async`, or the
  `.stream()` return type don't match this module's code.
- **The two endpoints give different `actionsTaken` sequences on the same
  question**: expected — this is the same model-reliability variability
  flagged in Step 6c, not a difference between the two drivers. Re-run
  both a few times before concluding anything about the drivers
  themselves.
- **Want a third driver?** Implement `InvestigationDriver`, inject
  `InvestigateAccountUseCase`, wire it as a `@Component`, add a third
  controller method — the use case itself needs zero changes, which is
  the whole point.
