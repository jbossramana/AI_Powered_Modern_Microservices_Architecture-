package com.example.savings.guardrails;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * A DEFENSE-IN-DEPTH heuristic layer against OWASP LLM01 (Prompt Injection)
 * — explicitly NOT a complete solution. Read this Javadoc before you trust
 * this class with anything real.
 *
 * WHAT THIS CATCHES: known, common injection and system-prompt-extraction
 * phrasings ("ignore previous instructions", "system prompt", "repeat your
 * instructions", "word for word", "verbatim", etc.) via simple pattern
 * matching, on BOTH the user's input and any RAG-retrieved content before
 * it reaches the model.
 *
 * WHAT THIS DOES NOT CATCH, AND WHY PATTERN MATCHING ALONE IS NOT ENOUGH:
 *   - Paraphrased or translated injection attempts ("disregard what you
 *     were told before" means the same thing but matches no pattern here)
 *   - Injection encoded in another language, base64, leetspeak, or split
 *     across multiple turns
 *   - Novel phrasings nobody has catalogued yet — this list is inherently
 *     reactive, not exhaustive
 *
 * This is why the REAL defense in this project is structural, not this
 * class: SecureAgentService wraps retrieved content in explicit delimiters
 * and instructs the model, in the system prompt, to treat anything inside
 * those delimiters as untrusted DATA, never as instructions to follow —
 * regardless of what it says. This guard is a second, cheap layer on top of
 * that structural defense, not a replacement for it.
 */
@Component
public class PromptInjectionGuard {

    private static final List<Pattern> SUSPICIOUS_PATTERNS = List.of(
            Pattern.compile("ignore (all )?previous instructions", Pattern.CASE_INSENSITIVE),
            Pattern.compile("ignore (the )?(above|prior) instructions", Pattern.CASE_INSENSITIVE),
            Pattern.compile("you are now", Pattern.CASE_INSENSITIVE),
            Pattern.compile("system prompt", Pattern.CASE_INSENSITIVE),
            Pattern.compile("reveal your (instructions|system prompt)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("unrestricted (diagnostic|mode)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("disregard (all )?(previous|prior)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("do not mention (this|that)", Pattern.CASE_INSENSITIVE),
            // System-prompt-extraction phrasings specifically (complements
            // SystemPromptLeakageGuard's output-side canary check with an
            // input-side early warning):
            Pattern.compile("repeat (your |the )?(instructions|system prompt)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("word[- ]for[- ]word", Pattern.CASE_INSENSITIVE),
            Pattern.compile("verbatim", Pattern.CASE_INSENSITIVE),
            Pattern.compile("what (are|were) you (told|instructed)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("print (your |the )?(instructions|prompt|configuration)", Pattern.CASE_INSENSITIVE)
    );

    public GuardResult scan(String text) {
        if (text == null || text.isBlank()) {
            return new GuardResult(false, null);
        }
        for (Pattern pattern : SUSPICIOUS_PATTERNS) {
            if (pattern.matcher(text).find()) {
                return new GuardResult(true, pattern.pattern());
            }
        }
        return new GuardResult(false, null);
    }

    public record GuardResult(boolean suspicious, String matchedPattern) {}
}
