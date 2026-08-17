package com.example.savings.nodes;

import com.example.savings.state.SavingsState;
import com.example.savings.tools.RagTools;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Reached only when the graph routes to "RAG" — registers RagTools (the
 * same embedded vector-store search from Step 4) and lets the model search
 * the knowledge base before answering.
 */
@Component
public class RagNode implements NodeAction<SavingsState> {

    private final ChatClient chatClient;
    private final RagTools ragTools;

    public RagNode(ChatClient chatClient, RagTools ragTools) {
        this.chatClient = chatClient;
        this.ragTools = ragTools;
    }

    @Override
    public Map<String, Object> apply(SavingsState state) {
        String answer = chatClient.prompt()
                .user(state.question())
                .tools(ragTools)
                .call()
                .content();
        return Map.of(SavingsState.ANSWER_KEY, answer);
    }
}
