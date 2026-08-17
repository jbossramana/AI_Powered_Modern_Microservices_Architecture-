package com.example.savings.framework.orchestration;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.util.Map;

/**
 * FRAMEWORK-LAYER state shape, deliberately separate from the domain's
 * InvestigationState (see that class's Javadoc for why). This class exists
 * purely because LangGraph4j needs an AgentState subclass to compile a
 * graph against — it has no meaning outside LangGraph4jDriver, and nothing
 * in domain/ or usecase/ ever references it.
 */
public class LangGraph4jState extends AgentState {

    public static final String QUESTION_KEY = "question";
    public static final String ACCOUNT_ID_KEY = "accountId";
    public static final String GATHERED_FACTS_KEY = "gatheredFacts";
    public static final String ITERATION_COUNT_KEY = "iterationCount";
    public static final String NEXT_ACTION_KEY = "nextAction";
    public static final String FINAL_ANSWER_KEY = "finalAnswer";

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            QUESTION_KEY, Channels.base(() -> ""),
            ACCOUNT_ID_KEY, Channels.base(() -> ""),
            GATHERED_FACTS_KEY, Channels.base(() -> ""),
            ITERATION_COUNT_KEY, Channels.base(() -> 0),
            NEXT_ACTION_KEY, Channels.base(() -> ""),
            FINAL_ANSWER_KEY, Channels.base(() -> "")
    );

    public LangGraph4jState(Map<String, Object> initData) {
        super(initData);
    }

    public String question() { return this.<String>value(QUESTION_KEY).orElse(""); }
    public String accountId() { return this.<String>value(ACCOUNT_ID_KEY).orElse(""); }
    public String gatheredFacts() { return this.<String>value(GATHERED_FACTS_KEY).orElse(""); }
    public int iterationCount() { return this.<Integer>value(ITERATION_COUNT_KEY).orElse(0); }
    public String nextAction() { return this.<String>value(NEXT_ACTION_KEY).orElse(""); }

    public String finalAnswer() {
        String answer = this.<String>value(FINAL_ANSWER_KEY).orElse("");
        return answer.isEmpty() ? null : answer;
    }
}
