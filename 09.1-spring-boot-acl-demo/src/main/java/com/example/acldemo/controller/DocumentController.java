package com.example.acldemo.controller;

import com.example.acldemo.dto.DocumentRequest;
import com.example.acldemo.dto.ShareRequest;
import com.example.acldemo.model.Document;
import com.example.acldemo.service.DocumentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping
    public ResponseEntity<Document> create(@RequestBody DocumentRequest request) {
        Document created = documentService.createDocument(request.title(), request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Document> get(@PathVariable Long id) {
        return ResponseEntity.ok(documentService.getDocument(id));
    }

    @GetMapping
    public ResponseEntity<List<Document>> list() {
        return ResponseEntity.ok(documentService.listDocuments());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Document> update(@PathVariable Long id, @RequestBody DocumentRequest request) {
        return ResponseEntity.ok(documentService.updateDocument(id, request.title(), request.content()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Grant another user a permission on this document.
     * Body: {"username": "user2", "permission": "READ"}
     */
    @PostMapping("/{id}/share")
    public ResponseEntity<Void> share(@PathVariable Long id, @RequestBody ShareRequest request) {
        documentService.shareDocument(id, request.username(), request.permission());
        return ResponseEntity.ok().build();
    }
}
