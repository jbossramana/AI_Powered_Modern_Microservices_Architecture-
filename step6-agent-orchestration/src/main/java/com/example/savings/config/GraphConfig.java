package com.example.savings.config;

import com.example.savings.nodes.AccountToolNode;
import com.example.savings.nodes.DirectNode;
import com.example.savings.nodes.RagNode;
import com.example.savings.nodes.RouterNode;
import com.example.savings.state.SavingsState;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

/**
 * THIS is the new concept in Step 6: the exact same TOOL/RAG/DIRECT decision
 * from Steps 3-5's hand-written if/switch, now expressed as an explicit
 * GRAPH — nodes, edges, and a conditional branch, compiled once at startup.
 *
 * Graph shape:
 *
 *              START
 *                │
 *                ▼
 *             "router" ──────────────┬─────────────┬─────────────┐
 *                                    │              │             │
 *                              route=TOOL     route=RAG    route=DIRECT
 *                                    │              │             │
 *                                    ▼              ▼             ▼
 *                            "account_tool"     "rag"        "direct"
 *                                    │              │             │
 *                                    └──────────────┴─────────────┘
 *                                                   │
 *                                                   ▼
 *                                                  END
 *
 * NOTE ON API STABILITY: LangGraph4j is a smaller, faster-moving library
 * than Spring AI. If method names here (node_async, edge_async, addConditionalEdges,
 * Channels.base, etc.) don't match your exact langgraph4j-core version, check
 * https://langgraph4j.github.io for the current API — this is the one part
 * of the whole series most likely to need small adjustments per version.
 */
@Configuration
public class GraphConfig {

    @Bean
    public CompiledGraph<SavingsState> savingsGraph(
            RouterNode routerNode,
            AccountToolNode accountToolNode,
            RagNode ragNode,
            DirectNode directNode) throws GraphStateException {

        StateGraph<SavingsState> graph = new StateGraph<>(SavingsState.SCHEMA, SavingsState::new)
                .addNode("router", node_async(routerNode))
                .addNode("account_tool", node_async(accountToolNode))
                .addNode("rag", node_async(ragNode))
                .addNode("direct", node_async(directNode))
                .addEdge(START, "router")
                .addConditionalEdges(
                        "router",
                        edge_async(state -> state.route()),
                        Map.of(
                                "TOOL", "account_tool",
                                "RAG", "rag",
                                "DIRECT", "direct"
                        ))
                .addEdge("account_tool", END)
                .addEdge("rag", END)
                .addEdge("direct", END);

        return graph.compile();
    }
}
