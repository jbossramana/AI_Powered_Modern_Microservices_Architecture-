package com.example.savings.fraud;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;

/**
 * Plain Java representation of fraud_model.json — the artifact exported by
 * ml/train_fraud_model.py. Nothing here is ML-framework-specific; it's just
 * numbers (coefficients, an intercept, and per-feature standardization
 * stats) that FraudDetectionService turns into a probability via arithmetic.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FraudModel(
        List<String> featureNames,
        List<Double> featureMeans,
        List<Double> featureStds,
        List<Double> coefficients,
        double intercept,
        double decisionThreshold,
        Map<String, Object> trainingMetadata
) {
}
