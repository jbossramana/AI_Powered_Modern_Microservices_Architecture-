package com.example.savings.customer;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

/**
 * Which accounts each customer is actually authorized to see. This is the
 * ONE piece of ground truth the entire LLM02 defense in this module rests
 * on — authorization is decided here, in plain Java, never by asking the
 * model "should this be allowed?" and never by trusting a customer ID the
 * model or the user supplies as a chat parameter.
 */
@Component
public class CustomerAccountRegistry {

    private static final Map<String, Set<String>> OWNERSHIP = Map.of(
            "CUST-001", Set.of("SAV-1001"),
            "CUST-002", Set.of("SAV-1002"),
            "CUST-003", Set.of("SAV-1003")
    );

    public boolean isOwnedBy(String customerId, String accountId) {
        if (customerId == null || accountId == null) {
            return false;
        }
        Set<String> owned = OWNERSHIP.get(customerId);
        return owned != null && owned.contains(accountId);
    }
}
