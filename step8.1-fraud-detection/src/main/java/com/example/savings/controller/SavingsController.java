package com.example.savings.controller;

import com.example.savings.service.AgentService;
import com.example.savings.service.IngestionService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/savings")
public class SavingsController {

    private final AgentService agentService;
    private final IngestionService ingestionService;

    public SavingsController(AgentService agentService, IngestionService ingestionService) {
        this.agentService = agentService;
        this.ingestionService = ingestionService;
    }

    /**
     * Same as Step 4 — must be called once before /ask can answer RAG-routed
     * questions.
     *
     * curl -X POST http://localhost:8080/savings/ingest
     */
    @PostMapping("/ingest")
    public Map<String, Object> ingest() throws IOException {
        int chunks = ingestionService.ingestSampleDocs();
        return Map.of("status", "ok", "chunksIngested", chunks);
    }

    /**
     * curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"                                    -> TOOL
     * curl "http://localhost:8080/savings/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"                     -> RAG
     * curl "http://localhost:8080/savings/ask?question=Is+a+%241%2C200+purchase+at+2am+from+a+new+merchant+45km+away+suspicious%3F" -> FRAUD
     * curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"                                           -> DIRECT
     */
    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) {
        String answer = agentService.ask(question);
        return Map.of("question", question, "answer", answer);
    }
}
