package com.example.savings.gateway;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * A minimal sliding-window-log rate limiter — no Redis, no external service,
 * just an in-memory per-API-key deque of request timestamps. Consistent with
 * this whole course's "no external infrastructure" philosophy (same reason
 * SimpleVectorStore was used instead of a real vector database in Module 4).
 *
 * NOT suitable for a multi-instance production deployment (each instance
 * would track its own limits independently) — a real system would use a
 * shared store like Redis for this. Flagged here rather than glossed over.
 */
@Component
public class RateLimitingService {

    private final ConcurrentHashMap<String, Deque<Instant>> requestLog = new ConcurrentHashMap<>();

    /**
     * @return true if the request is allowed; false if the per-minute limit
     * for this key has been exceeded.
     */
    public boolean tryConsume(String apiKey, int requestsPerMinute) {
        Deque<Instant> timestamps = requestLog.computeIfAbsent(apiKey, k -> new ConcurrentLinkedDeque<>());
        Instant now = Instant.now();
        Instant windowStart = now.minusSeconds(60);

        // Drop timestamps older than the 60-second window.
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(windowStart)) {
            timestamps.pollFirst();
        }

        if (timestamps.size() >= requestsPerMinute) {
            return false;
        }

        timestamps.addLast(now);
        return true;
    }
}
