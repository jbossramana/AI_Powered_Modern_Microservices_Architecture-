package com.example.savings.adapter.out.persistence;

import com.example.savings.usecase.port.AccountDataPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * INTERFACE ADAPTER (a "gateway" in Clean Architecture terms) — implements
 * the AccountDataPort the use case depends on. Same simulated data as Step
 * 6c's AccountDataSource, just now explicitly typed as a port
 * implementation rather than a plain standalone class the graph nodes
 * happened to call directly.
 *
 * @Component here is fine — interface adapters are exactly the layer
 * Clean Architecture expects to know about frameworks (see this project's
 * README for the honest discussion of where the "purity" boundary
 * actually needs to sit).
 */
@Component
public class SimulatedAccountDataAdapter implements AccountDataPort {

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

    @Override
    public boolean exists(String accountId) {
        return ACCOUNTS.containsKey(accountId);
    }

    @Override
    public String getBalance(String accountId) {
        Account a = ACCOUNTS.get(accountId);
        if (a == null) return "No account found with ID " + accountId;
        return String.format("Account %s (%s, %s) balance: $%.2f", accountId, a.ownerName(), a.accountType(), a.balance());
    }

    @Override
    public String getTransactionHistory(String accountId) {
        List<String> txns = TRANSACTIONS.get(accountId);
        if (txns == null || txns.isEmpty()) return "No transaction history for " + accountId;
        return "Transactions for " + accountId + ":\n" + String.join("\n", txns);
    }
}
