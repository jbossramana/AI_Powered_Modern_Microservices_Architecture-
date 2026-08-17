package com.example.savings.nodes;

import com.example.savings.state.AgenticState;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * THE decision point of the agentic loop. Every time the graph reaches this
 * node, the model is shown the ORIGINAL question, everything gathered so
 * far (empty on the first pass), and exactly four choices — three
 * investigative actions plus FINISH. It picks ONE.
 *
 * This is deliberately NOT Spring AI's built-in .tools(...).call() —
 * that already loops internally and would do something similar in one
 * opaque call. Asking for one explicit action per graph node visit is what
 * makes each step inspectable (log every action the agent picks, in order)
 * and cappable (see the iteration check below) in a way a single black-box
 * tool-calling call doesn't give you without deeper, more fragile
 * configuration.
 */
@Component
public class AgentReasonNode implements NodeAction<AgenticState> {

    private static final Pattern ACTION_PATTERN = Pattern.compile("ACTION:\\s*(\\w+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ANSWER_PATTERN = Pattern.compile("ANSWER:\\s*(.*)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private final ChatClient chatClient;

    @Value("${agent.max-iterations}")
    private int maxIterations;

    public AgentReasonNode(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @Override
    public Map<String, Object> apply(AgenticState state) {
        int currentIteration = state.iterationCount();

        // HARD SAFETY CAP -- enforced here, in Java, not left to the model's
        // discretion. If the loop has run too many times, force a finish
        // with whatever's been gathered rather than looping forever.
        if (currentIteration >= maxIterations) {
            Map<String, Object> updates = new HashMap<>();
            updates.put(AgenticState.NEXT_ACTION_KEY, "FINISH");
            updates.put(AgenticState.FINAL_ANSWER_KEY,
                    "Reached the maximum of " + maxIterations + " investigation steps. " +
                            "Here is what was gathered before stopping:\n\n" + state.gatheredFacts());
            return updates;
        }

        String prompt = """
                You are investigating a savings account question by taking ONE action
                at a time. You have three tools available and a FINISH option.

                Original question: %s
                Account ID: %s

                Facts gathered so far (empty if this is your first step):
                %s

                Available actions:
                - GET_BALANCE: look up the account's current balance
                - GET_HISTORY: look up the account's recent transaction history
                - CHECK_RISK: run a simplified risk check on the account's activity
                - FINISH: you have enough information to answer the original question

                Pick exactly ONE action. Do not repeat an action whose result already
                appears in the facts gathered so far. Respond in EXACTLY this format,
                nothing else:

                ACTION: <GET_BALANCE, GET_HISTORY, CHECK_RISK, or FINISH>
                ANSWER: <only if ACTION is FINISH -- your complete final answer to the
                original question, using the gathered facts. Leave blank otherwise.>
                """.formatted(state.question(), state.accountId(), state.gatheredFacts());

        String response = chatClient.prompt().user(prompt).call().content();

        String action = "FINISH"; // fail-safe default: never loop forever on a parse failure
        String answer = "I was unable to determine a next step, so I'm stopping here. " +
                "Facts gathered:\n\n" + state.gatheredFacts();

        if (response != null) {
            Matcher actionMatcher = ACTION_PATTERN.matcher(response);
            if (actionMatcher.find()) {
                String parsed = actionMatcher.group(1).trim().toUpperCase();
                if (parsed.equals("GET_BALANCE") || parsed.equals("GET_HISTORY") || parsed.equals("CHECK_RISK")) {
                    action = parsed;
                }
            }
            if (action.equals("FINISH")) {
                Matcher answerMatcher = ANSWER_PATTERN.matcher(response);
                if (answerMatcher.find() && !answerMatcher.group(1).isBlank()) {
                    answer = answerMatcher.group(1).trim();
                }
            }
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put(AgenticState.NEXT_ACTION_KEY, action);
        updates.put(AgenticState.ITERATION_COUNT_KEY, currentIteration + 1);
        if (action.equals("FINISH")) {
            updates.put(AgenticState.FINAL_ANSWER_KEY, answer);
        }
        return updates;
    }
}
