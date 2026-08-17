package com.example.savings.nodes;

import com.example.savings.state.WithdrawalState;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * First node in the graph: decides whether this withdrawal amount clears
 * the auto-approval threshold, or needs a human to sign off. Plain Java —
 * no LLM call needed for this decision, since it's a simple numeric
 * comparison against a configured policy value.
 */
@Component
public class CheckAmountNode implements NodeAction<WithdrawalState> {

    @Value("${approval.withdrawal-threshold}")
    private double threshold;

    @Override
    public Map<String, Object> apply(WithdrawalState state) {
        boolean needsApproval = state.amount() > threshold;
        return Map.of(WithdrawalState.NEEDS_APPROVAL_KEY, needsApproval);
    }
}
