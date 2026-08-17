package com.example.savings.fraud;

import java.util.List;

public record FraudAssessment(
        double fraudProbability,
        boolean isFraudulent,
        String riskLevel,
        List<FeatureContribution> topContributingFactors
) {
    public record FeatureContribution(String feature, double contribution) {}
}
