package com.example.savings.state;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.util.Map;

/**
 * The graph's shared state — this is what flows between nodes and what each
 * node reads from / writes back into. Compare this to Steps 3-5's AgentService:
 * there, "state" was just local Java variables inside one method (route,
 * question, answer). Here, state is an explicit, typed object that the graph
 * engine passes to every node and merges each node's returned updates into.
 *
 * Channels.base(() -> "") means: this key holds a String, defaulting to ""
 * if not yet set, and each node's update simply OVERWRITES the previous
 * value (as opposed to Channels.appender(), which accumulates a list).
 */
public class SavingsState extends AgentState {

    public static final String QUESTION_KEY = "question";
    public static final String ROUTE_KEY = "route";
    public static final String ANSWER_KEY = "answer";

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            QUESTION_KEY, Channels.base(() -> ""),
            ROUTE_KEY, Channels.base(() -> ""),
            ANSWER_KEY, Channels.base(() -> "")
    );

    public SavingsState(Map<String, Object> initData) {
        super(initData);
    }

    public String question() {
        return this.<String>value(QUESTION_KEY).orElse("");
    }

    public String route() {
        return this.<String>value(ROUTE_KEY).orElse("DIRECT");
    }

    public String answer() {
        return this.<String>value(ANSWER_KEY).orElse("");
    }
}
