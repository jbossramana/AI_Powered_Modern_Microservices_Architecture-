package com.example.savings.springai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * SPRING AI VERSION.
 *
 * ChatClient is auto-configured by spring-ai-starter-model-ollama purely from
 * application.yml (base-url, chat.model) — no manual client construction.
 * This is the simplest possible use: no tools, no RAG, no agent, just a
 * question in, an answer out. Everything after Step 1 builds on this same
 * ChatClient bean.
 */
@RestController
@RequestMapping("/springai")
public class SpringAiChatController {

    private final ChatClient chatClient;

    public SpringAiChatController(ChatClient.Builder builder) {
        this.chatClient = builder
                .defaultSystem("You are a helpful assistant for a savings account application. " +
                        "Answer questions clearly and concisely.")
                .build();
    }

    /**
     * curl "http://localhost:8080/springai/ask?question=What+is+a+savings+account%3F"
     */
    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) {
        String answer = chatClient.prompt()
                .user(question)
                .call()
                .content();
        return Map.of("question", question, "answer", answer, "framework", "Spring AI");
    }
}
