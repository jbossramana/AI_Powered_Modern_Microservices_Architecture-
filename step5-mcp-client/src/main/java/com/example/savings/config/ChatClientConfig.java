package com.example.savings.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Note: unlike step5-mcp-server, this ChatClient does NOT register default
 * tools here. AgentService registers a filtered subset of the remote MCP
 * tools per request, based on the router's decision — see AgentService for
 * why, and how that mirrors Step 4's per-route tool registration.
 */
@Configuration
public class ChatClientConfig {

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("You are a helpful assistant for a savings account application. " +
                        "When a tool result is provided, treat it as real and accurate — never " +
                        "claim you lack access to it.")
                .build();
    }
}
