package com.example.savings.gateway;

import com.example.savings.service.AgentService;
import org.springframework.stereotype.Service;

/**
 * The AI Gateway itself: every request flows through, in order,
 *   1. authenticate(apiKey)      -- is this a known key?
 *   2. checkRateLimit(apiKey)    -- has this key exceeded its per-minute quota?
 *   3. route to the correct MODEL for this key's tier (STANDARD -> llama3.2,
 *      PREMIUM -> llama3.1) -- a gateway-level routing decision, separate
 *      from AgentService's own TOOL/RAG/DIRECT capability-level routing
 *   4. call AgentService.ask(question, model)
 *   5. record metrics (latency, tokens, route, model, tier) for observability
 *
 * This is the same "explicit decision as its own step" philosophy that ran
 * through Modules 3-6, applied one layer up: instead of deciding WHICH TOOL
 * to use, this layer decides WHO is allowed to ask, HOW OFTEN, and WHICH
 * MODEL they get routed to.
 */
@Service
public class GatewayService {

    private final GatewayProperties gatewayProperties;
    private final RateLimitingService rateLimitingService;
    private final GatewayMetricsService metricsService;
    private final AgentService agentService;

    public GatewayService(GatewayProperties gatewayProperties,
                           RateLimitingService rateLimitingService,
                           GatewayMetricsService metricsService,
                           AgentService agentService) {
        this.gatewayProperties = gatewayProperties;
        this.rateLimitingService = rateLimitingService;
        this.metricsService = metricsService;
        this.agentService = agentService;
    }

    public record GatewayResponse(String question, String answer, String route,
                                    String model, String tier, long latencyMs, int totalTokens) {}

    public GatewayResponse ask(String apiKey, String question) {
        GatewayProperties.ApiKeyConfig config = authenticate(apiKey);
        checkRateLimit(apiKey, config);

        long start = System.currentTimeMillis();
        AgentService.AgentResult result = agentService.ask(question, config.getModel());
        long latencyMs = System.currentTimeMillis() - start;

        metricsService.recordRequest(apiKey, config.getTier(), config.getModel(), result.route(),
                latencyMs, result.totalTokens());

        return new GatewayResponse(question, result.answer(), result.route(),
                config.getModel(), config.getTier(), latencyMs, result.totalTokens());
    }

    private GatewayProperties.ApiKeyConfig authenticate(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            metricsService.recordAuthFailure();
            throw new ApiKeyInvalidException("Missing X-API-Key header.");
        }
        GatewayProperties.ApiKeyConfig config = gatewayProperties.getApiKeys().get(apiKey);
        if (config == null) {
            metricsService.recordAuthFailure();
            throw new ApiKeyInvalidException("Unknown API key: " + apiKey);
        }
        return config;
    }

    private void checkRateLimit(String apiKey, GatewayProperties.ApiKeyConfig config) {
        boolean allowed = rateLimitingService.tryConsume(apiKey, config.getRequestsPerMinute());
        if (!allowed) {
            metricsService.recordRateLimitRejection(apiKey);
            throw new RateLimitExceededException(
                    "Rate limit exceeded for this API key (" + config.getRequestsPerMinute() + " requests/minute).");
        }
    }
}
