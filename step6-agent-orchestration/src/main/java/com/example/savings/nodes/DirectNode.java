package com.example.savings.nodes;

import com.example.savings.state.SavingsState;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Reached only when the graph routes to "DIRECT" — no tools registered at
 * all, the model just answers from general knowledge.
 */
@Component
public class DirectNode implements NodeAction<SavingsState> {

    private final ChatClient chatClient;

    public DirectNode(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @Override
    public Map<String, Object> apply(SavingsState state) {
        String answer = chatClient.prompt()
                .user(state.question())
                .call()
                .content();
        return Map.of(SavingsState.ANSWER_KEY, answer);
    }
}
