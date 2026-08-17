package com.example.savings.state;

import org.bsc.langgraph4j.state.AgentState;
import org.bsc.langgraph4j.state.Channel;
import org.bsc.langgraph4j.state.Channels;

import java.util.Map;

/**
 * Shared state for the withdrawal-approval graph. Compare to Step 6's
 * SavingsState — same idea (a typed object nodes read from and write into),
 * with fields specific to this workflow: the request itself, whether it
 * needs approval, the human's decision once made, and the final result.
 */
public class WithdrawalState extends AgentState {

    public static final String ACCOUNT_ID_KEY = "accountId";
    public static final String AMOUNT_KEY = "amount";
    public static final String THREAD_ID_KEY = "threadId";
    public static final String NEEDS_APPROVAL_KEY = "needsApproval";
    public static final String DECISION_KEY = "decision";
    public static final String RESULT_MESSAGE_KEY = "resultMessage";

    public static final Map<String, Channel<?>> SCHEMA = Map.of(
            ACCOUNT_ID_KEY, Channels.base(() -> ""),
            AMOUNT_KEY, Channels.base(() -> 0.0),
            THREAD_ID_KEY, Channels.base(() -> ""),
            NEEDS_APPROVAL_KEY, Channels.base(() -> false),
            DECISION_KEY, Channels.base(() -> ""),
            RESULT_MESSAGE_KEY, Channels.base(() -> "")   // was: () -> (String) null
    );

    public WithdrawalState(Map<String, Object> initData) {
        super(initData);
    }

    public String accountId() {
        return this.<String>value(ACCOUNT_ID_KEY).orElse("");
    }

    public double amount() {
        return this.<Double>value(AMOUNT_KEY).orElse(0.0);
    }

    public String threadId() {
        return this.<String>value(THREAD_ID_KEY).orElse("");
    }

    public boolean needsApproval() {
        return this.<Boolean>value(NEEDS_APPROVAL_KEY).orElse(false);
    }

    public String decision() {
        return this.<String>value(DECISION_KEY).orElse("");
    }

    public String resultMessage() {
        String msg = this.<String>value(RESULT_MESSAGE_KEY).orElse("");
        return msg.isEmpty() ? null : msg;
    }
}
