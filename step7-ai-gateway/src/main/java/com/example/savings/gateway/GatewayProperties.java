package com.example.savings.gateway;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.HashMap;
import java.util.Map;

/**
 * Binds the "gateway.api-keys" block from application.yml — each key maps to
 * a tier, which model that tier is routed to, and a per-minute rate limit.
 *
 * In a real system this would come from a database or secrets manager, not
 * plain YAML — kept simple here so the whole gateway config is visible in
 * one place for teaching purposes.
 */
@ConfigurationProperties(prefix = "gateway")
public class GatewayProperties {

    private Map<String, ApiKeyConfig> apiKeys = new HashMap<>();

    public Map<String, ApiKeyConfig> getApiKeys() {
        return apiKeys;
    }

    public void setApiKeys(Map<String, ApiKeyConfig> apiKeys) {
        this.apiKeys = apiKeys;
    }

    public static class ApiKeyConfig {
        private String tier;
        private String model;
        private int requestsPerMinute;

        public String getTier() {
            return tier;
        }

        public void setTier(String tier) {
            this.tier = tier;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public int getRequestsPerMinute() {
            return requestsPerMinute;
        }

        public void setRequestsPerMinute(int requestsPerMinute) {
            this.requestsPerMinute = requestsPerMinute;
        }
    }
}
