package com.example.savings.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Simulated savings-account data — no real database, just deterministic
 * in-memory lookups. This is what lets the model answer account-specific
 * questions it could never know from training data alone (a real balance,
 * a real account type), by calling these methods instead of guessing.
 */
@Component
public class AccountTools {

    private record Account(String ownerName, double balance, String accountType) {}

    private static final Map<String, Account> ACCOUNTS = Map.of(
            "SAV-1001", new Account("Alice Johnson", 15000.75, "Regular"),
            "SAV-1002", new Account("Bob Smith", 250000.00, "Premium"),
            "SAV-1003", new Account("Charlie Lee", 500.25, "Regular")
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
}
