package com.example.savings.adapter.out.ai;

import com.example.savings.domain.ActionDecision;
import com.example.savings.domain.ActionType;
import com.example.savings.usecase.port.ReasoningPort;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * INTERFACE ADAPTER implementing ReasoningPort with Spring AI's ChatClient.
 * Same prompt and parsing approach as Step 6c's AgentReasonNode — but
 * notice what's MISSING compared to that class: no iteration count, no cap
 * check, no @Value-injected max-iterations property. Those are business
 * rules now living in InvestigateAccountUseCase, not here. This adapter's
 * only job is "given this context, ask the model for ONE decision" — it
 * doesn't know or care how many times it's been called before.
 */
@Component
public class SpringAiReasoningAdapter implements ReasoningPort {

    private static final Pattern ACTION_PATTERN = Pattern.compile("ACTION:\\s*(\\w+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern ANSWER_PATTERN = Pattern.compile("ANSWER:\\s*(.*)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private final ChatClient chatClient;

    public SpringAiReasoningAdapter(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @Override
    public ActionDecision decideNextAction(String question, String accountId, String gatheredFactsSoFar) {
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
                """.formatted(question, accountId, gatheredFactsSoFar);

        String response = chatClient.prompt().user(prompt).call().content();
        return parse(response, gatheredFactsSoFar);
    }

    private ActionDecision parse(String response, String gatheredFactsSoFar) {
        if (response != null) {
            Matcher actionMatcher = ACTION_PATTERN.matcher(response);
            if (actionMatcher.find()) {
                String parsed = actionMatcher.group(1).trim().toUpperCase();
                if (parsed.equals("GET_BALANCE") || parsed.equals("GET_HISTORY") || parsed.equals("CHECK_RISK")) {
                    return ActionDecision.investigate(ActionType.valueOf(parsed));
                }
                if (parsed.equals("FINISH")) {
                    Matcher answerMatcher = ANSWER_PATTERN.matcher(response);
                    if (answerMatcher.find() && !answerMatcher.group(1).isBlank()) {
                        return ActionDecision.finish(answerMatcher.group(1).trim());
                    }
                }
            }
        }
        // Fail-safe: never propagate a parse failure into an infinite loop
        // upstream -- always resolve to FINISH with whatever context exists.
        return ActionDecision.finish("I was unable to determine a next step, so I'm stopping here. " +
                "Facts gathered:\n\n" + gatheredFactsSoFar);
    }
}
