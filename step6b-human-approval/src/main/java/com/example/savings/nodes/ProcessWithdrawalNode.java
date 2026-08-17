package com.example.savings.nodes;

import com.example.savings.approval.AccountBalanceStore;
import com.example.savings.state.WithdrawalState;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Reached either directly (amount was under the threshold, no approval
 * needed) or after a human approved. Actually mutates the account balance
 * — the one node in this whole series that writes, not just reads.
 */
@Component
public class ProcessWithdrawalNode implements NodeAction<WithdrawalState> {

    private final AccountBalanceStore balanceStore;

    public ProcessWithdrawalNode(AccountBalanceStore balanceStore) {
        this.balanceStore = balanceStore;
    }

    @Override
    public Map<String, Object> apply(WithdrawalState state) {
        String accountId = state.accountId();
        double amount = state.amount();

        if (!balanceStore.accountExists(accountId)) {
            return Map.of(WithdrawalState.RESULT_MESSAGE_KEY,
                    "Withdrawal failed: no account found with ID " + accountId + ".");
        }
        if (!balanceStore.hasSufficientFunds(accountId, amount)) {
            return Map.of(WithdrawalState.RESULT_MESSAGE_KEY,
                    "Withdrawal failed: insufficient funds in account " + accountId + ".");
        }

        double newBalance = balanceStore.withdraw(accountId, amount);
        String message = String.format(
                "Withdrawal of $%.2f from %s processed successfully. New balance: $%.2f",
                amount, accountId, newBalance);

        return Map.of(WithdrawalState.RESULT_MESSAGE_KEY, message);
    }
}
