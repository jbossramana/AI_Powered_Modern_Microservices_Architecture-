package com.example.savings.tools;

import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Wraps the vector store as a plain @Tool (local ChatClient tool, NOT an MCP
 * tool — that distinction matters and is introduced in Step 5). Search only
 * runs when the router (or, in Step 2's simpler design, the model itself)
 * decides a question needs it.
 */
@Component
public class RagTools {

    private final SimpleVectorStore vectorStore;

    public RagTools(SimpleVectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Tool(description = "Search the savings account policy and FAQ knowledge base for " +
            "information relevant to a query (e.g. minimum balance, interest rates, " +
            "how to open or close an account).")
    public String searchKnowledgeBase(String query) {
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
