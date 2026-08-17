package com.example.savings.tools;

import org.springframework.ai.document.Document;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Real (not simulated) capability, same as Step 4's RagTools, but now
 * exposed via @McpTool: real Ollama embeddings, real similarity search
 * against the ingested policy/FAQ documents.
 */
@Component
public class RagTools {

    private final SimpleVectorStore vectorStore;

    public RagTools(SimpleVectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @McpTool(
            name = "search_knowledge_base",
            description = "Search the savings account policy and FAQ knowledge base for " +
                    "information relevant to a query (e.g. minimum balance, interest rates, " +
                    "how to open or close an account)."
    )
    public String searchKnowledgeBase(
            @McpToolParam(description = "The search query", required = true) String query) {

        List<Document> results = vectorStore.similaritySearch(
                SearchRequest.builder()
                        .query(query)
                        .topK(4)
                        .build());

        if (results.isEmpty()) {
            return "No relevant information found in the knowledge base.";
        }

        return results.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));
    }
}
