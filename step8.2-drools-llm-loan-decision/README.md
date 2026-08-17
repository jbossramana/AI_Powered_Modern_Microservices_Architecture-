# STEP 10 — Drools + LLM: Rules Decide, the Model Explains

**Series**: Savings Account Assistant — Step 10 (extension)
step1 → step2 → step3 → step4-rag → step5-mcp → step6-agent-orchestration → step6b-human-approval → step7-ai-gateway → step8-fraud-detection → step9-owasp-security → **`step10-drools-llm-loan-decision`**

Every earlier module answered "should the LLM handle this?" by either using
it directly (Steps 1-7) or explicitly ruling it out in favor of a trained
model (Step 8) or hardened code (Step 9). This module introduces a third
option: a **business rules engine** decides, and the LLM's only job is to
**explain** the decision afterward — a very common, very real pattern in
regulated industries (loans, insurance underwriting, claims) where the
decision itself must be deterministic and auditable, but the customer still
deserves a clear, human explanation of it.

## The one rule this whole module is built around

**Drools decides. The LLM narrates. Never the other way around.** This is
Step 9's "never let the LLM be the authorization boundary" lesson, applied
to a decision boundary instead. `LoanDecisionService` runs Drools to
completion — `approved`, `interestRate`, and `reviewRequired` are all final
— *before* the LLM is ever called. The LLM has no tools, no way to look up
more data, and structurally no path by which its output could change the
decision. Read `LoanDecisionService`'s Javadoc for exactly why the *order*
of those two steps is the entire point.

## Why a rules engine instead of Java if/switch

- **Auditable and explainable by design** — every rule that fired
  contributes a human-readable reason to `LoanDecision.reasons`, automatically.
- **Changeable without a Java redeploy in spirit** — the eligibility policy
  lives entirely in `loan-eligibility.drl`, a business-readable text file, not
  scattered across conditional branches in a service class. A compliance
  or business team could review (and in many real Drools deployments,
  update) that file without touching Java code.
- **Composable** — adding a ninth rule to this policy doesn't require
  understanding or modifying the other eight; each rule is self-contained,
  unlike an `if/else if` chain where order and prior branches matter.

## The rules (`loan-eligibility.drl`)

| Rule | Effect |
|---|---|
| Fraud flag present | Reject |
| Account age < 6 months | Reject |
| More than 2 missed payments in 12 months | Reject |
| Amount > 5x balance (Regular accounts) | Reject |
| Amount > 10x balance (Premium accounts) | Reject |
| Not rejected + Premium account | Approve at 5.5% |
| Not rejected + Regular account | Approve at 8.9% |
| Approved + amount > $6,000 | Flag for manual review |

## Architecture

```
POST /savings/loan-application?accountId=...&requestedAmount=...&purposeNote=...
        │
        ▼
LoanDecisionService.decide(accountId, requestedAmount, purposeNote)
        │
        ├─ 1. LoanApplicantProfileStore.getProfile(accountId)
        │        (simulated balance, account type, age, fraud flag, missed payments)
        │
        ├─ 2. LoanEligibilityService.evaluate(application)   ← DROOLS, AUTHORITATIVE
        │        │
        │        ▼
        │   KieSession.insert(application, decision) + fireAllRules()
        │        │
        │        ▼
        │   loan-eligibility.drl fires whichever rules match
        │        │
        │        ▼
        │   LoanDecision{approved, interestRate, reviewRequired, reasons[]}  ← FINAL, unchangeable from here
        │
        └─ 3. LoanExplanationService.explain(application, decision)   ← LLM, EXPLANATORY ONLY
                 │
                 ▼
            ChatClient (no tools, no data access — just the decision as context)
                 │
                 ▼
            Natural-language explanation for the customer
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

## Test it — four profiles, four different rule paths

```bash
# SAV-1001: Regular, clean history, small amount -> approved, standard rate
curl -X POST "http://localhost:8080/savings/loan-application?accountId=SAV-1001&requestedAmount=3000&purposeNote=Home+renovation"

# SAV-1002: Premium, large amount within policy -> approved, preferential rate, review flagged (>$6,000)
curl -X POST "http://localhost:8080/savings/loan-application?accountId=SAV-1002&requestedAmount=20000&purposeNote=Business+expansion"

# SAV-1003: account only 3 months old -> rejected, regardless of amount
curl -X POST "http://localhost:8080/savings/loan-application?accountId=SAV-1003&requestedAmount=1000&purposeNote=Car+repair"

# SAV-1004: active fraud flag -> rejected, regardless of everything else
curl -X POST "http://localhost:8080/savings/loan-application?accountId=SAV-1004&requestedAmount=2000&purposeNote=Medical+bills"
```

Each response includes `droolsReasons` (exactly what the rules engine
decided and why) alongside `explanation` (the LLM's natural-language
narration of those same reasons) — compare them directly. The reasons list
should never contain anything the explanation contradicts, and the
explanation should never contain a reason that isn't in the list.

## Project layout

```
step10-drools-llm-loan-decision/
├── pom.xml
├── README.md
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step10Application.java
    │   ├── config/DroolsConfig.java          (compiles the DRL at startup)
    │   ├── loan/
    │   │   ├── LoanApplication.java           (Drools fact: the request)
    │   │   ├── LoanDecision.java              (Drools fact: populated only by rules)
    │   │   ├── LoanApplicantProfileStore.java (simulated backend data)
    │   │   ├── LoanEligibilityService.java    (runs Drools — zero logic of its own)
    │   │   ├── LoanExplanationService.java    (LLM — explains only, cannot decide)
    │   │   └── LoanDecisionService.java       (combines the two, in that order)
    │   └── controller/LoanController.java
    └── resources/
        ├── application.yml
        └── rules/loan-eligibility.drl         ← the actual eligibility policy
```

## Discussion: when this pattern is (and isn't) the right call

- **Use it when the decision itself must be deterministic, auditable, and
  defensible** — loan/credit decisions, insurance underwriting, regulatory
  eligibility checks, anything a customer could reasonably dispute and ask
  "why exactly was I rejected?" A rules engine gives you a precise,
  reproducible answer. An LLM, run twice on the same input, might not.
- **Don't reach for Drools just because a decision involves multiple
  conditions.** Step 3's TOOL/RAG/DIRECT router has "multiple conditions"
  too, and a hand-written classifier prompt is the right tool there — the
  difference is that router's cost of being wrong is a misrouted question,
  not a wrongly denied loan. Match the rigor of the decision mechanism to
  the stakes of getting it wrong.
- **The LLM step still adds real value**, even though it can't decide
  anything: `LoanDecision.reasons` is accurate but terse ("Requested amount
  exceeds 5x account balance"). Most customers want that translated into
  something that reads like a person wrote it, not a rules-engine log line.
  That translation is a legitimate, low-risk LLM use case precisely
  *because* it happens after the stakes-bearing decision is already locked in.
- **A natural extension point**: combine this with Step 6b's human-approval
  pattern — route any `reviewRequired == true` decision into a LangGraph4j
  graph that pauses for a human loan officer before disbursement, the same
  way Step 6b paused large withdrawals. Not built here, to keep this module
  focused on the Drools+LLM pairing specifically, but the pieces from both
  modules would combine cleanly.

## Notes / troubleshooting

- **Drools build/compile errors on startup**: Drools' Maven module
  boundaries have shifted across major versions — this project pins
  `10.2.0`. If you get a missing-class error during DRL compilation, check
  https://mvnrepository.com/artifact/org.drools/drools-core for what your
  exact version actually needs; this is flagged directly in `pom.xml`'s
  comments too, the same way this series flags LangGraph4j's version
  sensitivity elsewhere.
- **A rule doesn't seem to fire**: check `salience` values in the DRL —
  rejection rules run first (`salience 100`), then approval rules
  (`salience 50`), then the review-flag rule last (`salience 10`), so a
  rejection always wins over a later-evaluated approval attempt for the
  same application.
- **Explanation text doesn't match the reasons list**: that's a real bug
  worth reporting, not expected behavior — the system prompt in
  `LoanExplanationService` explicitly forbids inventing or omitting
  reasons. If you see it happen, it's the same class of LLM-reliability
  issue flagged throughout this series (try a stronger model, or check
  with `logging.level.org.springframework.ai: DEBUG`).
- **Unknown account ID**: try any ID other than SAV-1001 through SAV-1004 —
  returns a clean "no account found" result with no Drools or LLM call at all.
