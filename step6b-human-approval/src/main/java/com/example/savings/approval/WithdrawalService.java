package com.example.savings.approval;

import com.example.savings.state.WithdrawalState;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphInput;
import org.bsc.langgraph4j.RunnableConfig;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

/**
 * Drives the withdrawal graph: starts a new run, detects whether it paused
 * or completed, and resumes a previously-paused run once a human decides.
 *
 * HOW "DID IT PAUSE?" IS DETECTED: when interruptBefore stops the graph,
 * the stream simply ends without ever producing output from the
 * interrupted node (or anything after it) — so the last state we see is
 * whatever "check_amount" left behind, which never set resultMessage.
 * A null resultMessage after the stream ends is therefore a reliable
 * signal the graph paused rather than finished. If it HAD finished
 * (auto-approved, under the threshold), resultMessage would already be set
 * by ProcessWithdrawalNode.
 */
@Service
public class WithdrawalService {

    private final CompiledGraph<WithdrawalState> withdrawalGraph;
    private final HumanApprovalStore approvalStore;
    private final PendingApprovalRegistry pendingRegistry;

    public WithdrawalService(CompiledGraph<WithdrawalState> withdrawalGraph,
                              HumanApprovalStore approvalStore,
                              PendingApprovalRegistry pendingRegistry) {
        this.withdrawalGraph = withdrawalGraph;
        this.approvalStore = approvalStore;
        this.pendingRegistry = pendingRegistry;
    }

    public record WithdrawalOutcome(String threadId, String status, String message) {}

    public WithdrawalOutcome requestWithdrawal(String accountId, double amount) {
        String threadId = UUID.randomUUID().toString();
        RunnableConfig runnableConfig = RunnableConfig.builder().threadId(threadId).build();

        Map<String, Object> inputs = Map.of(
                WithdrawalState.ACCOUNT_ID_KEY, accountId,
                WithdrawalState.AMOUNT_KEY, amount,
                WithdrawalState.THREAD_ID_KEY, threadId
        );

        WithdrawalState finalState = runFromStart(inputs, runnableConfig);

        if (finalState.resultMessage() == null) {
            // Paused -- waiting on human_approval_gate.
            pendingRegistry.register(threadId, accountId, amount);
            return new WithdrawalOutcome(threadId, "PENDING_APPROVAL",
                    String.format("Withdrawal of $%.2f from %s exceeds the auto-approval threshold " +
                            "and requires human approval. Thread ID: %s", amount, accountId, threadId));
        }

        return new WithdrawalOutcome(threadId, "COMPLETED", finalState.resultMessage());
    }

    public WithdrawalOutcome recordDecisionAndResume(String threadId, HumanApprovalStore.Decision decision) {
        approvalStore.recordDecision(threadId, decision);
        pendingRegistry.remove(threadId);

        RunnableConfig runnableConfig = RunnableConfig.builder().threadId(threadId).build();

        // GraphInput.resume() re-enters the SAME thread's paused execution --
        // no fresh inputs are supplied, since the graph already has
        // everything it needs from before the pause (accountId, amount,
        // threadId) via the checkpointer.
        WithdrawalState finalState = runFromResume(runnableConfig);

        return new WithdrawalOutcome(threadId, "COMPLETED", finalState.resultMessage());
    }

    private WithdrawalState runFromStart(Map<String, Object> inputs, RunnableConfig runnableConfig) {
        WithdrawalState finalState = null;
        for (var output : withdrawalGraph.stream(inputs, runnableConfig)) {
            // NOTE: same accessor caveat as Step 6 -- if .state() doesn't
            // compile against your langgraph4j-core version, check what
            // NodeOutput/StateSnapshot type .stream() actually returns.
            finalState = output.state();
        }
        return finalState;
    }

    private WithdrawalState runFromResume(RunnableConfig runnableConfig) {
        WithdrawalState finalState = null;
        for (var output : withdrawalGraph.stream(GraphInput.resume(), runnableConfig)) {
            finalState = output.state();
        }
        return finalState;
    }
}
