# STEP 6b — Human-in-the-Loop Approval with LangGraph4j

**Series**: Savings Account Assistant — Step 6b (extension of Step 6)
step1 → step2 → step3 → step4-rag → step5-mcp → step6-agent-orchestration → **`step6b-human-approval`**

Step 6 introduced explicit graph orchestration for a read-only decision
(TOOL/RAG/DIRECT). This module adds the capability that graph-based
orchestration is genuinely built for and a plain Java `if/switch` struggles
with: a workflow that **pauses mid-execution, potentially for a long time,
and waits for a human** before continuing. The scenario: a **withdrawal**
above a configured threshold requires human approval before it's processed.

## Why this needed a graph, not just an if/switch

Every module before this one runs start-to-finish inside a single HTTP
request/response cycle. A human approval step breaks that assumption
completely — the approver might take five seconds or five hours. The
request that STARTS the withdrawal and the request that DECIDES it are
two entirely separate HTTP calls, with real time passing in between, and
the system has to correctly remember exactly where it left off. This is
precisely what LangGraph4j's **checkpointing** exists for.

## Concepts introduced here

| Concept | Where |
|---|---|
| `interruptBefore` | `GraphConfig` — the graph is compiled to pause immediately before `human_approval_gate` runs |
| `CheckpointSaver` (`MemorySaver`) | `GraphConfig` — persists the graph's exact state and position across the pause |
| `RunnableConfig` + `threadId` | `WithdrawalService` — the same ID starts a run and later resumes that exact run |
| `GraphInput.resume()` | `WithdrawalService.recordDecisionAndResume()` — re-enters the paused thread |
| Detecting "did it pause or finish?" | `WithdrawalService.requestWithdrawal()` — a `null` `resultMessage` after the stream ends means it paused, since only the terminal nodes ever set it |
| A **mutable** state, for the first time in this series | `AccountBalanceStore` — every earlier module's account data was static and read-only; this one actually withdraws money |

## The graph

```
            START
              |
              v
        "check_amount"
              |
        needsApproval? ----------------------+
              |                               |
             no                              yes
              |                               |
              v                               v
      "process_withdrawal"        "human_approval_gate"  <-- graph PAUSES
              |                    (interruptBefore)           here
              |                               |
              |                     decision == APPROVED?
              |                       /              \
              |                     yes               no
              |                      |                 |
              |                      v                 v
              |          "process_withdrawal"   "reject_withdrawal"
              |                      |                 |
              +----------------------+-----------------+
                                     |
                                     v
                                    END
```

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally — this module doesn't actually need an LLM at all
  (the approval decision is a plain numeric threshold check, not a model
  judgment call), but the dependency is kept for consistency with the rest
  of the series and in case you extend this with natural-language requests
  later:
  ```bash
  ollama pull llama3.2
  ```

## Run it

```bash
mvn spring-boot:run
```

## Test it

### 1. A small withdrawal — auto-approved, no pause at all

```bash
curl -X POST "http://localhost:8080/savings/withdraw?accountId=SAV-1001&amount=200"
```
```json
{"threadId": "...", "status": "COMPLETED",
 "message": "Withdrawal of $200.00 from SAV-1001 processed successfully. New balance: $14800.75"}
```

### 2. A large withdrawal — pauses and waits for a human

```bash
curl -X POST "http://localhost:8080/savings/withdraw?accountId=SAV-1001&amount=5000"
```
```json
{"threadId": "a1b2c3d4-...", "status": "PENDING_APPROVAL",
 "message": "Withdrawal of $5000.00 from SAV-1001 exceeds the auto-approval threshold and requires human approval. Thread ID: a1b2c3d4-..."}
```
**Save that `threadId`** — you'll need it for the next step.

### 2a. Check the approver dashboard

```bash
curl http://localhost:8080/savings/withdraw/pending
```
Should list the withdrawal from step 2, still waiting.

### 3a. Approve it

```bash
curl -X POST "http://localhost:8080/savings/withdraw/a1b2c3d4-.../decision?decision=APPROVE"
```
```json
{"threadId": "a1b2c3d4-...", "status": "COMPLETED",
 "message": "Withdrawal of $5000.00 from SAV-1001 processed successfully. New balance: $9800.75"}
```
The graph resumed from exactly `human_approval_gate`, took the APPROVED
branch, and completed — no re-execution of `check_amount`, no re-asking for
the account ID or amount, because the checkpointer preserved all of it.

### 3b. Or reject it instead (run scenario 2 again for a fresh threadId first)

```bash
curl -X POST "http://localhost:8080/savings/withdraw/<new-thread-id>/decision?decision=REJECT"
```
```json
{"threadId": "...", "status": "COMPLETED",
 "message": "Withdrawal of $5000.00 from SAV-1001 was REJECTED by an approver. No funds were moved."}
```

## Project layout

```
step6b-human-approval/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step6bApplication.java
    │   ├── state/WithdrawalState.java
    │   ├── nodes/
    │   │   ├── CheckAmountNode.java
    │   │   ├── HumanApprovalGateNode.java   ← the interrupt point
    │   │   ├── ProcessWithdrawalNode.java
    │   │   └── RejectWithdrawalNode.java
    │   ├── approval/
    │   │   ├── AccountBalanceStore.java     (mutable, unlike every earlier module)
    │   │   ├── HumanApprovalStore.java      (where a decision is recorded)
    │   │   ├── PendingApprovalRegistry.java (the approver-facing dashboard)
    │   │   └── WithdrawalService.java       (starts / detects pause / resumes)
    │   ├── config/GraphConfig.java          (interruptBefore + MemorySaver)
    │   └── controller/WithdrawalController.java
    └── resources/
        └── application.yml
```

## Discussion: what this pattern is (and isn't) good for

- **This is the first genuinely graph-justifying requirement in the whole
  series.** Step 6's README was honest that a plain `if/switch` was
  arguably *better* than a graph for three static routes with no pauses.
  A workflow that has to survive an indefinite wait between two separate
  HTTP requests is exactly the shape LangGraph4j's checkpointing exists
  for — reproducing this correctly by hand (persisting exactly where
  execution stopped, safely resuming without redoing prior side effects)
  is real, fiddly infrastructure work that the framework is doing for you.
- **`MemorySaver` is in-memory only** — a real production system needs a
  persistent checkpointer (Postgres/MySQL/Redis-backed savers exist in the
  LangGraph4j ecosystem) so a pending approval survives an app restart.
  This is flagged directly in `GraphConfig`, not glossed over.
- **The fail-safe default matters**: `HumanApprovalGateNode` defaults to
  `REJECTED` if it somehow gets resumed without a recorded decision —
  never fail-open on a financial approval gate.
- **Not every "wait for a person" scenario needs a graph.** If your
  approval step happens synchronously, in the same request, with the human
  right there (e.g., a confirmation dialog before submitting), you don't
  need checkpointing or interrupts at all — that's just normal request
  validation. Reach for this pattern specifically when real, unbounded time
  can pass between "started" and "decided."

## Notes / troubleshooting

- **LangGraph4j's checkpoint/interrupt API is the most version-sensitive
  part of this whole series** — more so even than Step 6's basic graph
  usage. If `MemorySaver`'s package, `CompileConfig.interruptBefore`,
  `RunnableConfig`, or `GraphInput.resume()` don't compile against your
  exact `langgraph4j-core` version, check
  https://langgraph4j.github.io/langgraph4j/how-tos/time-travel/ (the
  official guide this module's implementation is grounded in) for the
  current shape.
- **Resuming with the wrong threadId**: silently does nothing useful (no
  matching paused execution to resume) — always use the exact `threadId`
  returned from the original `PENDING_APPROVAL` response.
- **Calling `/decision` on a threadId that already completed**: undefined
  by design in this teaching example — a real system would check status
  first and reject a duplicate decision explicitly.
