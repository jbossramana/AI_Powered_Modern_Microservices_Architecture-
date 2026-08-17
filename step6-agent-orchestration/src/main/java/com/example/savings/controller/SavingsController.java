package com.example.savings.controller;

import com.example.savings.service.IngestionService;
import com.example.savings.state.SavingsState;
import org.bsc.langgraph4j.CompiledGraph;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/savings")
public class SavingsController {

    private final CompiledGraph<SavingsState> savingsGraph;
    private final IngestionService ingestionService;

    public SavingsController(CompiledGraph<SavingsState> savingsGraph, IngestionService ingestionService) {
        this.savingsGraph = savingsGraph;
        this.ingestionService = ingestionService;
    }

    /**
     * Same as Step 4 — must be called once before /ask can answer RAG-routed
     * questions.
     *
     * curl -X POST http://localhost:8080/savings/ingest
     */
    @PostMapping("/ingest")
    public Map<String, Object> ingest() throws Exception {
        int chunks = ingestionService.ingestSampleDocs();
        return Map.of("status", "ok", "chunksIngested", chunks);
    }

    /**
     * Runs the compiled graph end to end: router → conditional branch →
     * account_tool / rag / direct → END. Streaming through every step and
     * keeping the last one gives us the final state after the graph finishes.
     *
     * curl "http://localhost:8080/savings/ask?question=What+is+the+balance+of+SAV-1001%3F"
     * curl "http://localhost:8080/savings/ask?question=What+is+the+interest+rate+on+a+Premium+account%3F"
     * curl "http://localhost:8080/savings/ask?question=What+is+a+savings+account%3F"
     */
    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam String question) throws Exception {
        SavingsState finalState = null;

        for (var output : savingsGraph.stream(Map.of(SavingsState.QUESTION_KEY, question))) {
            // NOTE: if .state() doesn't compile against your langgraph4j-core
            // version, check the NodeOutput/StateSnapshot type your version
            // returns from stream() — the accessor name has varied slightly
            // across releases (getState() in some builds).
            finalState = output.state();
        }

        String route = finalState != null ? finalState.route() : "UNKNOWN";
        String answer = finalState != null ? finalState.answer() : "No answer produced.";

        return Map.of("question", question, "route", route, "answer", answer);
    }
}
