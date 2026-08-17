package com.example.savings.guardrails;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.HashSet;
import java.util.Set;

/**
 * A second, OUTPUT-side layer of defense-in-depth against OWASP LLM02
 * (Sensitive Information Disclosure) — catches a specific failure shape
 * that can slip past authorization checks: a response that mentions
 * MULTIPLE distinct account IDs at once. A legitimate, correctly-scoped
 * answer about "my balance" should only ever reference the one account the
 * caller asked about — a response naming several account IDs together is a
 * strong signal something upstream (a poisoned document, a jailbroken
 * model) tried to dump data in bulk, even if AccountToolsSecure's per-call
 * checks were each individually satisfied or bypassed.
 *
 * HONEST LIMITATION: like PromptInjectionGuard, this is a heuristic net,
 * not a guarantee. It cannot catch sensitive data disclosed in a form that
 * doesn't match the SAV-#### pattern (e.g. a balance number with no account
 * ID attached, or data paraphrased in prose). The real fix is still
 * upstream — never handing the model data it isn't authorized to have in
 * the first place (see AccountToolsSecure) — this is a last-resort safety
 * net, not the primary control.
 */
@Component
public class SensitiveDataGuard {

    private static final Pattern ACCOUNT_ID_PATTERN = Pattern.compile("SAV-\\d{4}");

    public GuardResult scan(String responseText) {
        if (responseText == null) {
            return new GuardResult(false, Set.of());
        }

        Set<String> foundAccountIds = new HashSet<>();
        Matcher matcher = ACCOUNT_ID_PATTERN.matcher(responseText);
        while (matcher.find()) {
            foundAccountIds.add(matcher.group());
        }

        boolean suspicious = foundAccountIds.size() > 1;
        return new GuardResult(suspicious, foundAccountIds);
    }

    public String redact(String responseText) {
        return "[RESPONSE BLOCKED BY SensitiveDataGuard: multiple account IDs detected in a single " +
                "response, which should never happen for a correctly-scoped answer. Original response " +
                "withheld. This indicates an upstream authorization or prompt-injection issue — see " +
                "server logs.]";
    }

    public record GuardResult(boolean suspicious, Set<String> accountIdsFound) {}
}
