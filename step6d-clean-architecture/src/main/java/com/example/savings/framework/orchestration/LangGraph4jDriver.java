package com.example.savings.framework.orchestration;

import com.example.savings.domain.ActionDecision;
import com.example.savings.domain.ActionType;
import com.example.savings.domain.InvestigationState;
import com.example.savings.usecase.InvestigateAccountUseCase;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;
import static org.bsc.langgraph4j.action.AsyncEdgeAction.edge_async;
import static org.bsc.langgraph4j.action.AsyncNodeAction.node_async;

/**
 * THE SAME agentic loop shape as Step 6c (reason -> act -> loop back), but
 * look at what's INSIDE each node this time: a translation to domain types,
 * ONE call into InvestigateAccountUseCase, and a translation back. No
 * prompt text, no iteration-cap number, no action-dispatch switch — all of
 * that lives in the use case now. This graph is pure plumbing; if you
 * deleted this entire class, the use case would still work perfectly via
 * PlainLoopDriver.
 *
 * NOTE ON API STABILITY: same LangGraph4j version-sensitivity caveat as
 * Steps 6, 6b, and 6c — check https://langgraph4j.github.io if anything
 * here doesn't compile against your exact langgraph4j-core version.
 */
@Component
public class LangGraph4jDriver implements InvestigationDriver {

    private final InvestigateAccountUseCase useCase;
    private final CompiledGraph<LangGraph4jState> graph;

    public LangGraph4jDriver(InvestigateAccountUseCase useCase) throws GraphStateException {
        this.useCase = useCase;
        this.graph = buildGraph();
    }

    private CompiledGraph<LangGraph4jState> buildGraph() throws GraphStateException {
        StateGraph<LangGraph4jState> stateGraph = new StateGraph<>(LangGraph4jState.SCHEMA, LangGraph4jState::new)
                .addNode("reason", node_async(this::reasonNode))
                .addNode("act", node_async(this::actNode))
                .addEdge(START, "reason")
                .addConditionalEdges(
                        "reason",
                        edge_async(state -> state.nextAction().equals("FINISH") ? "DONE" : "CONTINUE"),
                        Map.of("DONE", END, "CONTINUE", "act"))
                .addEdge("act", "reason");

        return stateGraph.compile();
    }

    /** Translates graph state -> domain call -> graph state. Nothing else. */
    private Map<String, Object> reasonNode(LangGraph4jState graphState) {
        InvestigationState domainState = toDomain(graphState);
        ActionDecision decision = useCase.decideNextStep(domainState);

        Map<String, Object> updates = new HashMap<>();
        updates.put(LangGraph4jState.NEXT_ACTION_KEY, decision.action().name());
        if (decision.isFinished()) {
            updates.put(LangGraph4jState.FINAL_ANSWER_KEY, decision.finalAnswer());
        }
        return updates;
    }

    /** Same translation pattern for the "act" half of the loop. */
    private Map<String, Object> actNode(LangGraph4jState graphState) {
        InvestigationState domainState = toDomain(graphState);
        ActionDecision decision = ActionDecision.investigate(ActionType.valueOf(graphState.nextAction()));
        InvestigationState updated = useCase.performAction(domainState, decision);

        return Map.of(
                LangGraph4jState.GATHERED_FACTS_KEY, updated.gatheredFacts(),
                LangGraph4jState.ITERATION_COUNT_KEY, updated.iterationCount()
        );
    }

    private InvestigationState toDomain(LangGraph4jState s) {
        return new InvestigationState(s.question(), s.accountId(), s.gatheredFacts(), s.iterationCount(), s.finalAnswer());
    }

    @Override
    public Result run(String question, String accountId) {
        Map<String, Object> inputs = Map.of(
                LangGraph4jState.QUESTION_KEY, question,
                LangGraph4jState.ACCOUNT_ID_KEY, accountId
        );

        List<String> actionsTaken = new ArrayList<>();
        LangGraph4jState finalState = null;
        int lastSeenIteration = -1;

        for (var output : graph.stream(inputs)) {
            finalState = output.state();
            int iteration = finalState.iterationCount();
            if (iteration > lastSeenIteration) {
                lastSeenIteration = iteration;
                if (!finalState.nextAction().isBlank()) {
                    actionsTaken.add(finalState.nextAction());
                }
            }
        }

        String finalAnswer = finalState != null ? finalState.finalAnswer() : null;
        int steps = finalState != null ? finalState.iterationCount() : 0;
        return new Result(finalAnswer, steps, actionsTaken);
    }
}
