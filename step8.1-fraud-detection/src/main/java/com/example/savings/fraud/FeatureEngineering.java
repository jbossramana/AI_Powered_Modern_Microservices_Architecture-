package com.example.savings.fraud;

import org.springframework.stereotype.Component;

/**
 * Converts raw transaction fields into the exact engineered feature vector
 * the model was trained on — this logic MUST mirror ml/train_fraud_model.py
 * exactly, feature-for-feature and in the same order:
 *
 *   ["amount", "isLateNightHour", "distanceFromHomeKm", "isHighVelocity", "isNewMerchant"]
 *
 * This is a real, common piece of ML-serving architecture: raw request
 * fields are rarely fed straight into a model. A feature engineering step
 * sits between the API and the model, and it has to stay in lockstep with
 * whatever the training pipeline did — if the two drift apart, the model
 * silently gets garbage inputs (a real, common production ML bug called
 * "training/serving skew").
 */
@Component
public class FeatureEngineering {

    public double[] engineer(TransactionRequest tx) {
        double isLateNightHour = (tx.hourOfDay() < 5 || tx.hourOfDay() >= 23) ? 1.0 : 0.0;
        double isHighVelocity = (tx.transactionsLastHour() >= 2) ? 1.0 : 0.0;
        double isNewMerchant = tx.isNewMerchant() ? 1.0 : 0.0;

        return new double[] {
                tx.amount(),
                isLateNightHour,
                tx.distanceFromHomeKm(),
                isHighVelocity,
                isNewMerchant,
        };
    }
}
