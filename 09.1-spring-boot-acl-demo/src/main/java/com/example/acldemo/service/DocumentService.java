package com.example.acldemo.service;

import com.example.acldemo.model.Document;
import com.example.acldemo.repository.DocumentRepository;
import org.springframework.security.access.prepost.PostAuthorize;
import org.springframework.security.access.prepost.PostFilter;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.acls.domain.BasePermission;
import org.springframework.security.acls.domain.ObjectIdentityImpl;
import org.springframework.security.acls.domain.PrincipalSid;
import org.springframework.security.acls.model.MutableAcl;
import org.springframework.security.acls.model.MutableAclService;
import org.springframework.security.acls.model.ObjectIdentity;
import org.springframework.security.acls.model.Permission;
import org.springframework.security.acls.model.Sid;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final MutableAclService aclService;

    public DocumentService(DocumentRepository documentRepository, MutableAclService aclService) {
        this.documentRepository = documentRepository;
        this.aclService = aclService;
    }

    /**
     * Any authenticated user may create a document. The creator becomes the
     * owner and is granted full (READ/WRITE/DELETE/ADMINISTRATION) permissions
     * on the newly created ACL object identity.
     */
    @Transactional
    public Document createDocument(String title, String content) {
        String username = currentUsername();

        Document document = new Document(title, content, username);
        Document saved = documentRepository.save(document);

        ObjectIdentity oid = new ObjectIdentityImpl(Document.class, saved.getId());
        MutableAcl acl = aclService.createAcl(oid);

        Sid ownerSid = new PrincipalSid(username);
        acl.setOwner(ownerSid);
        acl.insertAce(acl.getEntries().size(), BasePermission.READ, ownerSid, true);
        acl.insertAce(acl.getEntries().size(), BasePermission.WRITE, ownerSid, true);
        acl.insertAce(acl.getEntries().size(), BasePermission.DELETE, ownerSid, true);
        acl.insertAce(acl.getEntries().size(), BasePermission.ADMINISTRATION, ownerSid, true);
        aclService.updateAcl(acl);

        return saved;
    }

    /**
     * Only returned to the caller if the ACL grants them READ permission on
     * this specific Document instance. Otherwise Spring Security throws
     * AccessDeniedException (mapped to HTTP 403 by GlobalExceptionHandler).
     */
    @PostAuthorize("hasPermission(returnObject, 'READ')")
    public Document getDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
    }

    /**
     * Filters the full list down to only the documents the caller has READ
     * permission for, evaluated per-element via the ACL.
     */
    @PostFilter("hasPermission(filterObject, 'READ')")
    public List<Document> listDocuments() {
        return documentRepository.findAll();
    }

    @PreAuthorize("hasPermission(#id, 'com.example.acldemo.model.Document', 'WRITE')")
    @Transactional
    public Document updateDocument(Long id, String title, String content) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
        document.setTitle(title);
        document.setContent(content);
        return documentRepository.save(document);
    }

    @PreAuthorize("hasPermission(#id, 'com.example.acldemo.model.Document', 'DELETE')")
    @Transactional
    public void deleteDocument(Long id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
        documentRepository.delete(document);

        ObjectIdentity oid = new ObjectIdentityImpl(Document.class, id);
        aclService.deleteAcl(oid, true);
    }

    /**
     * Grants a permission (READ/WRITE/DELETE/ADMINISTRATION) on a document to
     * another user. Requires the caller to hold ADMINISTRATION permission on
     * that document's ACL (owners have this by default; can be delegated).
     */
    @PreAuthorize("hasPermission(#id, 'com.example.acldemo.model.Document', 'ADMINISTRATION')")
    @Transactional
    public void shareDocument(Long id, String username, String permission) {
        if (!documentRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
        }

        ObjectIdentity oid = new ObjectIdentityImpl(Document.class, id);
        MutableAcl acl = (MutableAcl) aclService.readAclById(oid);

        Sid recipient = new PrincipalSid(username);
        Permission perm = mapPermission(permission);

        acl.insertAce(acl.getEntries().size(), perm, recipient, true);
        aclService.updateAcl(acl);
    }

    private Permission mapPermission(String permission) {
        return switch (permission.toUpperCase()) {
            case "READ" -> BasePermission.READ;
            case "WRITE" -> BasePermission.WRITE;
            case "DELETE" -> BasePermission.DELETE;
            case "ADMINISTRATION" -> BasePermission.ADMINISTRATION;
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown permission: " + permission);
        };
    }

    private String currentUsername() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
