package com.example.savings.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.List;

/**
 * Loads every .txt file under classpath:/docs (the two savings-account
 * policy/FAQ documents), splits it into chunks, embeds each chunk via
 * Ollama, and stores it in the in-memory vector store — then persists the
 * store to a local JSON file so it survives app restarts.
 */
@Service
public class IngestionService {

    private final SimpleVectorStore vectorStore;

    @Value("${rag.vector-store-path}")
    private String vectorStorePath;

    public IngestionService(SimpleVectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public int ingestSampleDocs() throws java.io.IOException {
        var resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath:/docs/*.txt");

        TokenTextSplitter splitter = TokenTextSplitter.builder().build();
        int totalChunks = 0;

        for (Resource resource : resources) {
            TextReader reader = new TextReader(resource);
            reader.getCustomMetadata().put("source", resource.getFilename());

            List<Document> rawDocs = reader.get();
            List<Document> chunks = splitter.apply(rawDocs);

            vectorStore.add(chunks);
            totalChunks += chunks.size();
        }

        vectorStore.save(new File(vectorStorePath));

        return totalChunks;
    }
}
