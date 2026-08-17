package com.example.savings.controller;

import com.example.savings.tools.AccountTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Same ChatClient pattern as Step 1's SpringAiChatController, with ONE
 * addition: .tools(accountTools) on the prompt call. This registers
 * AccountTools' two @Tool methods as functions the model can choose to
 * invoke. Nothing forces it to — that's the difference this project is
 * meant to demonstrate: tool availability vs. actual tool use.
 */
@RestController
@RequestMapping("/savings")
public class ChatController {

    private final ChatClient chatClient;
    private final AccountTools accountTools;

    public ChatController(ChatClient.Builder builder, AccountTools accountTools) {
        this.accountTools = accountTools;
        this.chatClient = builder
                .defaultSystem("You are a helpful assistant for a savings account application. " +
                        "Use your available tools when a question needs real account data " +
                        "(like a balance or account type). Otherwise answer directly.")
                .build();
    }

    /**
     * curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
     * curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"
     */
    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) {
        String answer = chatClient.prompt()
                .user(question)
                .tools(accountTools)
                .call()
                .content();
        return Map.of("question", question, "answer", answer);
    }
}
