package com.example.savings.config;

import com.example.savings.nodes.AgentReasonNode;
import com.example.savings.nodes.ExecuteActionNode;
import com.example.savings.state.AgenticState;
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
 * THE actual agentic loop:
 *
 *      START
 *        |
 *        v
 *  +-->"agent_reason"----+
 *  |         |            |
 *  |    nextAction?       |
 *  |         |            |
 *  |    FINISH ---------> END
 *  |         |
 *  |    (a tool action)
 *  |         |
 *  |         v
 *  +--"execute_action"
 *
 * Compare this shape to Step 6's graph: that one was a straight line with a
 * single branch (router -> one of three leaves -> END). This one has an
 * actual CYCLE — "execute_action" routes back to "agent_reason", and the
 * graph can pass through that cycle multiple times before ever reaching
 * END. That cycle is the entire structural difference between "routing"
 * and "an agentic loop," and it's also exactly the shape a plain Java
 * if/switch handles awkwardly (you'd be hand-rolling a while loop with
 * manually threaded state) but a graph expresses naturally.
 *
 * NOTE ON API STABILITY: same LangGraph4j version-sensitivity caveat as
 * Steps 6 and 6b — check https://langgraph4j.github.io if anything here
 * doesn't compile against your exact langgraph4j-core version.
 */
@Configuration
public class GraphConfig {

    @Bean
    public CompiledGraph<AgenticState> agenticGraph(
            AgentReasonNode agentReasonNode,
            ExecuteActionNode executeActionNode) throws GraphStateException {

        StateGraph<AgenticState> graph = new StateGraph<>(AgenticState.SCHEMA, AgenticState::new)
                .addNode("agent_reason", node_async(agentReasonNode))
                .addNode("execute_action", node_async(executeActionNode))

                .addEdge(START, "agent_reason")

                .addConditionalEdges(
                        "agent_reason",
                        edge_async(state -> state.nextAction().equals("FINISH") ? "DONE" : "CONTINUE"),
                        Map.of(
                                "DONE", END,
                                "CONTINUE", "execute_action"
                        ))

                .addEdge("execute_action", "agent_reason"); // <-- the loop-back edge

        return graph.compile();
    }
}
