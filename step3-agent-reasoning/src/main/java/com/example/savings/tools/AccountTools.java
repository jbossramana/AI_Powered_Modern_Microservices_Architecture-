package com.example.savings.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Same simulated account data as Step 2, PLUS a second capability
 * (transaction history) — having two distinct tools makes the agent's
 * "which tool fits this question" decision meaningful, rather than a
 * trivial single-tool-or-nothing choice.
 */
@Component
public class AccountTools {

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
                    "2026-07-15: Withdrawal -$10,000.00"
            ),
            "SAV-1003", List.of(
                    "2026-07-02: Deposit +$100.00"
            )
    );

    @Tool(description = "Get the current balance of a savings account by its account ID, " +
            "e.g. SAV-1001.")
    public String getAccountBalance(String accountId) {
        Account account = ACCOUNTS.get(accountId);
        if (account == null) {
            return "No account found with ID " + accountId;
        }
        return String.format("Account %s (%s) has a balance of $%.2f",
                accountId, account.ownerName(), account.balance());
    }

    @Tool(description = "Get the account type (e.g. Regular or Premium) of a savings account " +
            "by its account ID, e.g. SAV-1001.")
    public String getAccountType(String accountId) {
        Account account = ACCOUNTS.get(accountId);
        if (account == null) {
            return "No account found with ID " + accountId;
        }
        return "Account " + accountId + " is a " + account.accountType() + " savings account.";
    }

    @Tool(description = "Get the recent transaction history for a savings account by its " +
            "account ID, e.g. SAV-1001.")
    public String getTransactionHistory(String accountId) {
        List<String> transactions = TRANSACTIONS.get(accountId);
        if (transactions == null || transactions.isEmpty()) {
            return "No transaction history found for account " + accountId;
        }
        return "Recent transactions for " + accountId + ":\n" + String.join("\n", transactions);
    }
}
