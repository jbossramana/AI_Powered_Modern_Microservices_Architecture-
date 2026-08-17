package com.example.savings.loan;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

/**
 * The LLM's ENTIRE role in this module: turn a decision that has ALREADY
 * been made by Drools into a clear, empathetic explanation for the
 * customer. It has no tools, no ability to look up other data, and — most
 * importantly — no path by which anything it generates can change
 * approved, interestRate, or reviewRequired. Those fields are set, final,
 * before this class is ever called (see LoanDecisionService).
 *
 * This mirrors Step 9's core lesson (never let the LLM be the authorization
 * boundary) applied to a new context: never let the LLM be the DECISION
 * boundary either. Drools' verdict is final; the system prompt below is
 * explicit that the model's job is narration, not judgment.
 */
@Service
public class LoanExplanationService {

    private final ChatClient chatClient;

    public LoanExplanationService(ChatClient.Builder builder) {
        this.chatClient = builder
                .defaultSystem("""
                        You write clear, empathetic customer-facing explanations of loan
                        decisions for a bank.

                        CRITICAL RULES:
                        1. A decision has ALREADY been made by an automated rules system,
                           before you were even called. You are explaining that decision,
                           not making it, reviewing it, or suggesting it could be different.
                        2. Never imply the outcome might change, could be appealed in this
                           message, or was uncertain. State it as the settled fact it is.
                        3. Use ONLY the reasons provided to you. Do not invent additional
                           reasons, and do not omit any reason you were given.
                        4. If the decision was approved, mention the interest rate. If it
                           requires manual review, say so plainly and explain that this is
                           a normal extra step for larger amounts, not a sign of a problem.
                        5. Keep it to 3-4 sentences. Professional but warm, not robotic.
                        """)
                .build();
    }

    public String explain(LoanApplication application, LoanDecision decision) {
        String reasonsList = decision.getReasons().stream()
                .map(r -> "- " + r)
                .collect(Collectors.joining("\n"));

        String prompt = """
                Decision: %s
                Interest rate (if approved): %s
                Requires manual review: %s
                Requested amount: $%.2f
                Customer's stated purpose: %s

                Reasons from the rules system:
                %s

                Write the customer-facing explanation now.
                """.formatted(
                decision.isApproved() ? "APPROVED" : "NOT APPROVED",
                decision.isApproved() ? "%.2f%%".formatted(decision.getInterestRate()) : "N/A",
                decision.isReviewRequired() ? "Yes" : "No",
                application.getRequestedAmount(),
                application.getPurposeNote() == null || application.getPurposeNote().isBlank()
                        ? "(not provided)" : application.getPurposeNote(),
                reasonsList
        );

        return chatClient.prompt().user(prompt).call().content();
    }
}
