package com.example.savings.nodes;

import com.example.savings.state.AgenticState;
import com.example.savings.tools.AccountDataSource;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Executes whatever ONE action AgentReasonNode picked, and appends the
 * result onto gatheredFacts. Deliberately plain, deterministic Java — no
 * LLM call in this node at all. This is also where you'd inject validation,
 * transformation, or logging BETWEEN every tool call if you needed to;
 * that kind of mid-loop interception is awkward to bolt onto Spring AI's
 * built-in tool-calling loop but trivial here, since this is just a graph
 * node like any other.
 */
@Component
public class ExecuteActionNode implements NodeAction<AgenticState> {

    private final AccountDataSource dataSource;

    public ExecuteActionNode(AccountDataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Map<String, Object> apply(AgenticState state) {
        String accountId = state.accountId();
        String result = switch (state.nextAction()) {
            case "GET_BALANCE" -> dataSource.getBalance(accountId);
            case "GET_HISTORY" -> dataSource.getTransactionHistory(accountId);
            case "CHECK_RISK" -> dataSource.checkSimpleRisk(accountId);
            default -> "Unknown action requested: " + state.nextAction();
        };

        String updatedFacts = state.gatheredFacts() + "\n- " + result;
        return Map.of(AgenticState.GATHERED_FACTS_KEY, updatedFacts.trim());
    }
}
