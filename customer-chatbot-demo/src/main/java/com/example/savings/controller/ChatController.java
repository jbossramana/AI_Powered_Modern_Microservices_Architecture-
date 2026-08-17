package com.example.savings.controller;

import com.example.savings.chat.ChatService;
import com.example.savings.chat.IngestionService;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/chat")
public class ChatController {

    private final ChatService chatService;
    private final IngestionService ingestionService;

    public ChatController(ChatService chatService, IngestionService ingestionService) {
        this.chatService = chatService;
        this.ingestionService = ingestionService;
    }

    /**
     * Must be called once before the RAG route can answer policy/FAQ
     * questions -- same as every RAG-capable module in this series.
     *
     * curl -X POST http://localhost:8080/chat/ingest
     */
    @PostMapping("/ingest")
    public Map<String, Object> ingest() throws IOException {
        int chunks = ingestionService.ingestSampleDocs();
        return Map.of("status", "ok", "chunksIngested", chunks);
    }

    /**
     * The main chat endpoint. conversationId is caller-supplied (the web
     * UI generates one per browser session, see static/app.js) so multiple
     * customers chatting at once each get their own, separate memory.
     *
     * curl -X POST http://localhost:8080/chat/ask \
     *   -H "Content-Type: application/json" \
     *   -d '{"conversationId":"demo-1","message":"What is the balance of SAV-1001?"}'
     */
    @PostMapping("/ask")
    public ChatResponse ask(@RequestBody ChatRequest request) {
        String answer = chatService.ask(request.conversationId(), request.message());
        return new ChatResponse(answer);
    }

    /**
     * Clears a conversation's memory -- the web UI's "New conversation"
     * button calls this.
     *
     * curl -X POST http://localhost:8080/chat/reset -H "Content-Type: application/json" -d '{"conversationId":"demo-1"}'
     */
    @PostMapping("/reset")
    public Map<String, String> reset(@RequestBody ResetRequest request) {
        chatService.resetConversation(request.conversationId());
        return Map.of("status", "ok");
    }

    public record ChatRequest(String conversationId, String message) {}
    public record ChatResponse(String answer) {}
    public record ResetRequest(String conversationId) {}
}
