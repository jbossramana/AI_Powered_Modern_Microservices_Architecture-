package com.example.savings.langchain4j;


import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dev.langchain4j.model.chat.ChatModel;

/**
 * LANGCHAIN4J VERSION — functionally identical to SpringAiChatController,
 * so you can compare the two frameworks doing the exact same simple task.
 *
 * Notice ChatLanguageModel.chat(String) returns a plain String directly —
 * no separate ".content()" call needed, unlike Spring AI's ChatClient
 * response wrapper. Both are valid API design choices; this is just a
 * difference to be aware of when switching between the two.
 */
@RestController
@RequestMapping("/langchain4j")
public class LangChain4jChatController {

    private final ChatModel chatLanguageModel;

    public LangChain4jChatController(ChatModel chatLanguageModel) {
        this.chatLanguageModel = chatLanguageModel;
    }

    /**
     * curl "http://localhost:8080/langchain4j/ask?question=What+is+a+savings+account%3F"
     */
    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) {
        String systemPrompt = "You are a helpful assistant for a savings account application. " +
                "Answer questions clearly and concisely.\n\n";
        String answer = chatLanguageModel.chat(systemPrompt + question);
        return Map.of("question", question, "answer", answer, "framework", "LangChain4j");
    }
}
