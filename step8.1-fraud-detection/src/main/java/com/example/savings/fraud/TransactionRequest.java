package com.example.savings.fraud;

/**
 * Raw transaction fields as a caller (or the agent's tool) would naturally
 * provide them — nothing pre-engineered yet. FeatureEngineering.java is
 * responsible for turning these into the model's actual input vector.
 */
public record TransactionRequest(
        double amount,
        int hourOfDay,
        double distanceFromHomeKm,
        int transactionsLastHour,
        boolean isNewMerchant
) {
}
