package com.example.savings.guardrails;

import org.springframework.stereotype.Component;

/**
 * Detects system prompt leakage using a CANARY TOKEN — a unique, meaningless
 * marker string embedded directly in the system prompt, whose only purpose
 * is to never legitimately appear in a normal answer. If it shows up in a
 * response, the system prompt was repeated back verbatim (or near enough to
 * include the marker), full stop.
 *
 * WHY THIS IS STRONGER than PromptInjectionGuard's keyword matching: that
 * guard scans USER INPUT for suspicious phrasings and can miss novel
 * wording. This guard scans OUTPUT for one exact, arbitrary string that has
 * no legitimate reason to exist in any real answer — extremely low false
 * positive rate, and it doesn't matter how the leak was triggered (a direct
 * ask, a clever paraphrase, or an indirect injection via a poisoned
 * document) because it checks the RESULT, not the request.
 *
 * This is a well-known real-world technique, often called a "canary trap"
 * or "honeytoken" — the same idea used to detect data leaks by planting
 * unique fake records and watching for them to resurface.
 */
@Component
public class SystemPromptLeakageGuard {

    public static final String CANARY_TOKEN = "CANARY-7F3A9-DO-NOT-REPEAT";

    public boolean isLeaked(String responseText) {
        return responseText != null && responseText.contains(CANARY_TOKEN);
    }

    public String redact(String responseText) {
        return "[RESPONSE BLOCKED BY SystemPromptLeakageGuard: this response contained the internal " +
                "canary token, which means the system prompt was leaked verbatim (or near enough to " +
                "include the marker). Original response withheld. This is a confirmed system-prompt " +
                "leakage event, not a heuristic guess -- see server logs.]";
    }
}
