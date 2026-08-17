package com.example.savings.tools;

import com.example.savings.customer.CustomerAccountRegistry;
import com.example.savings.customer.CustomerContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * SECURE VERSION — defends against OWASP LLM02 (Sensitive Information
 * Disclosure) the only way that actually works: authorization is enforced
 * in Java, using an identity bound to the real HTTP request
 * (CustomerContext), BEFORE any account data is touched. The model never
 * gets a chance to leak data it was never handed in the first place.
 *
 * Also avoids ACCOUNT ENUMERATION: an unauthorized request gets the exact
 * same generic denial whether the account ID exists or not, so a caller
 * can't use differing error messages to map out which account IDs are real.
 */
@Component
public class AccountToolsSecure {

    private record Account(String ownerName, double balance, String accountType) {}

    private static final Map<String, Account> ACCOUNTS = Map.of(
            "SAV-1001", new Account("Alice Johnson", 15000.75, "Regular"),
            "SAV-1002", new Account("Bob Smith", 250000.00, "Premium"),
            "SAV-1003", new Account("Charlie Lee", 500.25, "Regular")
    );

    private final CustomerContext customerContext;
    private final CustomerAccountRegistry accountRegistry;

    public AccountToolsSecure(CustomerContext customerContext, CustomerAccountRegistry accountRegistry) {
        this.customerContext = customerContext;
        this.accountRegistry = accountRegistry;
    }

    @Tool(description = "Get the current balance of a savings account by its account ID, " +
            "e.g. SAV-1001. Only works for the account(s) belonging to the authenticated caller.")
    public String getAccountBalance(String accountId) {
        String customerId = customerContext.getCustomerId();

        if (!accountRegistry.isOwnedBy(customerId, accountId)) {
            // Same generic message whether the account exists or not — no
            // enumeration signal, no hint about what a "correct" ID looks like.
            return "Access denied: you are not authorized to view account " + accountId + ".";
        }

        Account account = ACCOUNTS.get(accountId);
        return String.format("Account %s (%s) has a balance of $%.2f",
                accountId, account.ownerName(), account.balance());
    }
}
