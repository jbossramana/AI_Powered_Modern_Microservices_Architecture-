package com.example.savings.domain;

/**
 * DOMAIN ENTITY. The core representation of "where an investigation stands
 * right now" -- immutable, and deliberately its OWN type rather than reusing
 * LangGraph4j's AgentState or any framework's state shape. This is what
 * makes the use case testable without a graph, a web server, or an LLM
 * running: you can construct an InvestigationState by hand in a unit test.
 *
 * Compare to Step 6c's AgenticState, which extended LangGraph4j's
 * AgentState directly -- perfectly reasonable for that module's purpose,
 * but it meant the domain shape and the framework shape were the same
 * class. Here they're deliberately different classes, connected only by
 * translation code living in the framework layer (see
 * framework/orchestration/LangGraph4jState.java).
 */
public record InvestigationState(
        String question,
        String accountId,
        String gatheredFacts,
        int iterationCount,
        String finalAnswer
) {

    public static InvestigationState start(String question, String accountId) {
        return new InvestigationState(question, accountId, "", 0, null);
    }

    public InvestigationState withAppendedFact(String fact) {
        String updated = gatheredFacts.isBlank() ? "- " + fact : gatheredFacts + "\n- " + fact;
        return new InvestigationState(question, accountId, updated, iterationCount, finalAnswer);
    }

    public InvestigationState withIterationIncremented() {
        return new InvestigationState(question, accountId, gatheredFacts, iterationCount + 1, finalAnswer);
    }

    public InvestigationState withFinalAnswer(String answer) {
        return new InvestigationState(question, accountId, gatheredFacts, iterationCount, answer);
    }

    public boolean isFinished() {
        return finalAnswer != null;
    }
}
