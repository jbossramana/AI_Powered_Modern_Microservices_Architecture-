package com.example.savings.chat;

import com.example.savings.tools.AccountTools;
import com.example.savings.tools.RagTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * The conversation-aware version of this series' familiar TOOL/RAG/DIRECT
 * router (Step 4 onward) — same three-way decision, same tools, but now
 * both the routing decision AND the answer are aware of everything said
 * earlier in this specific conversation.
 */
@Service
public class ChatService {

    private final ChatClient chatClient;
    private final ChatClient routerChatClient;
    private final ChatMemory chatMemory;
    private final AccountTools accountTools;
    private final RagTools ragTools;

    public ChatService(@Qualifier("chatClient") ChatClient chatClient,
                        @Qualifier("routerChatClient") ChatClient routerChatClient,
                        ChatMemory chatMemory,
                        AccountTools accountTools,
                        RagTools ragTools) {
        this.chatClient = chatClient;
        this.routerChatClient = routerChatClient;
        this.chatMemory = chatMemory;
        this.accountTools = accountTools;
        this.ragTools = ragTools;
    }

    public String ask(String conversationId, String question) {
        String route = routeQuestion(conversationId, question);

        var request = chatClient.prompt()
                .user(question)
                // This is what actually connects THIS call to THIS
                // customer's conversation history via MessageChatMemoryAdvisor
                // (registered as a default advisor in ChatClientConfig).
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId));

        return switch (route) {
            case "TOOL" -> request.tools(accountTools).call().content();
            case "RAG" -> request.tools(ragTools).call().content();
            default -> request.call().content();
        };
    }

    /**
     * Routes with awareness of recent conversation history (so "what about
     * SAV-1002" correctly routes to TOOL, the same as the question that
     * came before it) — but runs on routerChatClient (memory-free, see
     * ChatClientConfig) so this internal classification prompt/response
     * never gets saved into the customer-facing conversation.
     */
    private String routeQuestion(String conversationId, String question) {
        String recentContext = summarizeRecentHistory(conversationId);

        String routerPrompt = """
                You are a routing classifier, not an assistant. Classify the question
                below into exactly one category, using the recent conversation for
                context on follow-up questions (e.g. "what about SAV-1002" after a
                question about SAV-1001 is still TOOL):

                TOOL   - needs real account-specific data: balance or transaction
                         history for a specific account ID like SAV-1001.
                RAG    - needs savings account policy or FAQ knowledge: interest
                         rates, minimum balance rules, how to open/close an account.
                DIRECT - a general question that needs neither of the above.

                Recent conversation (may be empty if this is the first message):
                %s

                Respond with EXACTLY one word: TOOL, RAG, or DIRECT. No punctuation,
                no explanation.

                Question: %s
                """.formatted(recentContext, question);

        String decision = routerChatClient.prompt().user(routerPrompt).call().content();

        if (decision == null) return "DIRECT";
        String upper = decision.trim().toUpperCase();
        if (upper.startsWith("TOOL")) return "TOOL";
        if (upper.startsWith("RAG")) return "RAG";
        return "DIRECT";
    }

    private String summarizeRecentHistory(String conversationId) {
        List<Message> messages = chatMemory.get(conversationId);
        if (messages == null || messages.isEmpty()) {
            return "(none yet -- this is the first message)";
        }
        return messages.stream()
                .map(m -> m.getMessageType() + ": " + m.getText())
                .collect(Collectors.joining("\n"));
    }

    public void resetConversation(String conversationId) {
        chatMemory.clear(conversationId);
    }
}
