# STEP 8 — Applied ML: Fraud Detection

**Series**: Savings Account Assistant — Step 8 (extension)
step1 → step2 → step3 → step4-rag → step5-mcp → step6-agent-orchestration → step7-ai-gateway → **`step8-fraud-detection`**

Every capability so far has been either static simulated data (`AccountTools`),
a document search (`RagTools`), or an LLM call itself. This step adds a
genuinely different kind of capability: a **real trained machine learning
model** — a simple logistic regression classifier — wired in as a fourth
tool alongside the other three, extending the router from Module 4's
three-way decision to a **four-way** one (TOOL / RAG / **FRAUD** / DIRECT).

## The central lesson of this module

**Not every capability behind an agent needs to be an LLM call.** Fraud
scoring is a well-defined, structured classification problem with clear
numeric inputs (amount, time, location, velocity) — a small, fast, fully
explainable logistic regression model solves it better, cheaper, and more
reliably than asking an LLM to "judge" fraud risk from a text description
ever could. This module shows the two working side by side: the ML model
as its own direct REST endpoint (`/fraud/check`, zero LLM involvement), and
the *same* model wired in as a tool the agent can choose to call.

## Concepts introduced here

| Concept | Where |
|---|---|
| Logistic regression inference by hand | `FraudDetectionService` — standardize → weighted sum → sigmoid, ~15 lines, no ML runtime library |
| Feature engineering | `FeatureEngineering` — converts raw fields into the exact engineered inputs the model was trained on |
| Training/serving skew (a real production ML bug class) | Called out directly in `FeatureEngineering`'s Javadoc — the Java logic must mirror the Python training script exactly |
| Explainability | `FraudAssessment.topContributingFactors` — which features drove a specific prediction, not just the final number |
| Precision/recall tradeoff | Discussed below and in the training script's comments |
| A fourth router option, same pattern as Module 4 | `AgentService` — FRAUD is just another named route, no different in kind to the router than TOOL or RAG |

## How the model was trained

`ml/train_fraud_model.py` (included in this project, fully reproducible):

1. Generates **5,000 fully synthetic transactions** — this is not real
   financial data, and this model must never be used beyond this teaching
   example.
2. **First attempt failed instructively**: feeding raw `hourOfDay` and
   `transactionsLastHour` straight into the model gave poor recall (~0.12,
   ROC-AUC 0.72). The reason: "late at night" wraps around midnight and
   "high velocity" is a step-threshold effect — neither is a straight-line
   relationship, and a *linear* model cannot represent either shape from
   raw numbers alone.
3. **The fix was feature engineering, not a fancier model**: two binary
   flags — `isLateNightHour`, `isHighVelocity` — computed before training.
   Recall jumped to **0.76**, ROC-AUC to **0.83**, using `class_weight="balanced"`
   to compensate for fraud being a rare class (~12% of transactions).
4. Exports coefficients, intercept, and per-feature mean/std as plain JSON
   (`src/main/resources/model/fraud_model.json`) — no ONNX, no PMML, no
   Python runtime needed on the Java side at all.

Re-run it yourself:
```bash
cd ml
pip install -r requirements.txt --break-system-packages
python3 train_fraud_model.py
```

## Architecture

```
                    ┌─────────────────────────────────────────────┐
POST /fraud/check → │  FraudController (NO LLM involved)             │
                    │       │                                        │
                    │       v                                        │
                    │  FraudDetectionService.assess(transaction)      │
                    │       │                                        │
GET /savings/ask  → │  AgentService.ask(question)                    │
                    │       │                                        │
                    │       v                                        │
                    │  routeQuestion() → TOOL / RAG / FRAUD / DIRECT  │
                    │       │                              │         │
                    │       │                     (if FRAUD)│         │
                    │       │                              v         │
                    │       │                    ChatClient.tools(FraudTools)
                    │       │                              │         │
                    │       │                              v         │
                    │       └──────────────────→ FraudDetectionService.assess(...)
                    │                                       │         │
                    │                                       v         │
                    │                    FeatureEngineering.engineer(tx)
                    │                                       │         │
                    │                                       v         │
                    │              fraud_model.json (coefficients, intercept,
                    │               feature means/stds — loaded once at startup)
                    └─────────────────────────────────────────────┘
```

## Prerequisites

- JDK 21+
- Maven
- Ollama running locally:
  ```bash
  ollama pull llama3.2
  ollama pull nomic-embed-text
  ```
- (Optional, only if you want to re-train) Python 3 with `scikit-learn`,
  `numpy`, `pandas` — see `ml/requirements.txt`. The trained model JSON is
  already included, so this is not required to run the Spring Boot app.

## Run it

```bash
mvn spring-boot:run
curl -X POST http://localhost:8080/savings/ingest
```

## Test it

### 1. Direct ML inference — no LLM at all

```bash
curl -X POST "http://localhost:8080/fraud/check" ^
  -H "Content-Type: application/json" ^
  -d "{\"amount\":45.00,\"hourOfDay\":14,\"distanceFromHomeKm\":2.0,\"transactionsLastHour\":0,\"isNewMerchant\":false}"
```
Expected: a **low** fraud probability (~0.17), `riskLevel: "LOW"` — an
ordinary daytime purchase near home from a known merchant.

```bash
curl -X POST "http://localhost:8080/fraud/check" ^
  -H "Content-Type: application/json" ^
  -d "{\"amount\":2500.00,\"hourOfDay\":2,\"distanceFromHomeKm\":250.0,\"transactionsLastHour\":8,\"isNewMerchant\":true}"

```
This  payload represents:

Amount: 2500.00 (large transaction)
Hour: 2 (late night)
Distance: 250 km (far from home)
Transactions in last hour: 8 (rapid activity)
New merchant: true (unfamiliar merchant)

These features together should drive the model toward a HIGH risk prediction.


### 2. Same model, called by the agent

```bash
curl "http://localhost:8080/savings/ask?question=Is+a+%24350+purchase+at+2am+from+a+new+merchant+45km+away%2C+with+3+other+transactions+in+the+last+hour%2C+suspicious%3F"
```
The router should classify this as `FRAUD`, the model should call
`checkFraudRisk` with the details extracted from the question, and the
final answer should mention the high risk level and top contributing
factors.

### 3. Confirm the other three routes still work

```bash
curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"                       # TOOL
curl "http://localhost:8080/savings/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"        # RAG
curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"                              # DIRECT
```

## Project layout

```
step8-fraud-detection/
├── pom.xml
├── README.md
├── ml/
│   ├── train_fraud_model.py     ← reproducible training script
│   └── requirements.txt
└── src/main/
    ├── java/com/example/savings/
    │   ├── Step8Application.java
    │   ├── fraud/
    │   │   ├── FraudModel.java            (deserializes fraud_model.json)
    │   │   ├── FraudModelConfig.java      (loads it once at startup)
    │   │   ├── TransactionRequest.java    (raw input DTO)
    │   │   ├── FeatureEngineering.java    (raw fields → engineered features)
    │   │   ├── FraudDetectionService.java (the entire inference engine)
    │   │   └── FraudAssessment.java       (result + explainability)
    │   ├── tools/
    │   │   ├── AccountTools.java   (copied unchanged from Step 4)
    │   │   ├── RagTools.java       (copied unchanged from Step 4)
    │   │   └── FraudTools.java     (new — wraps the ML model as a @Tool)
    │   ├── config/VectorStoreConfig.java (copied unchanged from Step 4)
    │   ├── service/
    │   │   ├── AgentService.java   (router extended to 4-way)
    │   │   └── IngestionService.java (copied unchanged from Step 4)
    │   └── controller/
    │       ├── SavingsController.java
    │       └── FraudController.java (new — direct ML endpoint)
    └── resources/
        ├── application.yml
        ├── model/fraud_model.json  (the trained model, already exported)
        └── docs/                    (copied unchanged from Step 4)
```

## Discussion: why "simple" was the right call here

- **Structured, low-dimensional, well-understood problem** → logistic
  regression is a *reasonable default*, not a toy stand-in for something
  fancier. The five engineered features are exactly the signal a fraud
  analyst would look at by hand.
- **Fully explainable** — every prediction comes with which features drove
  it and by how much, which matters enormously for a fraud decision a
  customer might dispute.
- **Zero inference infrastructure** — the entire "ML runtime" on the Java
  side is ~15 lines of arithmetic. No model server, no GPU, no separate
  deployment to manage — consistent with this whole series' "no unnecessary
  infrastructure" philosophy (same reason `SimpleVectorStore` was used
  instead of a real vector database in Module 4).
- **The precision/recall tradeoff is real and worth sitting with**: this
  model catches ~76% of fraud (recall) but is only right ~27% of the time
  when it flags something (precision) — meaning most flagged transactions
  are actually legitimate. That's a deliberate, `class_weight="balanced"`
  choice favoring "don't miss fraud" over "don't annoy customers," and a
  real business tradeoff a real fraud team would have to negotiate, not a
  flaw to be optimized away by default.

## Notes / troubleshooting

- **Extreme inputs saturate toward probability 1.0 or 0.0**: try an amount
  of $10,000 — the model has never seen anything like that in training
  (mean ~$59), so its standardized value is enormous and the prediction
  becomes unreliable extrapolation, not a real signal. This is a genuine,
  common ML production risk (models degrade outside their training
  distribution), not a bug in this implementation.
- **Router sends a fraud question to TOOL or DIRECT instead of FRAUD**: same
  class of issue as every other router extension in this series — tighten
  `routeQuestion()`'s prompt wording or add a labeled example.
- **Changed a feature engineering rule and now predictions look wrong**:
  the Java `FeatureEngineering` logic must exactly mirror
  `ml/train_fraud_model.py`'s feature construction. If you change one
  without the other, you've introduced training/serving skew — re-run the
  training script and re-export the JSON after any change to either side.
- **Want to see the raw numbers a request produces?** `FraudAssessment`
  includes `topContributingFactors` — log or inspect that directly rather
  than only looking at the final probability.
