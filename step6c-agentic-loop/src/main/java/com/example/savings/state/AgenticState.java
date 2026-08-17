package com.example.savings.state;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.util.Map;

/**
 * Shared state for the agentic loop. Compare to Step 6's SavingsState (one
 * decision, done) — this one carries state ACROSS multiple trips through
 * the same node, since the agent may reason, act, reason, act several
 * times before finishing.
 */
public class AgenticState extends AgentState {

    public static final String QUESTION_KEY = "question";
    public static final String ACCOUNT_ID_KEY = "accountId";
    public static final String GATHERED_FACTS_KEY = "gatheredFacts";
    public static final String NEXT_ACTION_KEY = "nextAction";
    public static final String ITERATION_COUNT_KEY = "iterationCount";
    public static final String FINAL_ANSWER_KEY = "finalAnswer";

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            QUESTION_KEY, Channels.base(() -> ""),
            ACCOUNT_ID_KEY, Channels.base(() -> ""),
            GATHERED_FACTS_KEY, Channels.base(() -> ""),
            NEXT_ACTION_KEY, Channels.base(() -> ""),
            ITERATION_COUNT_KEY, Channels.base(() -> 0),
            FINAL_ANSWER_KEY, Channels.base(() -> "")
    );

    public AgenticState(Map<String, Object> initData) {
        super(initData);
    }

    public String question() {
        return this.<String>value(QUESTION_KEY).orElse("");
    }

    public String accountId() {
        return this.<String>value(ACCOUNT_ID_KEY).orElse("");
    }

    public String gatheredFacts() {
        return this.<String>value(GATHERED_FACTS_KEY).orElse("");
    }

    public String nextAction() {
        return this.<String>value(NEXT_ACTION_KEY).orElse("");
    }

    public int iterationCount() {
        return this.<Integer>value(ITERATION_COUNT_KEY).orElse(0);
    }

    public String finalAnswer() {
        String answer = this.<String>value(FINAL_ANSWER_KEY).orElse("");
        return answer.isEmpty() ? null : answer;
    }
}
