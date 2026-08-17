package com.example.savings.langchain4j;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;

/**
 * LANGCHAIN4J VERSION.
 *
 * Unlike Spring AI, LangChain4j is NOT Spring-native — there's no
 * application.yml-driven auto-configuration here. We build the
 * ChatLanguageModel manually as a plain Spring @Bean, pointing it at the
 * same local Ollama instance and model. This is the key structural
 * difference between the two frameworks that this whole Step 1 project is
 * meant to make visible side by side.
 */
@Configuration
public class LangChain4jConfig {

    @Bean
    public ChatModel chatLanguageModel() {
        return OllamaChatModel.builder()
                .baseUrl("http://localhost:11434")
                .modelName("llama3.2")
                .temperature(0.2)
                .build();
    }
}
