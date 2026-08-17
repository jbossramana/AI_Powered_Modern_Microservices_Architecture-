package com.example.savings.service;

import com.example.savings.tools.AccountTools;
import com.example.savings.tools.RagTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.stereotype.Service;

/**
 * Same three-way router (TOOL / RAG / DIRECT) as step4-rag and step6, with
 * ONE addition for this module: every call accepts a `model` override,
 * applied via ChatOptions.builder().model(model).build() on both the
 * routing call and the answer call. This is what lets GatewayService route
 * different API-key tiers to different models — a SECOND, independent kind
 * of routing decision from the TOOL/RAG/DIRECT one, happening at the
 * infrastructure layer instead of the capability layer.
 *
 * NOTE: ChatOptions.builder().model(...) is a provider-agnostic way to
 * override the model per request. If this doesn't compile against your
 * exact Spring AI 2.0.x version, check org.springframework.ai.chat.prompt.ChatOptions
 * or your provider's specific *ChatOptions class (e.g. OllamaOptions) for the
 * equivalent builder method.
 *
 * Also returns full AgentResult objects (not just a String) since the
 * gateway needs the token usage and route taken for metrics/observability —
 * not just the final answer text.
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

    public record AgentResult(String answer, String route, int totalTokens) {}

    public AgentResult ask(String question, String model) {
        String route = routeQuestion(question, model);

        ChatResponse response = switch (route) {
            case "TOOL" -> chatClient.prompt()
                    .user(question)
                    .options(ChatOptions.builder().model(model))
                    .tools(accountTools)
                    .call()
                    .chatResponse();
            case "RAG" -> chatClient.prompt()
                    .user(question)
                    .options(ChatOptions.builder().model(model))
                    .tools(ragTools)
                    .call()
                    .chatResponse();
            default -> chatClient.prompt()
                    .user(question)
                    .options(ChatOptions.builder().model(model))
                    .call()
                    .chatResponse();
        };

        String answer = response.getResult().getOutput().getText();
        // NOTE: getMetadata().getUsage().getTotalTokens() is the standard shape for
        // token-usage reporting across Spring AI providers, but the exact accessor
        // name has shifted slightly in some milestone builds (e.g. getTotalTokens()
        // vs a getTotal() on a nested record). Check your IDE's auto-complete on
        // response.getMetadata().getUsage() if this doesn't compile.
        int totalTokens = response.getMetadata().getUsage() != null
                ? response.getMetadata().getUsage().getTotalTokens()
                : 0;

        return new AgentResult(answer, route, totalTokens);
    }

    private String routeQuestion(String question, String model) {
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
                .options(ChatOptions.builder().model(model))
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
