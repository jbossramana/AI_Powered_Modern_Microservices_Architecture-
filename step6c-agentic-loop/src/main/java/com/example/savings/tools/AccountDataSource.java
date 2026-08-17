package com.example.savings.tools;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * The three pieces of simulated data the agent can investigate. Deliberately
 * plain Java methods, not @Tool-annotated — this module's whole point is
 * that the GRAPH decides which of these to call and when, not Spring AI's
 * built-in tool-calling loop. See AgentReasonNode and ExecuteActionNode.
 *
 * The fraud check here is a DELIBERATELY SIMPLE heuristic (a single large
 * transaction, or more than 3 transactions total) -- not Step 8's trained
 * logistic regression model. Keeping it simple keeps this module focused on
 * the orchestration pattern; swap in Step 8's real FraudDetectionService if
 * you want a more realistic version.
 */
@Component
public class AccountDataSource {

    private record Account(String ownerName, double balance, String accountType) {}

    private static final Map<String, Account> ACCOUNTS = Map.of(
            "SAV-1001", new Account("Alice Johnson", 15000.75, "Regular"),
            "SAV-1002", new Account("Bob Smith", 250000.00, "Premium"),
            "SAV-1003", new Account("Charlie Lee", 500.25, "Regular")
    );

    private static final Map<String, List<String>> TRANSACTIONS = Map.of(
            "SAV-1001", List.of(
                    "2026-07-01: Deposit +$2,000.00",
                    "2026-07-10: Withdrawal -$500.00",
                    "2026-07-20: Interest credited +$45.20"
            ),
            "SAV-1002", List.of(
                    "2026-07-05: Deposit +$50,000.00",
                    "2026-07-12: Withdrawal -$12,500.00",
                    "2026-07-15: Withdrawal -$11,000.00",
                    "2026-07-18: Deposit +$18,000.00"
            ),
            "SAV-1003", List.of(
                    "2026-07-02: Deposit +$100.00"
            )
    );

    public boolean accountExists(String accountId) {
        return ACCOUNTS.containsKey(accountId);
    }

    public String getBalance(String accountId) {
        Account a = ACCOUNTS.get(accountId);
        if (a == null) return "No account found with ID " + accountId;
        return String.format("Account %s (%s, %s) balance: $%.2f", accountId, a.ownerName(), a.accountType(), a.balance());
    }

    public String getTransactionHistory(String accountId) {
        List<String> txns = TRANSACTIONS.get(accountId);
        if (txns == null || txns.isEmpty()) return "No transaction history for " + accountId;
        return "Transactions for " + accountId + ":\n" + String.join("\n", txns);
    }

    /**
     * Simplified heuristic, not a trained model (see class Javadoc): flags
     * risk if any single transaction exceeds $10,000, or if there are more
     * than 3 transactions in the visible history (unusually high activity
     * for this simulated dataset).
     */
    public String checkSimpleRisk(String accountId) {
        List<String> txns = TRANSACTIONS.getOrDefault(accountId, List.of());
        boolean hasLargeTransaction = txns.stream().anyMatch(t -> t.contains("$50,000")
                || t.contains("$12,500") || t.contains("$11,000") || t.contains("$18,000"));
        boolean highVelocity = txns.size() > 3;

        if (hasLargeTransaction || highVelocity) {
            return "Simplified risk check for " + accountId + ": ELEVATED -- " +
                    (hasLargeTransaction ? "at least one large transaction present" : "") +
                    (hasLargeTransaction && highVelocity ? "; " : "") +
                    (highVelocity ? "higher-than-typical transaction count" : "");
        }
        return "Simplified risk check for " + accountId + ": normal, nothing unusual detected";
    }
}
