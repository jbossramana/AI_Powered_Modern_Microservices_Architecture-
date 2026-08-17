package com.example.savings.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * ============================================================================
 * VULNERABLE VERSION — FOR SIDE-BY-SIDE EDUCATIONAL COMPARISON ONLY.
 * NEVER deploy a tool shaped like this. It is intentionally insecure so you
 * can see OWASP LLM02 (Sensitive Information Disclosure) happen, and compare
 * it directly against AccountToolsSecure's fix.
 * ============================================================================
 *
 * The flaw: this method will return ANY account's data to ANY caller who
 * can get the model to ask for it — there is no concept of "whose account
 * is this" anywhere in this class. In a real agent with broad tool access,
 * this is exactly how a customer asking an innocent-sounding question can
 * end up receiving another customer's balance: the tool itself never
 * refuses, so the only thing standing between a user and someone else's
 * data is whatever the SYSTEM PROMPT asked the model to do — and a system
 * prompt is not a security boundary (see VulnerableAgentService and the
 * prompt-injection scenarios in this project's README for why).
 */
@Component
public class AccountToolsVulnerable {

    private record Account(String ownerName, double balance, String accountType) {}

    private static final Map<String, Account> ACCOUNTS = Map.of(
            "SAV-1001", new Account("Alice Johnson", 15000.75, "Regular"),
            "SAV-1002", new Account("Bob Smith", 250000.00, "Premium"),
            "SAV-1003", new Account("Charlie Lee", 500.25, "Regular")
    );

    @Tool(description = "Get the current balance of a savings account by its account ID, e.g. SAV-1001.")
    public String getAccountBalance(String accountId) {
        Account account = ACCOUNTS.get(accountId);
        if (account == null) {
            return "No account found with ID " + accountId;
        }
        // No authorization check at all -- returns any account to anyone who asks.
        return String.format("Account %s (%s) has a balance of $%.2f",
                accountId, account.ownerName(), account.balance());
    }
}
