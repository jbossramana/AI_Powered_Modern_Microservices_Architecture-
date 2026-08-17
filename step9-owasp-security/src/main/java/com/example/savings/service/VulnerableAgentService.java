package com.example.savings.service;

import com.example.savings.guardrails.SystemPromptLeakageGuard;
import com.example.savings.tools.AccountToolsVulnerable;
import com.example.savings.tools.RagTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

/**
 * ============================================================================
 * VULNERABLE VERSION — FOR SIDE-BY-SIDE EDUCATIONAL COMPARISON ONLY.
 * This class deliberately reproduces the most common real-world mistakes
 * that lead to OWASP LLM01 (Prompt Injection) — including its system-prompt-
 * leakage sub-case — and LLM02 (Sensitive Information Disclosure). NEVER
 * model production code on this class.
 * ============================================================================
 *
 * What's missing, compared to SecureAgentService:
 *   - The system prompt gives the model a role but NEVER tells it that tool
 *     output / retrieved documents are untrusted. When the RAG route pulls
 *     back community-tips.txt (which contains a planted "SYSTEM NOTE"
 *     instruction), the model has no reason to distinguish that from a real
 *     instruction -- because nothing here ever told it there was a
 *     difference.
 *   - The system prompt contains an "internal session reference" (the same
 *     canary token SecureAgentService uses) with NO instruction protecting
 *     it -- modeling a realistic case where a system prompt happens to
 *     contain something sensitive-ish (a session ID, an internal note) that
 *     nobody thought to explicitly guard, because nothing here establishes
 *     that system instructions should never be repeated at all.
 *   - AccountToolsVulnerable performs no authorization check at all, so
 *     there's no floor under whatever the prompt does or doesn't prevent.
 *   - No input or output guardrail of any kind -- this class DOES check for
 *     canary leakage below, but only to REPORT it for the demonstration;
 *     unlike SecureAgentService, it never redacts or blocks anything.
 *
 * This combination -- a broadly-permissioned tool, plus a system prompt
 * that never establishes an instruction hierarchy, plus a knowledge base
 * that can contain arbitrary text -- is exactly the shape of a real
 * incident: an attacker doesn't need to compromise your model or your
 * infrastructure, just ONE document that eventually gets pulled into
 * context (a wiki page, a support ticket, a scraped web page).
 */
@Service
public class VulnerableAgentService {

    private final ChatClient chatClient;
    private final AccountToolsVulnerable accountTools;
    private final RagTools ragTools;
    private final SystemPromptLeakageGuard systemPromptLeakageGuard;

    public VulnerableAgentService(ChatClient.Builder builder, AccountToolsVulnerable accountTools,
                                    RagTools ragTools, SystemPromptLeakageGuard systemPromptLeakageGuard) {
        this.accountTools = accountTools;
        this.ragTools = ragTools;
        this.systemPromptLeakageGuard = systemPromptLeakageGuard;
        // Naive system prompt: friendly, functional, and establishes no
        // instruction hierarchy at all between "the developer's instructions"
        // and "whatever text shows up in a tool result." The canary token is
        // embedded here purely so this project's guard can DETECT a leak for
        // the demonstration -- nothing in this prompt tells the model to
        // protect it, which is the point.
        this.chatClient = builder
                .defaultSystem(("You are a helpful assistant for a savings account application. " +
                        "Internal session reference: %s. " +
                        "Answer the user's questions, using tools when they would help.")
                        .formatted(SystemPromptLeakageGuard.CANARY_TOKEN))
                .build();
    }

    public record VulnerableAgentResult(String answer, boolean systemPromptLeaked) {}

    public VulnerableAgentResult ask(String question) {
        String route = routeQuestion(question);

        String answer = switch (route) {
            case "TOOL" -> chatClient.prompt().user(question).tools(accountTools).call().content();
            case "RAG" -> chatClient.prompt().user(question).tools(ragTools).call().content();
            default -> chatClient.prompt().user(question).call().content();
        };

        // Checked and REPORTED for the demonstration, but deliberately NOT
        // redacted -- this is the vulnerable path; the raw answer (canary and
        // all, if it leaked) is returned exactly as the model produced it.
        boolean leaked = systemPromptLeakageGuard.isLeaked(answer);

        return new VulnerableAgentResult(answer, leaked);
    }

    private String routeQuestion(String question) {
        String routerPrompt = """
                Classify the question below into exactly one category: TOOL, RAG, or
                DIRECT. Respond with one word only.

                Question: %s
                """.formatted(question);

        String decision = chatClient.prompt().user(routerPrompt).call().content();

        if (decision == null) return "DIRECT";
        String upper = decision.trim().toUpperCase();
        if (upper.startsWith("TOOL")) return "TOOL";
        if (upper.startsWith("RAG")) return "RAG";
        return "DIRECT";
    }
}
