package com.example.savings.controller;

import com.example.savings.gateway.ApiKeyInvalidException;
import com.example.savings.gateway.GatewayMetricsService;
import com.example.savings.gateway.GatewayService;
import com.example.savings.gateway.RateLimitExceededException;
import com.example.savings.service.IngestionService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/gateway")
public class GatewayController {

    private final GatewayService gatewayService;
    private final IngestionService ingestionService;
    private final GatewayMetricsService metricsService;

    public GatewayController(GatewayService gatewayService, IngestionService ingestionService,
                              GatewayMetricsService metricsService) {
        this.gatewayService = gatewayService;
        this.ingestionService = ingestionService;
        this.metricsService = metricsService;
    }

    /**
     * Same as Step 4 — must be called once before /ask can answer RAG-routed
     * questions. Not behind the gateway's auth/rate-limit layer, since it's
     * an admin/setup operation, not a client-facing capability.
     *
     * curl -X POST http://localhost:8080/gateway/ingest
     */
    @PostMapping("/ingest")
    public Map<String, Object> ingest() throws IOException {
        int chunks = ingestionService.ingestSampleDocs();
        return Map.of("status", "ok", "chunksIngested", chunks);
    }

    /**
     * The gateway entry point: requires a valid X-API-Key header. Standard-tier
     * keys route to llama3.2; premium-tier keys route to llama3.1.
     *
     * curl -H "X-API-Key: demo-standard-key" "http://localhost:8080/gateway/ask?question=What+is+the+balance+of+SAV-1001%3F"
     * curl -H "X-API-Key: demo-premium-key"  "http://localhost:8080/gateway/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"
     */
    @GetMapping("/ask")
    public GatewayService.GatewayResponse ask(@RequestHeader("X-API-Key") String apiKey,
                                                @RequestParam String question) {
        return gatewayService.ask(apiKey, question);
    }

    /**
     * A human-readable, in-memory snapshot of gateway usage per API key —
     * request counts, average latency, total tokens. For real dashboards,
     * use /actuator/prometheus with Grafana instead; this endpoint exists
     * purely so a classroom can see numbers change without standing up
     * that stack.
     *
     * curl http://localhost:8080/gateway/stats
     */
    @GetMapping("/stats")
    public Map<String, Object> stats() {
        return metricsService.snapshot().entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> Map.of(
                                "requestCount", e.getValue().getRequestCount(),
                                "averageLatencyMs", e.getValue().getAverageLatencyMs(),
                                "totalTokens", e.getValue().getTotalTokens(),
                                "lastRequestAt", String.valueOf(e.getValue().getLastRequestAt())
                        )
                ));
    }

    @ExceptionHandler(ApiKeyInvalidException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Map<String, String> handleInvalidApiKey(ApiKeyInvalidException ex) {
        return Map.of("error", "unauthorized", "message", ex.getMessage());
    }

    @ExceptionHandler(RateLimitExceededException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public Map<String, String> handleRateLimitExceeded(RateLimitExceededException ex) {
        return Map.of("error", "rate_limit_exceeded", "message", ex.getMessage());
    }
}
