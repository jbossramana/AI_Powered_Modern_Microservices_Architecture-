package com.example.savings.service;

import com.example.savings.tools.AccountTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * THE NEW CONCEPT IN THIS STEP: an explicit routing step, run as its own
 * small LLM call, BEFORE deciding whether to expose tools at all.
 *
 * Step 2 always registered tools and let the model decide per question
 * whether to use one — that works, but the decision is implicit, buried
 * inside a single model call alongside the real answer. Here, routing is
 * pulled out into its own dedicated step: a narrow prompt whose only job is
 * to output TOOL or DIRECT. This is what turns "a chat client with tools
 * attached" into something recognizable as agent orchestration — a visible,
 * debuggable decision point that determines what happens next.
 */
@Service
public class AgentService {

    private final ChatClient chatClient;
    private final AccountTools accountTools;

    public AgentService(ChatClient.Builder builder, AccountTools accountTools) {
        this.accountTools = accountTools;
        this.chatClient = builder
                .defaultSystem("You are a helpful assistant for a savings account application. " +
                        "When a tool result is provided, treat it as real and accurate.")
                .build();
    }

    public String ask(String question) {
        boolean needsTool = routeToTool(question);

        if (needsTool) {
            return chatClient.prompt()
                    .user(question)
                    .tools(accountTools)
                    .call()
                    .content();
        } else {
            return chatClient.prompt()
                    .user(question)
                    .call()
                    .content();
        }
    }

    /**
     * The routing call: a small, focused prompt whose only job is to output
     * TOOL or DIRECT. Kept separate from the main answer call so the model
     * isn't trying to both classify and answer in one shot.
     */
    private boolean routeToTool(String question) {
        String routerPrompt = """
                You are a routing classifier, not an assistant. Decide whether
                answering the question below requires looking up real savings
                account data (balance, account type, or transaction history for
                a specific account ID like SAV-1001), or whether it's a general
                question that doesn't need account-specific data.

                Respond with EXACTLY one word: TOOL or DIRECT. No punctuation,
                no explanation.

                Question: %s
                """.formatted(question);

        String decision = chatClient.prompt()
                .user(routerPrompt)
                .call()
                .content();

        return decision != null && decision.trim().toUpperCase().startsWith("TOOL");
    }
}
