package com.example.savings.service;

import com.example.savings.tools.AccountTools;
import com.example.savings.tools.FraudTools;
import com.example.savings.tools.RagTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * THE NEW CONCEPT IN THIS STEP: the router grows from Module 4's three-way
 * decision (TOOL / RAG / DIRECT) to a FOUR-way decision by adding FRAUD —
 * routed to a completely different KIND of capability than the other three.
 * TOOL and RAG are both, one way or another, data lookups. FRAUD is a real
 * trained classifier making a probabilistic judgment call. The router
 * doesn't care about that difference — from its point of view, FRAUD is
 * just a fourth named option — which is itself the lesson: a well-designed
 * agent architecture doesn't need to know or care whether a capability is
 * static data, a document search, or a machine learning model underneath.
 */
@Service
public class AgentService {

    private final ChatClient chatClient;
    private final AccountTools accountTools;
    private final RagTools ragTools;
    private final FraudTools fraudTools;

    public AgentService(ChatClient.Builder builder, AccountTools accountTools, RagTools ragTools, FraudTools fraudTools) {
        this.accountTools = accountTools;
        this.ragTools = ragTools;
        this.fraudTools = fraudTools;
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
            case "FRAUD" -> chatClient.prompt().user(question).tools(fraudTools).call().content();
            default -> chatClient.prompt().user(question).call().content();
        };
    }

    /**
     * Four-way routing call: a small, focused prompt whose only job is to
     * output TOOL, RAG, FRAUD, or DIRECT.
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
                FRAUD  - asks whether a specific transaction looks suspicious or
                         fraudulent, given details like amount, time, location, or
                         merchant novelty.
                DIRECT - a general question that needs none of the above.

                Respond with EXACTLY one word: TOOL, RAG, FRAUD, or DIRECT. No
                punctuation, no explanation.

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
        if (upper.startsWith("FRAUD")) return "FRAUD";
        return "DIRECT";
    }
}
