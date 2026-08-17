package com.example.savings.adapter.out.risk;

import com.example.savings.usecase.port.RiskCheckPort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * INTERFACE ADAPTER implementing RiskCheckPort. Deliberately has its own
 * small dataset rather than reaching into SimulatedAccountDataAdapter --
 * adapters implementing different ports shouldn't depend on each other
 * just because they happen to describe the same underlying accounts in
 * this demo; in a real system they'd likely be entirely different
 * services (a risk-scoring service calling a different backend than
 * account lookups do).
 *
 * Same deliberately-simplified heuristic as Step 6c (not Step 8's trained
 * model) — see that module's README for why.
 */
@Component
public class SimpleRiskCheckAdapter implements RiskCheckPort {

    private static final Map<String, List<String>> RISK_SIGNALS = Map.of(
            "SAV-1001", List.of("small deposit", "small withdrawal", "interest credit"),
            "SAV-1002", List.of("large deposit $50000", "large withdrawal $12500", "large withdrawal $11000", "large deposit $18000"),
            "SAV-1003", List.of("small deposit")
    );

    @Override
    public String checkRisk(String accountId) {
        List<String> signals = RISK_SIGNALS.getOrDefault(accountId, List.of());
        boolean hasLargeTransaction = signals.stream().anyMatch(s -> s.contains("large"));
        boolean highVelocity = signals.size() > 3;

        if (hasLargeTransaction || highVelocity) {
            return "Simplified risk check for " + accountId + ": ELEVATED -- " +
                    (hasLargeTransaction ? "at least one large transaction present" : "") +
                    (hasLargeTransaction && highVelocity ? "; " : "") +
                    (highVelocity ? "higher-than-typical transaction count" : "");
        }
        return "Simplified risk check for " + accountId + ": normal, nothing unusual detected";
    }
}
