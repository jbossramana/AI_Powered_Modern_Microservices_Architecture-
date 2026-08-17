package com.example.savings.gateway;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Two layers of observability, deliberately kept side by side:
 *
 * 1. MICROMETER metrics (gateway.requests.total, gateway.request.latency,
 *    gateway.tokens.total) — these flow into /actuator/metrics and
 *    /actuator/prometheus automatically, ready for a real Grafana dashboard
 *    or alerting rule in a production system.
 *
 * 2. A simple in-memory per-key rolling snapshot, purely so this classroom
 *    project can expose a human-readable /gateway/stats endpoint without
 *    requiring students to stand up Prometheus + Grafana just to see numbers
 *    change. In a real system, #1 alone would be sufficient — #2 exists here
 *    only for teaching convenience.
 */
@Component
public class GatewayMetricsService {

    private final MeterRegistry meterRegistry;
    private final Map<String, KeyStats> statsByKey = new ConcurrentHashMap<>();

    public GatewayMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordRequest(String apiKey, String tier, String model, String route, long latencyMs, int totalTokens) {
        Counter.builder("gateway.requests.total")
                .tag("apiKey", apiKey)
                .tag("tier", tier)
                .tag("model", model)
                .tag("route", route)
                .register(meterRegistry)
                .increment();

        Timer.builder("gateway.request.latency")
                .tag("apiKey", apiKey)
                .tag("tier", tier)
                .register(meterRegistry)
                .record(Duration.ofMillis(latencyMs));

        meterRegistry.counter("gateway.tokens.total", "apiKey", apiKey, "tier", tier)
                .increment(totalTokens);

        statsByKey.computeIfAbsent(apiKey, k -> new KeyStats()).record(latencyMs, totalTokens);
    }

    public void recordRateLimitRejection(String apiKey) {
        meterRegistry.counter("gateway.requests.rate_limited", "apiKey", apiKey).increment();
    }

    public void recordAuthFailure() {
        meterRegistry.counter("gateway.requests.auth_failed").increment();
    }

    public Map<String, KeyStats> snapshot() {
        return Map.copyOf(statsByKey);
    }

    public static class KeyStats {
        private final AtomicLong requestCount = new AtomicLong();
        private final AtomicLong totalLatencyMs = new AtomicLong();
        private final AtomicLong totalTokens = new AtomicLong();
        private volatile Instant lastRequestAt;

        void record(long latencyMs, int tokens) {
            requestCount.incrementAndGet();
            totalLatencyMs.addAndGet(latencyMs);
            totalTokens.addAndGet(tokens);
            lastRequestAt = Instant.now();
        }

        public long getRequestCount() { return requestCount.get(); }
        public long getAverageLatencyMs() { return requestCount.get() == 0 ? 0 : totalLatencyMs.get() / requestCount.get(); }
        public long getTotalTokens() { return totalTokens.get(); }
        public Instant getLastRequestAt() { return lastRequestAt; }
    }
}
