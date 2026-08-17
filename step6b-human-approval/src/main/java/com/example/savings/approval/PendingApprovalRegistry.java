package com.example.savings.approval;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A simple "approver dashboard" backing store — what's currently paused,
 * waiting for a human. Purely for this project's /pending endpoint; the
 * graph's own paused state lives in the checkpointer (MemorySaver), not
 * here — this is just a human-facing summary of what needs attention.
 */
@Component
public class PendingApprovalRegistry {

    public record PendingWithdrawal(String threadId, String accountId, double amount) {}

    private final Map<String, PendingWithdrawal> pending = new ConcurrentHashMap<>();

    public void register(String threadId, String accountId, double amount) {
        pending.put(threadId, new PendingWithdrawal(threadId, accountId, amount));
    }

    public void remove(String threadId) {
        pending.remove(threadId);
    }

    public Map<String, PendingWithdrawal> getAll() {
        return Map.copyOf(pending);
    }
}
