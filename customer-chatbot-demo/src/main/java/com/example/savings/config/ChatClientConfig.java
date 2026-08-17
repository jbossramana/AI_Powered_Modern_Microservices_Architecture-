package com.example.savings.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * THE NEW CAPABILITY this project adds on top of the rest of the series:
 * multi-turn conversation memory. Every earlier module was single-shot —
 * each /ask call had no idea what was said in a previous call. A customer
 * chatbot without that is a bad chatbot: "What about my other account?"
 * means nothing without remembering which account was just discussed.
 *
 * MessageWindowChatMemory keeps the most recent N messages (configurable,
 * see application.yml) PER conversationId — older messages are evicted
 * once the window fills, but system messages are preserved regardless.
 * Backed by the default InMemoryChatMemoryRepository (a ConcurrentHashMap)
 * — fine for a demo, but conversations don't survive a restart; see this
 * project's README for the persistent-repository options Spring AI ships
 * (JDBC, Redis, Cassandra, Neo4j, MongoDB).
 *
 * MessageChatMemoryAdvisor is what actually WIRES memory into every
 * ChatClient call: before each call, it pulls the conversation's prior
 * messages from ChatMemory and includes them in the prompt; after each
 * call, it saves the new user message and the model's reply back into
 * that same conversation. Registering it via .defaultAdvisors(...) means
 * EVERY call through this ChatClient gets memory automatically, as long
 * as the caller supplies a ChatMemory.CONVERSATION_ID parameter (see
 * ChatService) — no conversationId means no memory for that call.
 *
 * NOTE ON API STABILITY: MessageChatMemoryAdvisor's exact package
 * (org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
 * here) has appeared under a "memory" sub-package in some Spring AI
 * builds/tutorials. Check your IDE's auto-import suggestions if this
 * doesn't resolve.
 */
@Configuration
public class ChatClientConfig {

    @Value("${chat.memory.max-messages}")
    private int maxMessages;

    @Bean
    public ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .maxMessages(maxMessages)
                .build();
    }

    /**
     * The memory-enabled client -- used for actual customer-facing answers.
     * Every call through this bean automatically gets conversation history
     * injected AND automatically saves the new turn back into memory, via
     * the registered MessageChatMemoryAdvisor.
     */
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, ChatMemory chatMemory) {
        return builder
                .defaultSystem("""
                        You are a friendly, professional customer support assistant for a
                        savings bank. Help customers with questions about their accounts,
                        bank policies, and general savings-account topics. Use the
                        conversation history to understand follow-up questions -- if a
                        customer says "what about SAV-1002" right after asking about
                        SAV-1001, understand they now mean SAV-1002. Keep answers concise
                        and warm, like a helpful human agent, not a formal document.
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /**
     * DELIBERATELY memory-free, and a completely separate bean from the one
     * above -- not just the same client called without a conversationId
     * parameter. Because chatClient's memory advisor is registered as a
     * DEFAULT advisor, EVERY call through it runs through that advisor
     * whether or not the caller supplies ChatMemory.CONVERSATION_ID, and
     * relying on "what happens if the param is just missing" is exactly
     * the kind of implicit, easy-to-get-wrong behavior worth avoiding
     * outright rather than debugging later. Router classification calls
     * (see ChatService) use this bean instead, so there's no ambiguity
     * about whether -- or under what conversation bucket -- they might get
     * saved.
     */
    @Bean
    public ChatClient routerChatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}
