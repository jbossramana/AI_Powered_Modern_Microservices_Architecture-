package com.example.savings.runner;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.List;

/**
 * This server has no REST controllers — it's MCP-only — so there's no
 * "/ingest" endpoint to call by hand (unlike Step 4's SavingsController).
 * Instead, ingestion runs automatically once at every startup. Skips
 * re-ingesting if vector-store.json already exists, so restarts don't keep
 * duplicating chunks.
 */
@Component
public class RagIngestionRunner implements CommandLineRunner {

    private final SimpleVectorStore vectorStore;

    @Value("${rag.vector-store-path}")
    private String vectorStorePath;

    public RagIngestionRunner(SimpleVectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public void run(String... args) throws Exception {
        File storeFile = new File(vectorStorePath);
        if (storeFile.exists()) {
            System.out.println("[RagIngestionRunner] vector-store.json already exists — skipping ingestion.");
            return;
        }

        var resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath:/docs/*.txt");

        TokenTextSplitter splitter = new TokenTextSplitter();
        int totalChunks = 0;

        for (Resource resource : resources) {
            TextReader reader = new TextReader(resource);
            reader.getCustomMetadata().put("source", resource.getFilename());

            List<Document> rawDocs = reader.get();
            List<Document> chunks = splitter.apply(rawDocs);

            vectorStore.add(chunks);
            totalChunks += chunks.size();
        }

        vectorStore.save(storeFile);
        System.out.println("[RagIngestionRunner] Ingested " + totalChunks + " chunks into the vector store.");
    }
}
