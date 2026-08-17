package com.example.savings.framework.orchestration;

import java.util.List;

/**
 * A "driver" runs InvestigateAccountUseCase to completion, one step at a
 * time, however it chooses to implement that looping. This interface lives
 * in the framework layer (not a Clean-Architecture-mandated port the use
 * case depends on -- the use case doesn't know drivers exist at all) purely
 * to let the web controller depend on "a driver" abstractly and pick
 * between two concrete, interchangeable implementations below.
 */
public interface InvestigationDriver {

    record Result(String finalAnswer, int stepsTaken, List<String> actionsTaken) {}

    Result run(String question, String accountId);
}
