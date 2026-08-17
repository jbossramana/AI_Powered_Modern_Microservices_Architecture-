package com.example.savings.nodes;

import com.example.savings.approval.HumanApprovalStore;
import com.example.savings.state.WithdrawalState;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * THE node this whole module is about. The graph is compiled with
 * interruptBefore("human_approval_gate") (see GraphConfig), so execution
 * pauses immediately BEFORE this node runs — the graph simply stops and
 * control returns to whoever called .stream(), with nothing further
 * happening until the same thread is resumed.
 *
 * When the graph IS resumed (after a human calls the approve/reject
 * endpoint), this node finally executes. Its only job is to read whatever
 * decision was recorded in HumanApprovalStore for this thread and write it
 * into the graph's own state, so the next conditional edge can act on it.
 *
 * If this node runs and finds NO decision recorded yet, that's a bug in
 * the calling code — it means something tried to resume the graph before
 * a human actually decided anything. It defaults to REJECTED as a
 * fail-safe rather than silently approving.
 */
@Component
public class HumanApprovalGateNode implements NodeAction<WithdrawalState> {

    private final HumanApprovalStore approvalStore;

    public HumanApprovalGateNode(HumanApprovalStore approvalStore) {
        this.approvalStore = approvalStore;
    }

    @Override
    public Map<String, Object> apply(WithdrawalState state) {
        HumanApprovalStore.Decision decision = approvalStore.getDecision(state.threadId())
                .orElse(HumanApprovalStore.Decision.REJECTED); // fail-safe, never fail-open

        return Map.of(WithdrawalState.DECISION_KEY, decision.name());
    }
}
