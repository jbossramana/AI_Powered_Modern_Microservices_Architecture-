package com.example.savings.usecase.port;

import com.example.savings.domain.ActionDecision;

/**
 * A PORT — an interface the use case depends on, but does not implement.
 * This is Dependency Inversion in action: the use case defines WHAT it
 * needs ("decide the next action given this context"), and an outer layer
 * decides HOW — today that's SpringAiReasoningAdapter, calling an LLM, but
 * the use case has no idea that's what's on the other side of this
 * interface. It could just as easily be a hand-written rules engine, or a
 * hardcoded test double, without a single line of InvestigateAccountUseCase
 * changing.
 */
public interface ReasoningPort {
    ActionDecision decideNextAction(String question, String accountId, String gatheredFactsSoFar);
}
