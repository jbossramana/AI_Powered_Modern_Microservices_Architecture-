package com.example.savings.nodes;

import com.example.savings.state.SavingsState;
import com.example.savings.tools.AccountTools;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Reached only when the graph routes to "TOOL" — registers AccountTools
 * (same balance/type/transaction-history tools from Steps 2-5) and lets the
 * model call whichever one fits, then writes the final answer into state.
 */
@Component
public class AccountToolNode implements NodeAction<SavingsState> {

    private final ChatClient chatClient;
    private final AccountTools accountTools;

    public AccountToolNode(ChatClient chatClient, AccountTools accountTools) {
        this.chatClient = chatClient;
        this.accountTools = accountTools;
    }

    @Override
    public Map<String, Object> apply(SavingsState state) {
        String answer = chatClient.prompt()
                .user(state.question())
                .tools(accountTools)
                .call()
                .content();
        return Map.of(SavingsState.ANSWER_KEY, answer);
    }
}
