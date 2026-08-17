package com.example.savings.controller;

import com.example.savings.service.AgentService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/savings")
public class AgentController {

    private final AgentService agentService;


    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }


    /*
       Examples:

       curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001"

       curl "http://localhost:8080/savings/ask?question=Show+transactions+for+SAV-1002"

       curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account"
     */

    @GetMapping("/ask")
    public Map<String,String> ask(
            @RequestParam String question) {


        String answer =
                agentService.ask(question);


        return Map.of(
                "question", question,
                "answer", answer
        );
    }
}