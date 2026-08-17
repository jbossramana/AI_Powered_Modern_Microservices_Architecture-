package com.example.savings.loan;

import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Simulated backend data, same pattern established since Step 2's
 * AccountTools -- a caller only supplies an account ID and a requested
 * amount; everything else Drools needs (balance, account age, fraud flag,
 * missed payments) is looked up here, the way it would come from a real
 * core banking system in production.
 */
@Component
public class LoanApplicantProfileStore {

    public record Profile(double balance, String accountType, int accountAgeMonths,
                            boolean hasFraudFlag, int missedPaymentsLast12Months) {}

    private static final Map<String, Profile> PROFILES = Map.of(
            // Clean Regular account -- should be approved at standard rate.
            "SAV-1001", new Profile(15000.75, "Regular", 36, false, 0),
            // Long-standing Premium account -- should be approved at preferential rate.
            "SAV-1002", new Profile(250000.00, "Premium", 60, false, 0),
            // Too new -- should be rejected regardless of requested amount.
            "SAV-1003", new Profile(500.25, "Regular", 3, false, 1),
            // Active fraud flag -- should be rejected regardless of everything else.
            "SAV-1004", new Profile(8000.00, "Regular", 24, true, 0)
    );

    public Profile getProfile(String accountId) {
        return PROFILES.get(accountId);
    }
}
