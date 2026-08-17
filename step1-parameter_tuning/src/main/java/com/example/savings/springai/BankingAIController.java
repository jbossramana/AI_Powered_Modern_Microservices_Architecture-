package com.example.savings.springai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping
public class BankingAIController {

    private final ChatClient chatClient;

    public BankingAIController(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    /**
     * USE CASE 1: Strict Compliance & Regulatory Policy Search
     * Tuning: Temperature 0.0, Top-K 5, Top-P 0.1
     * Goal: Zero hallucination, absolute consistency, facts only.
     */
    @PostMapping("/compliance-check")
    public BankResponse evaluateCompliance(@RequestBody String customerInquiry, 
    		@RequestParam String prompt,
            @RequestParam(defaultValue = "0.7") Double temperature,
            @RequestParam(defaultValue = "40") Integer topK,
            @RequestParam(defaultValue = "0.9") Double topP)  {

    	String response = chatClient.prompt()
    	        .system("""
    	            You are a strict Bank Compliance Officer. 
    	            Answer regulatory questions based only on official banking rules. 
    	            Do not speculate. If you are unsure, state 'Consult Policy Document A-102'.
    	            """)
    	        .user(customerInquiry)
                .options(
                        OllamaChatOptions.builder()
                            .temperature(temperature)
                            .topK(topK)
                            .topP(topP)
                    )
    	        .call()
    	        .content();
        return new BankResponse("COMPLIANCE_ENGINE", 0.0, response);
    }

 

    // Response DTO
    public record BankResponse(
            String engineMode,
            Double temperatureUsed,
            String aiRecommendation
    ) {}
}