package com.example.savings.tools;

import com.example.savings.fraud.FraudAssessment;
import com.example.savings.fraud.FraudDetectionService;
import com.example.savings.fraud.TransactionRequest;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * Wraps the trained logistic regression model as a fourth tool, alongside
 * AccountTools and RagTools. From the model's point of view this is no
 * different from any other @Tool — it just happens to be backed by a real
 * trained classifier instead of static data or a vector search.
 *
 * This is the point of this whole module: not every capability behind an
 * agent needs to BE an LLM call. Fraud scoring is a well-defined, structured
 * classification problem — a small logistic regression model solves it
 * better, faster, and far more cheaply than asking an LLM to "judge" fraud
 * risk from a text description ever could.
 */
@Component
public class FraudTools {

    private final FraudDetectionService fraudDetectionService;

    public FraudTools(FraudDetectionService fraudDetectionService) {
        this.fraudDetectionService = fraudDetectionService;
    }

    @Tool(description = "Assess the fraud risk of a specific transaction using a trained machine " +
            "learning model. Requires the transaction amount, the hour of day (0-23) it occurred, " +
            "the distance from the customer's home in kilometers, how many transactions occurred " +
            "in the last hour (velocity), and whether the merchant is new to this customer.")
    public String checkFraudRisk(double amount, int hourOfDay, double distanceFromHomeKm,
                                   int transactionsLastHour, boolean isNewMerchant) {

        FraudAssessment assessment = fraudDetectionService.assess(
                new TransactionRequest(amount, hourOfDay, distanceFromHomeKm, transactionsLastHour, isNewMerchant));

        String factors = assessment.topContributingFactors().stream()
                .limit(3)
                .map(f -> String.format("%s (%s%.2f)", f.feature(), f.contribution() >= 0 ? "+" : "", f.contribution()))
                .collect(Collectors.joining(", "));

        return String.format(
                "Fraud risk assessment: %.1f%% probability of fraud, risk level %s (%s). " +
                        "Top contributing factors: %s.",
                assessment.fraudProbability() * 100,
                assessment.riskLevel(),
                assessment.isFraudulent() ? "flagged as fraudulent" : "not flagged",
                factors
        );
    }
}
