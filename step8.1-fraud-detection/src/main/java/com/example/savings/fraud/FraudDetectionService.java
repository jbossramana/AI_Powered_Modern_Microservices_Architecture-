package com.example.savings.fraud;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * Runs inference for the trained logistic regression model — and this really
 * is the entire inference engine. Logistic regression's prediction is just:
 *
 *   1. standardize each feature:  z_i = (x_i - mean_i) / std_i
 *   2. weighted sum:              logit = intercept + sum(coefficient_i * z_i)
 *   3. squash to a probability:   probability = 1 / (1 + e^(-logit))
 *
 * No ML runtime, no model server, no GPU — just arithmetic on five numbers,
 * which is exactly why "keep the model simple" is a genuinely good default
 * for a well-defined, structured-data problem like this one, not just a
 * teaching-scale simplification.
 */
@Service
public class FraudDetectionService {

    private final FraudModel model;
    private final FeatureEngineering featureEngineering;

    public FraudDetectionService(FraudModel model, FeatureEngineering featureEngineering) {
        this.model = model;
        this.featureEngineering = featureEngineering;
    }

    public FraudAssessment assess(TransactionRequest tx) {
        double[] rawFeatures = featureEngineering.engineer(tx);

        double logit = model.intercept();
        double[] contributions = new double[rawFeatures.length];

        for (int i = 0; i < rawFeatures.length; i++) {
            double standardized = (rawFeatures[i] - model.featureMeans().get(i)) / model.featureStds().get(i);
            double contribution = model.coefficients().get(i) * standardized;
            contributions[i] = contribution;
            logit += contribution;
        }

        double probability = 1.0 / (1.0 + Math.exp(-logit));
        boolean isFraudulent = probability >= model.decisionThreshold();

        String riskLevel;
        if (probability < 0.3) riskLevel = "LOW";
        else if (probability < 0.6) riskLevel = "MEDIUM";
        else riskLevel = "HIGH";

        List<FraudAssessment.FeatureContribution> topFactors = java.util.stream.IntStream.range(0, rawFeatures.length)
                .mapToObj(i -> new FraudAssessment.FeatureContribution(model.featureNames().get(i), contributions[i]))
                .sorted(Comparator.comparingDouble((FraudAssessment.FeatureContribution fc) -> Math.abs(fc.contribution())).reversed())
                .toList();

        return new FraudAssessment(
                Math.round(probability * 10000) / 10000.0,
                isFraudulent,
                riskLevel,
                topFactors
        );
    }
}
