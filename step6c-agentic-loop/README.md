# STEP 6c — A True Agentic Loop with LangGraph4j

**Series**: Savings Account Assistant — Step 6c (extension of Step 6)
step1 → step2 → step3 → step4-rag → step5-mcp → step6-agent-orchestration → step6b-human-approval → **`step6c-agentic-loop`** → step7-ai-gateway → step8-fraud-detection → step9-owasp-security → step10-drools-llm-loan-decision

Step 6 built a graph, but it was still a **one-shot decision**: classify the
question, execute exactly one branch, done. Step 6b introduced a **pause**,
but the flow was still linear otherwise. Neither has an actual **loop** —
and a loop is what most people mean when they say "agentic": an agent that
autonomously decides, one step at a time, which action to take next,
observes the result, and keeps going until *it* decides it has enough to
answer. This module builds that.

## The honest question this module has to answer first

Spring AI's `ChatClient.tools(...).call()` **already loops internally**
when a model needs to call several tools to answer one question — you've
been relying on this since Step 2 without necessarily noticing it. So
before writing a single line of graph code: **what does LangGraph4j
actually add here that one `.call()` with three tools registered wouldn't
already do for free?**

Two honest answers, both demonstrated in this module:

1. **Per-step visibility.** Spring AI's internal tool loop is a black box —
   you get the final answer, not a clean log of which tool was called in
   what order and why. `AgenticController` returns the exact sequence of
   actions the agent took, because the graph makes each step a real,
   inspectable node visit.
2. **A hard iteration cap, enforced in code, not just requested in a
   prompt.** `AgentReasonNode` checks `iterationCount >= maxIterations` and
   forces a stop — a structural safety valve against a model that gets
   stuck repeating itself, which is awkward to bolt onto Spring AI's
   built-in loop but trivial here since it's just an `if` at the top of an
   ordinary graph node.

If you don't need either of those, registering multiple `@Tool`s on one
`ChatClient` call (Steps 2-4's approach) is genuinely simpler and still
correct — this module isn't claiming the graph is required, only showing
what it buys you when you do want that visibility and that safety valve.

## The graph — note the cycle

```
      START
        |
        v
  +-->"agent_reason"----+
  |         |            |
  |    nextAction?       |
  |         |            |
  |    FINISH ---------> END
  |         |
  |    (a tool action)
  |         |
  |         v
  +--"execute_action"
```

Compare this to Step 6's shape (a straight line with one branch). This one
has an actual **cycle** — `execute_action` routes back to `agent_reason`,
and the graph can pass through that cycle multiple times before ever
reaching `END`. That cycle is the entire structural difference between
"routing" and "an agentic loop."

## Concepts introduced here

| Concept | Where |
|---|---|
| A loop-back edge (`addEdge("execute_action", "agent_reason")`) | `GraphConfig` — the one line that turns a pipeline into a loop |
| An iteration counter living in graph state | `AgenticState.iterationCount` |
| A hard safety cap, checked in Java before the model is even asked | `AgentReasonNode` |
| Structured single-action parsing (`ACTION: ... / ANSWER: ...`) instead of Spring AI's tool-calling protocol | `AgentReasonNode` — deliberate, see "honest question" above |
| Deterministic dispatch + fact accumulation, isolated from the reasoning step | `ExecuteActionNode` |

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

### A question needing multiple investigative steps

```bash
curl "http://localhost:8080/savings/investigate?accountId=SAV-1002&question=Give+me+a+full+picture+of+this+account+-+balance%2C+recent+activity%2C+and+whether+anything+looks+risky"
```

Watch the `actionsTaken` array in the response — for SAV-1002 (which has a
deliberately larger, more active transaction history), a well-behaved model
should pick something like `["GET_BALANCE", "GET_HISTORY", "CHECK_RISK",
"FINISH"]`, in that order, autonomously — nobody told it to call all three;
it decided that on its own, one step at a time.

### A simple question needing only one step

```bash
curl "http://localhost:8080/savings/investigate?accountId=SAV-1001&question=What+is+the+balance%3F"
```

A well-behaved model should recognize this needs only `GET_BALANCE` before
`FINISH` — `actionsTaken` should be short, proving the agent isn't
mechanically calling every tool regardless of the question.

### Forcing the safety cap

Lower `agent.max-iterations` to `1` in `application.yml`, restart, and ask
the multi-step question again. `stepsTaken` should hit the cap, and the
final answer should explicitly say it stopped early with partial
information — the graph enforced the limit even though the model was
mid-investigation.

## Project layout

```
step6c-agentic-loop/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step6cApplication.java
    │   ├── state/AgenticState.java
    │   ├── nodes/
    │   │   ├── AgentReasonNode.java     ← the loop's decision point
    │   │   └── ExecuteActionNode.java   ← deterministic dispatch
    │   ├── tools/AccountDataSource.java (plain Java, not @Tool -- see Javadoc)
    │   ├── config/GraphConfig.java      ← the loop-back edge
    │   └── controller/AgenticController.java
    └── resources/
        └── application.yml
```

## Discussion: when to reach for a loop like this

- **Good fit**: multi-step investigation or research tasks where the number
  and order of steps genuinely can't be known in advance, and where you
  need an audit trail of what the agent actually did, or a hard ceiling on
  how much it's allowed to do autonomously before a human should get
  involved.
- **Overkill**: anything where you already know which tools are relevant up
  front (Steps 2-4's pattern), or where Spring AI's built-in tool-calling
  loop's opacity isn't actually a problem for your use case — don't reach
  for a hand-rolled loop just because "agentic" sounds more sophisticated
  than "call the right three tools."
- **A natural combination point**: pair this with Step 6b's
  `interruptBefore` if one of the actions in the loop should pause for
  human approval before executing (e.g., if `CHECK_RISK` comes back
  elevated, interrupt before allowing further autonomous investigation) —
  not built here, to keep this module focused on the loop mechanics
  specifically, but the two patterns compose cleanly.

## Notes / troubleshooting

- **The agent repeats an action it already took**: the prompt explicitly
  asks it not to, but this is a real model-reliability limit, the same
  class of issue flagged throughout this series — try `llama3.1` if
  `llama3.2:3b` loops more than expected, and watch `actionsTaken` to see
  it happening directly rather than guessing.
- **`ACTION:` / `ANSWER:` parsing fails and the loop stops immediately**:
  `AgentReasonNode` fails safe to `FINISH` with whatever was gathered, on
  purpose — never fail toward looping forever on a parse error. Enable
  `org.springframework.ai: DEBUG` to see the model's raw, unparsed response
  and adjust the prompt wording if this happens often.
- **Same LangGraph4j version-sensitivity caveat as Steps 6 and 6b**: check
  https://langgraph4j.github.io if `node_async`, `edge_async`, or the
  `.stream()` return type don't match this module's code exactly.
