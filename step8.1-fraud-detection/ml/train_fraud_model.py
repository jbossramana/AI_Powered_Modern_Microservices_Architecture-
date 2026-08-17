"""
Trains a simple, fully explainable Logistic Regression fraud-detection model
on SYNTHETIC transaction data, and exports it as plain JSON (coefficients,
intercept, and feature standardization stats) so a Java service can run
inference with nothing more than arithmetic — no ML runtime library needed
on the Java side.

IMPORTANT: this data is entirely synthetic, generated from a hand-picked
"ground truth" rule plus random noise. It is NOT real transaction data and
this model should never be used for anything beyond this teaching example.

FEATURE ENGINEERING NOTE (worth reading before you skim past it):
An earlier version of this script fed raw hourOfDay and transactionsLastHour
directly into the model and got poor recall (~0.12). The reason: the true
fraud signal for "late night" wraps around midnight (both hour=1 and hour=23
are risky, hour=13 is not) and "high velocity" is a step effect (safe below
a threshold, risky above it) — neither is a straight-line relationship, and
a LINEAR model literally cannot represent either shape from the raw numbers
alone. The fix isn't a fancier model, it's better features: engineer the
non-linear effects into binary flags (isLateNightHour, isHighVelocity)
BEFORE training. This is one of the most common real-world lessons in
applied ML — feature engineering usually matters more than model choice.
"""

import json
import numpy as np
import pandas as pd
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split
from sklearn.metrics import accuracy_score, precision_score, recall_score, f1_score, roc_auc_score

RNG = np.random.default_rng(42)
N_SAMPLES = 5000

# ---------- 1. Generate synthetic raw features ----------
amount = np.round(RNG.lognormal(mean=3.5, sigma=1.1, size=N_SAMPLES), 2)          # mostly $20-$300, some large
hour_of_day = RNG.integers(0, 24, size=N_SAMPLES)
distance_from_home_km = np.round(np.abs(RNG.normal(loc=5, scale=15, size=N_SAMPLES)), 1)
transactions_last_hour = RNG.poisson(lam=0.4, size=N_SAMPLES)
is_new_merchant = RNG.binomial(1, 0.2, size=N_SAMPLES)

raw = pd.DataFrame({
    "amount": amount,
    "hourOfDay": hour_of_day,
    "distanceFromHomeKm": distance_from_home_km,
    "transactionsLastHour": transactions_last_hour,
    "isNewMerchant": is_new_merchant,
})

# ---------- 2. Ground-truth fraud signal (synthetic, hand-picked weights) ----------
is_late_night = ((raw["hourOfDay"] < 5) | (raw["hourOfDay"] >= 23)).astype(int)
is_high_velocity = (raw["transactionsLastHour"] >= 2).astype(int)

true_logit = (
    -4.2
    + 0.008 * raw["amount"]
    + 1.6 * is_late_night
    + 0.035 * raw["distanceFromHomeKm"]
    + 1.9 * is_high_velocity
    + 1.3 * raw["isNewMerchant"]
)
true_prob = 1 / (1 + np.exp(-true_logit))
raw["isFraud"] = RNG.binomial(1, true_prob)

print(f"Synthetic dataset generated: {N_SAMPLES} transactions, "
      f"{raw['isFraud'].sum()} labeled fraud ({100*raw['isFraud'].mean():.1f}%)")

# ---------- 3. ENGINEERED features actually used for training ----------
# This is the feature set the Java service must reproduce at inference time —
# see FeatureEngineering.java, which mirrors this exact logic.
df = pd.DataFrame({
    "amount": raw["amount"],
    "isLateNightHour": is_late_night,
    "distanceFromHomeKm": raw["distanceFromHomeKm"],
    "isHighVelocity": is_high_velocity,
    "isNewMerchant": raw["isNewMerchant"],
    "isFraud": raw["isFraud"],
})

feature_cols = ["amount", "isLateNightHour", "distanceFromHomeKm", "isHighVelocity", "isNewMerchant"]
X = df[feature_cols].values
y = df["isFraud"].values

# ---------- 4. Standardize features (zero mean, unit variance) ----------
means = X.mean(axis=0)
stds = X.std(axis=0)
stds[stds == 0] = 1.0  # guard against divide-by-zero for constant columns
X_scaled = (X - means) / stds

X_train, X_test, y_train, y_test = train_test_split(
    X_scaled, y, test_size=0.25, random_state=42, stratify=y
)

# ---------- 5. Train logistic regression ----------
model = LogisticRegression(random_state=42, max_iter=1000, class_weight="balanced")
model.fit(X_train, y_train)

y_pred = model.predict(X_test)
y_proba = model.predict_proba(X_test)[:, 1]

print("\n--- Test set evaluation (engineered features, class_weight=balanced) ---")
print(f"Accuracy:  {accuracy_score(y_test, y_pred):.3f}")
print(f"Precision: {precision_score(y_test, y_pred):.3f}")
print(f"Recall:    {recall_score(y_test, y_pred):.3f}")
print(f"F1:        {f1_score(y_test, y_pred):.3f}")
print(f"ROC-AUC:   {roc_auc_score(y_test, y_proba):.3f}")

# ---------- 6. Export as plain JSON for the Java side ----------
export = {
    "featureNames": feature_cols,
    "featureMeans": means.tolist(),
    "featureStds": stds.tolist(),
    "coefficients": model.coef_[0].tolist(),
    "intercept": float(model.intercept_[0]),
    "decisionThreshold": 0.5,
    "trainingMetadata": {
        "samples": N_SAMPLES,
        "fraudRate": float(df["isFraud"].mean()),
        "testAccuracy": float(accuracy_score(y_test, y_pred)),
        "testPrecision": float(precision_score(y_test, y_pred)),
        "testRecall": float(recall_score(y_test, y_pred)),
        "testRocAuc": float(roc_auc_score(y_test, y_proba)),
        "note": "Trained on fully SYNTHETIC data for teaching purposes only.",
    },
}

output_path = "../src/main/resources/model/fraud_model.json"
with open(output_path, "w") as f:
    json.dump(export, f, indent=2)

print(f"\nModel exported to {output_path}")
print("\nLearned coefficients (on standardized engineered features):")
for name, coef in zip(feature_cols, model.coef_[0]):
    print(f"  {name:24s} {coef:+.4f}")
print(f"  {'intercept':24s} {model.intercept_[0]:+.4f}")

