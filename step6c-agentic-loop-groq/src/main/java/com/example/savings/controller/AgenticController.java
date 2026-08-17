package com.example.savings.controller;

import com.example.savings.state.AgenticState;
import com.example.savings.tools.AccountDataSource;
import org.bsc.langgraph4j.CompiledGraph;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/savings")
public class AgenticController {

    private final CompiledGraph<AgenticState> agenticGraph;
    private final AccountDataSource dataSource;

    public AgenticController(CompiledGraph<AgenticState> agenticGraph, AccountDataSource dataSource) {
        this.agenticGraph = agenticGraph;
        this.dataSource = dataSource;
    }

    public record AgenticResponse(String question, String accountId, String finalAnswer,
                                    int stepsTaken, List<String> actionsTaken) {}

    /**
     * curl "http://localhost:8080/savings/investigate?accountId=SAV-1002&question=Give+me+a+full+picture+of+this+account+-+balance%2C+recent+activity%2C+and+whether+anything+looks+risky"
     * curl "http://localhost:8080/savings/investigate?accountId=SAV-1001&question=What+is+the+balance%3F"
     */
    @GetMapping("/investigate")
    public AgenticResponse investigate(@RequestParam String accountId, @RequestParam String question) {
        if (!dataSource.accountExists(accountId)) {
            return new AgenticResponse(question, accountId,
                    "No account found with ID " + accountId, 0, List.of());
        }

        Map<String, Object> inputs = Map.of(
                AgenticState.QUESTION_KEY, question,
                AgenticState.ACCOUNT_ID_KEY, accountId
        );

        List<String> actionsTaken = new ArrayList<>();
        AgenticState finalState = null;
        int lastSeenIteration = -1;

        // Streaming through every step (rather than a single .invoke()) is
        // what lets us observe and log each action the agent chose, in
        // order -- exactly the per-step visibility this module is about.
        // Tracked via the iteration counter (confirmed, stable state field)
        // rather than asking the stream output which NODE produced it --
        // the exact accessor for that varies enough across langgraph4j-core
        // versions that this is the more robust way to reconstruct the
        // sequence of actions taken.
        for (var output : agenticGraph.stream(inputs)) {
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

        return new AgenticResponse(question, accountId, finalAnswer, steps, actionsTaken);
    }
}
