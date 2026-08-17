package com.example.savings.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
// NOTE: depending on your exact Spring AI 2.0.x patch version, this class may
// instead be named org.springframework.ai.mcp.client.McpToolCallbackProvider.
// Check your IDE's auto-import suggestions if this doesn't resolve.
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Set;

/**
 * SAME three-way router as Step 4's AgentService (TOOL / RAG / DIRECT) — the
 * routing logic hasn't changed at all. What's different: instead of calling
 * local @Component tool beans directly, this service filters the tools
 * DISCOVERED FROM THE REMOTE MCP SERVER (via SyncMcpToolCallbackProvider,
 * auto-configured by the MCP Client Boot Starter from application.yml's
 * "savings-server" connection) down to just the subset relevant to each
 * route, then registers only that subset on the ChatClient call.
 *
 * This is the direct continuation of Step 4: same decision logic, same
 * three routes, same effective tool set — the only thing that moved is
 * WHERE the tools live (a separate process now) and HOW they're invoked
 * (over the network via MCP, instead of as local Spring beans).
 */
@Service
public class AgentService {

    private static final Set<String> ACCOUNT_TOOL_NAMES = Set.of(
            "get_account_balance", "get_transaction_history");
    private static final Set<String> RAG_TOOL_NAMES = Set.of(
            "search_knowledge_base");

    private final ChatClient chatClient;
    private final SyncMcpToolCallbackProvider toolCallbackProvider;

    public AgentService(ChatClient chatClient, SyncMcpToolCallbackProvider toolCallbackProvider) {
        this.chatClient = chatClient;
        this.toolCallbackProvider = toolCallbackProvider;
    }

    public String ask(String question) {
        String route = routeQuestion(question);

        return switch (route) {
            case "TOOL" -> chatClient.prompt()
                    .user(question)
                    .tools(filterTools(ACCOUNT_TOOL_NAMES))
                    .call()
                    .content();
            case "RAG" -> chatClient.prompt()
                    .user(question)
                    .tools(filterTools(RAG_TOOL_NAMES))
                    .call()
                    .content();
            default -> chatClient.prompt()
                    .user(question)
                    .call()
                    .content();
        };
    }

    /**
     * Same routing prompt as Step 4 — unchanged, since the DECISION doesn't
     * depend on where the tools physically live.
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

    /**
     * Filters the full set of remote tools (discovered from step5-mcp-server)
     * down to just the ones relevant to a given route, by name.
     */
    private ToolCallback[] filterTools(Set<String> names) {
        return Arrays.stream(toolCallbackProvider.getToolCallbacks())
                .filter(tc -> names.contains(tc.getToolDefinition().name()))
                .toArray(ToolCallback[]::new);
    }
}
