package com.example.savings.approval;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where a human's decision lands after the REST caller approves or rejects
 * a paused withdrawal. Keyed by threadId — the same identifier used to
 * pause and later resume the graph (see WithdrawalGraphService).
 *
 * DESIGN NOTE: LangGraph4j's checkpointer (MemorySaver, configured in
 * GraphConfig) is what actually preserves the GRAPH's state and execution
 * position across the pause. This store is deliberately separate from
 * that — it exists purely so the human_approval_gate node, once resumed,
 * has somewhere to read the decision FROM. Keeping "the human's answer"
 * and "the graph's frozen state" as two distinct concerns makes each
 * easier to reason about on its own.
 */
@Component
public class HumanApprovalStore {

    public enum Decision { APPROVED, REJECTED }

    private final Map<String, Decision> decisions = new ConcurrentHashMap<>();

    public void recordDecision(String threadId, Decision decision) {
        decisions.put(threadId, decision);
    }

    public Optional<Decision> getDecision(String threadId) {
        return Optional.ofNullable(decisions.get(threadId));
    }
}
