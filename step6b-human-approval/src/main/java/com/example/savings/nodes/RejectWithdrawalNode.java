package com.example.savings.nodes;

import com.example.savings.state.WithdrawalState;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Reached when a human rejected the withdrawal. No balance change at all —
 * this node's only job is to produce a clear result message.
 */
@Component
public class RejectWithdrawalNode implements NodeAction<WithdrawalState> {

    @Override
    public Map<String, Object> apply(WithdrawalState state) {
        String message = String.format(
                "Withdrawal of $%.2f from %s was REJECTED by an approver. No funds were moved.",
                state.amount(), state.accountId());

        return Map.of(WithdrawalState.RESULT_MESSAGE_KEY, message);
    }
}
