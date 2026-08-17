package com.example.savings.controller;

import com.example.savings.tools.AccountTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/savings")
public class AgentController {

    private final ChatClient chatClient;
    private final AccountTools accountTools;

    public AgentController(ChatClient.Builder builder,
                          AccountTools accountTools) {

        this.accountTools = accountTools;

        this.chatClient = builder
                .defaultSystem("""
                        You are a helpful assistant for a savings account application.

                        If the user asks about:
                        - account balance
                        - account type
                        - transaction history

                        use the available tools.

                        Otherwise answer directly.
                        """)
                .build();
    }

    /**
     * Examples:
     *
     * curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"
     *
     * curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
     *
     * curl "http://localhost:8080/savings/ask?question=Show+transaction+history+for+SAV-1002"
     */

    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) {

        String answer = chatClient.prompt()
                .user(question)
                .tools(accountTools)
                .call()
                .content();

        return Map.of(
                "question", question,
                "answer", answer
        );
    }
}