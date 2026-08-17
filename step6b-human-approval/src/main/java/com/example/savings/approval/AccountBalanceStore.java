package com.example.savings.approval;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simulated, MUTABLE account balances — deliberately different from every
 * earlier module's static, read-only account map. This graph actually
 * changes a balance when a withdrawal is approved and processed, so a
 * plain immutable Map.of(...) (as used everywhere else in this series)
 * won't do; a ConcurrentHashMap is the simplest thing that can be safely
 * written to.
 */
@Component
public class AccountBalanceStore {

    private final Map<String, Double> balances = new ConcurrentHashMap<>(Map.of(
            "SAV-1001", 15000.75,
            "SAV-1002", 250000.00,
            "SAV-1003", 500.25
    ));

    public boolean accountExists(String accountId) {
        return balances.containsKey(accountId);
    }

    public double getBalance(String accountId) {
        return balances.getOrDefault(accountId, 0.0);
    }

    public boolean hasSufficientFunds(String accountId, double amount) {
        return getBalance(accountId) >= amount;
    }

    /**
     * @return the new balance after the withdrawal.
     */
    public double withdraw(String accountId, double amount) {
        return balances.merge(accountId, -amount, Double::sum);
    }
}
