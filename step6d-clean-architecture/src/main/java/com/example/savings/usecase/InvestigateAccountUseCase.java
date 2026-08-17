package com.example.savings.usecase;

import com.example.savings.domain.ActionDecision;
import com.example.savings.domain.ActionType;
import com.example.savings.domain.InvestigationState;
import com.example.savings.usecase.port.AccountDataPort;
import com.example.savings.usecase.port.ReasoningPort;
import com.example.savings.usecase.port.RiskCheckPort;

/**
 * THE APPLICATION BUSINESS RULE at the heart of this module — and notice
 * the import list above: com.example.savings.domain.*, com.example.savings.
 * usecase.port.*, and nothing else. No org.springframework.*, no org.bsc.
 * langgraph4j.*, not even a javax/jakarta annotation. This class would
 * compile and its logic could be unit tested with hand-written fake ports,
 * with zero Spring context, zero Ollama running, zero LangGraph4j on the
 * classpath at all.
 *
 * This is the SAME decision policy Step 6c's AgentReasonNode and
 * ExecuteActionNode implemented — the iteration cap, the prompt-building
 * (delegated to ReasoningPort, but the DECISION to consult it and the
 * DECISION to enforce a cap first are business rules living here), and the
 * dispatch-by-action-type logic. What moved is WHERE that logic lives, not
 * what it does.
 */
public class InvestigateAccountUseCase {

    private final ReasoningPort reasoningPort;
    private final AccountDataPort accountDataPort;
    private final RiskCheckPort riskCheckPort;
    private final int maxIterations;

    public InvestigateAccountUseCase(ReasoningPort reasoningPort,
                                      AccountDataPort accountDataPort,
                                      RiskCheckPort riskCheckPort,
                                      int maxIterations) {
        this.reasoningPort = reasoningPort;
        this.accountDataPort = accountDataPort;
        this.riskCheckPort = riskCheckPort;
        this.maxIterations = maxIterations;
    }

    /**
     * Decides ONE next step. This is the business-rule equivalent of Step
     * 6c's "agent_reason" node — but framework-agnostic. Whoever is DRIVING
     * this use case (a LangGraph4j graph, a plain while loop, a test) calls
     * this once per iteration and acts on what it returns.
     */
    public ActionDecision decideNextStep(InvestigationState state) {
        // THE ITERATION CAP IS A BUSINESS RULE, not a framework detail --
        // "never let this investigation run more than N autonomous steps"
        // is a policy statement about the SYSTEM's behavior, and it belongs
        // here regardless of what ends up driving the loop.
        if (state.iterationCount() >= maxIterations) {
            return ActionDecision.finish(
                    "Reached the maximum of " + maxIterations + " investigation steps. " +
                            "Here is what was gathered before stopping:\n\n" + state.gatheredFacts());
        }

        return reasoningPort.decideNextAction(state.question(), state.accountId(), state.gatheredFacts());
    }

    /**
     * Performs ONE action and returns the updated state. The equivalent of
     * Step 6c's "execute_action" node — the dispatch-by-action-type switch
     * IS a business rule (it's the system's own definition of what each
     * action means), even though each branch delegates the actual work to
     * a port.
     */
    public InvestigationState performAction(InvestigationState state, ActionDecision decision) {
        if (decision.isFinished()) {
            return state.withFinalAnswer(decision.finalAnswer());
        }

        String accountId = state.accountId();
        String result = switch (decision.action()) {
            case GET_BALANCE -> accountDataPort.getBalance(accountId);
            case GET_HISTORY -> accountDataPort.getTransactionHistory(accountId);
            case CHECK_RISK -> riskCheckPort.checkRisk(accountId);
            case FINISH -> throw new IllegalStateException("FINISH should be handled above, not dispatched.");
        };

        return state.withAppendedFact(result).withIterationIncremented();
    }

    public boolean accountExists(String accountId) {
        return accountDataPort.exists(accountId);
    }
}
