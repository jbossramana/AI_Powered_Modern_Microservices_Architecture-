package com.example.savings.nodes;

import com.example.savings.state.SavingsState;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Exactly the same routing PROMPT as Steps 3-5's AgentService.routeQuestion()
 * — the logic hasn't changed at all. What's different: this is now a graph
 * NODE, a self-contained unit that reads state.question() and returns a
 * Map of state updates (here, just the ROUTE_KEY) instead of a plain method
 * return value buried inside a bigger if/switch.
 */
@Component
public class RouterNode implements NodeAction<SavingsState> {

    private final ChatClient chatClient;

    public RouterNode(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @Override
    public Map<String, Object> apply(SavingsState state) {
        String question = state.question();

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

        String decision = chatClient.prompt().user(routerPrompt).call().content();

        String route = "DIRECT";
        if (decision != null) {
            String upper = decision.trim().toUpperCase();
            if (upper.startsWith("TOOL")) route = "TOOL";
            else if (upper.startsWith("RAG")) route = "RAG";
        }

        return Map.of(SavingsState.ROUTE_KEY, route);
    }
}
