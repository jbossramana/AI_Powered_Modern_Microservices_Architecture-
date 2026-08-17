package com.example.savings.tools;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
// If these two imports don't resolve on your exact Spring AI 2.0.x patch version,
// try org.springframework.ai.mcp.server.annotation.McpTool / McpToolParam instead —
// this package moved during Spring AI 2.0's MCP consolidation and different
// builds have shipped it under both paths.
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Same simulated account data as Step 3/4 — but now exposed via @McpTool
 * instead of @Tool. The difference: @Tool methods are only visible to a
 * ChatClient inside the SAME app; @McpTool methods are visible to ANY MCP
 * client that connects to this server, including the completely separate
 * step5-mcp-client project.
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

    @McpTool(
            name = "get_account_balance",
            description = "Get the current balance of a savings account by its account ID, e.g. SAV-1001."
    )
    public String getAccountBalance(
            @McpToolParam(description = "The account ID, e.g. SAV-1001", required = true) String accountId) {

        Account account = ACCOUNTS.get(accountId);
        if (account == null) {
            return "No account found with ID " + accountId;
        }
        return String.format("Account %s (%s) has a balance of $%.2f",
                accountId, account.ownerName(), account.balance());
    }

    @McpTool(
            name = "get_transaction_history",
            description = "Get the recent transaction history for a savings account by its account ID, e.g. SAV-1001."
    )
    public String getTransactionHistory(
            @McpToolParam(description = "The account ID, e.g. SAV-1001", required = true) String accountId) {

        List<String> transactions = TRANSACTIONS.get(accountId);
        if (transactions == null || transactions.isEmpty()) {
            return "No transaction history found for account " + accountId;
        }
        return "Recent transactions for " + accountId + ":\n" + String.join("\n", transactions);
    }
}
