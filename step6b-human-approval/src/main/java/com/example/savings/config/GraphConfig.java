package com.example.savings.config;

import com.example.savings.nodes.CheckAmountNode;
import com.example.savings.nodes.HumanApprovalGateNode;
import com.example.savings.nodes.ProcessWithdrawalNode;
import com.example.savings.nodes.RejectWithdrawalNode;
import com.example.savings.state.WithdrawalState;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.CompileConfig;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.checkpoint.MemorySaver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

/**
 * THE NEW CONCEPT IN THIS MODULE: a graph that can PAUSE mid-execution and
 * wait — potentially a long time — for a human, using LangGraph4j's
 * checkpointing + interruptBefore support.
 *
 * Graph shape:
 *
 *            START
 *              |
 *              v
 *        "check_amount"
 *              |
 *        needsApproval? ----------------------+
 *              |                               |
 *             no                              yes
 *              |                               |
 *              v                               v
 *      "process_withdrawal"        "human_approval_gate"  <-- graph PAUSES
 *              |                    (interruptBefore)           here
 *              |                               |
 *              |                     decision == APPROVED?
 *              |                       /              \
 *              |                     yes               no
 *              |                      |                 |
 *              |                      v                 v
 *              |          "process_withdrawal"   "reject_withdrawal"
 *              |                      |                 |
 *              +----------------------+-----------------+
 *                                     |
 *                                     v
 *                                    END
 *
 * NOTE ON API STABILITY: as with Step 6, LangGraph4j is a smaller, faster-
 * moving library than Spring AI. The checkpointing/interrupt API here
 * (CompileConfig.interruptBefore, MemorySaver's exact package, RunnableConfig,
 * GraphInput.resume()) is grounded in LangGraph4j's own published
 * documentation and how-to guides as of when this was written — but if any
 * of these don't compile against your exact langgraph4j-core version, check
 * https://langgraph4j.github.io/langgraph4j/how-tos/time-travel/ (the
 * official human-in-the-loop / breakpoints guide) for the current shape.
 */
@Configuration
public class GraphConfig {

    @Bean
    public MemorySaver checkpointSaver() {
        // In-memory only -- a real production system would use one of
        // LangGraph4j's persistent savers (Postgres/MySQL/Redis-backed)
        // instead, since a process restart while a withdrawal is pending
        // approval would otherwise lose it. Flagged here, not hidden.
        return new MemorySaver();
    }

    @Bean
    public CompiledGraph<WithdrawalState> withdrawalGraph(
            CheckAmountNode checkAmountNode,
            HumanApprovalGateNode humanApprovalGateNode,
            ProcessWithdrawalNode processWithdrawalNode,
            RejectWithdrawalNode rejectWithdrawalNode,
            MemorySaver checkpointSaver) throws GraphStateException {

        StateGraph<WithdrawalState> graph = new StateGraph<>(WithdrawalState.SCHEMA, WithdrawalState::new)
                .addNode("check_amount", node_async(checkAmountNode))
                .addNode("human_approval_gate", node_async(humanApprovalGateNode))
                .addNode("process_withdrawal", node_async(processWithdrawalNode))
                .addNode("reject_withdrawal", node_async(rejectWithdrawalNode))

                .addEdge(START, "check_amount")

                .addConditionalEdges(
                        "check_amount",
                        edge_async(state -> state.needsApproval() ? "APPROVAL_NEEDED" : "AUTO_APPROVED"),
                        Map.of(
                                "APPROVAL_NEEDED", "human_approval_gate",
                                "AUTO_APPROVED", "process_withdrawal"
                        ))

                .addConditionalEdges(
                        "human_approval_gate",
                        edge_async(state -> state.decision()),
                        Map.of(
                                "APPROVED", "process_withdrawal",
                                "REJECTED", "reject_withdrawal"
                        ))

                .addEdge("process_withdrawal", END)
                .addEdge("reject_withdrawal", END);

        CompileConfig compileConfig = CompileConfig.builder()
                .checkpointSaver(checkpointSaver)
                .interruptBefore("human_approval_gate")
                .build();

        return graph.compile(compileConfig);
    }
}
