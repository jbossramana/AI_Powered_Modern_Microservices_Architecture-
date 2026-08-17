package com.example.savings.framework.orchestration;

import com.example.savings.domain.ActionDecision;
import com.example.savings.domain.InvestigationState;
import com.example.savings.usecase.InvestigateAccountUseCase;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * THE PROOF that InvestigateAccountUseCase doesn't need LangGraph4j at all.
 * This is the entire alternative "orchestration engine": a five-line while
 * loop. No graph, no nodes, no edges, no compiled StateGraph, not even a
 * checkpointer. It calls the EXACT SAME use case as LangGraph4jDriver and
 * produces equivalent results, because the use case's business logic never
 * changed -- only how it's driven did.
 *
 * Compare the two drivers directly: this one is dramatically simpler for
 * this particular loop shape. That's an honest, useful data point for
 * deciding whether LangGraph4j is earning its complexity for YOUR use
 * case, not just an abstract argument.
 */
@Component
public class PlainLoopDriver implements InvestigationDriver {

    private final InvestigateAccountUseCase useCase;

    public PlainLoopDriver(InvestigateAccountUseCase useCase) {
        this.useCase = useCase;
    }

    @Override
    public Result run(String question, String accountId) {
        InvestigationState state = InvestigationState.start(question, accountId);
        List<String> actionsTaken = new ArrayList<>();

        while (!state.isFinished()) {
            ActionDecision decision = useCase.decideNextStep(state);
            actionsTaken.add(decision.action().name());
            state = useCase.performAction(state, decision);
        }

        return new Result(state.finalAnswer(), state.iterationCount(), actionsTaken);
    }
}
