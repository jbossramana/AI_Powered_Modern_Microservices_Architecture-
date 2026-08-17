package com.example.savings.service;

import com.example.savings.tools.AccountTools;
import com.example.savings.tools.RagTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * THE NEW CONCEPT IN THIS STEP: the router from Step 3 is extended from a
 * two-way decision (TOOL / DIRECT) to a THREE-way decision (TOOL / RAG /
 * DIRECT). This is the same pattern, just scaled up:
 *
 *   - TOOL    → question needs real account data (balance, type, history)
 *   - RAG     → question needs policy/FAQ knowledge (rates, how to open, etc.)
 *   - DIRECT  → general question, no lookup needed at all
 *
 * Each path registers ONLY the tools relevant to it — the account tools are
 * never even offered for a RAG question, and vice versa. This keeps each
 * answer call focused, rather than always exposing every tool to the model.
 */
@Service
public class AgentService {

    private final ChatClient chatClient;
    private final AccountTools accountTools;
    private final RagTools ragTools;

    public AgentService(ChatClient.Builder builder, AccountTools accountTools, RagTools ragTools) {
        this.accountTools = accountTools;
        this.ragTools = ragTools;
        this.chatClient = builder
                .defaultSystem("You are a helpful assistant for a savings account application. " +
                        "When a tool result is provided, treat it as real and accurate.")
                .build();
    }

    public String ask(String question) {
        String route = routeQuestion(question);

        return switch (route) {
            case "TOOL" -> chatClient.prompt().user(question).tools(accountTools).call().content();
            case "RAG" -> chatClient.prompt().user(question).tools(ragTools).call().content();
            default -> chatClient.prompt().user(question).call().content();
        };
    }

    /**
     * Three-way routing call: a small, focused prompt whose only job is to
     * output TOOL, RAG, or DIRECT.
     */
    private String routeQuestion(String question) {
        String routerPrompt = """
                You are a routing classifier, not an assistant. Classify the question
                below into exactly one category:

                TOOL   - needs real account-specific data: balance, account type, or
                         transaction history for a specific account ID like SAV-1001.
                RAG    - needs savings account policy or FAQ knowledge: interest rates,
                         minimum balance rules, how to open/close an account, debit
                         cards, nominations, withdrawal limits.
                DIRECT - a general question that needs neither of the above.

                Respond with EXACTLY one word: TOOL, RAG, or DIRECT. No punctuation,
                no explanation.

                Question: %s
                """.formatted(question);

        String decision = chatClient.prompt()
                .user(routerPrompt)
                .call()
                .content();

        if (decision == null) {
            return "DIRECT";
        }
        String upper = decision.trim().toUpperCase();
        if (upper.startsWith("TOOL")) return "TOOL";
        if (upper.startsWith("RAG")) return "RAG";
        return "DIRECT";
    }
}
